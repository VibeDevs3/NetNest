package com.vibedevs3.netnest.core.common.time

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * The single source of truth for every clock time NetNest renders.
 *
 * Product rules encoded here, so no screen can drift from them:
 *
 * - **12-hour clock with an explicit AM/PM marker.** Parents read "9:30 PM" faster
 *   than "21:30", and the marker removes the ambiguity of a bare "9:30".
 * - **No zero-padded hour.** "9:05 AM", not "09:05 AM"; the padding adds nothing
 *   on a phone and reads like a machine timestamp.
 * - **Latin digits, always.** Android's ICU would otherwise render regional
 *   digits in non-English locales, while every number that reaches the UI through a string
 *   resource is Latin. One numbering system per screen wins over partial
 *   localisation, so [DecimalStyle.STANDARD] is forced.
 * - **Locale-aware AM/PM text, normalised to upper case.** `en-GB` produces
 *   "am"/"pm"; the design language is "AM"/"PM", so the marker is upper-cased
 *   while still coming from CLDR (a future locale keeps its own wording).
 * - **Never throws, never invents.** Anything unparsable is returned verbatim so
 *   a malformed box payload degrades to raw text instead of crashing a row.
 *
 * Formatters are immutable and cached per (pattern, locale); every function is
 * safe to call from any thread, including from a composable's body.
 */
object NetNestTimeFormat {

    /** e.g. "9:05 PM" */
    fun formatClock(
        instant: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = format(instant.atZone(zone), PATTERN_CLOCK, locale)

    /** e.g. "9:05 PM" */
    fun formatClock(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = formatClock(Instant.ofEpochMilli(epochMillis), zone, locale)

    /** e.g. "9:05 PM" — for wall-clock values that carry no date or zone. */
    fun formatClock(
        time: LocalTime,
        locale: Locale = Locale.getDefault()
    ): String = format(anchor(time), PATTERN_CLOCK, locale)

    /** e.g. "9:05:23 PM" — for log-style rows where seconds carry meaning. */
    fun formatClockWithSeconds(
        instant: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = format(instant.atZone(zone), PATTERN_CLOCK_SECONDS, locale)

    /** e.g. "9:05:23 PM" */
    fun formatClockWithSeconds(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = formatClockWithSeconds(Instant.ofEpochMilli(epochMillis), zone, locale)

    /** e.g. "9:05:23 PM, Oct 27" — a point in time that must be read absolutely. */
    fun formatClockAndDate(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = format(Instant.ofEpochMilli(epochMillis).atZone(zone), PATTERN_CLOCK_WITH_DATE, locale)

    /** e.g. "Nov 2, 7:25 PM" — date with 12-hour clock. */
    fun formatDateTime(
        epochMillis: Long,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = format(Instant.ofEpochMilli(epochMillis).atZone(zone), PATTERN_DATE_TIME, locale)

    /** e.g. "3 PM" — compact axis tick for the 24h chart (never "15:00"). */
    fun formatHourLabel(
        time: LocalTime,
        locale: Locale = Locale.getDefault()
    ): String = format(anchor(time), PATTERN_HOUR_LABEL, locale)

    /** e.g. "3 PM" — same tick, derived from an ISO instant. */
    fun formatHourLabel(
        instant: Instant,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = format(instant.atZone(zone), PATTERN_HOUR_LABEL, locale)

    /**
     * Formats an ISO-8601 timestamp ("2026-10-27T15:18:33.809310Z", or an explicit
     * offset such as "+06:00") as a local 12-hour clock time.
     *
     * @return the original string when it cannot be parsed as an instant.
     */
    fun formatIsoClock(
        raw: String,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = parseIso(raw)?.let { format(it.atZone(zone), PATTERN_CLOCK, locale) } ?: raw

    /** As [formatIsoClock], but keeps the seconds. */
    fun formatIsoClockWithSeconds(
        raw: String,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = parseIso(raw)?.let { format(it.atZone(zone), PATTERN_CLOCK_SECONDS, locale) } ?: raw

    /**
     * Formats an ISO-8601 timestamp as a local date and 12-hour clock time,
     * e.g. "MMM d, h:mm a" ("Nov 2, 7:25 PM").
     */
    fun formatIsoDateTime(
        raw: String,
        zone: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String = parseIso(raw)?.let { format(it.atZone(zone), PATTERN_DATE_TIME, locale) } ?: raw

    /**
     * Formats a bare 24-hour wall-clock value ("21:30", "07:00", "09:30:00") as a
     * 12-hour clock time. Seconds, when present, are dropped: a schedule window is
     * minute precision.
     *
     * @return the original string when it is not a valid clock value.
     */
    fun formatWallClock(
        raw: String,
        locale: Locale = Locale.getDefault()
    ): String = parseWallClock(raw)?.let { formatClock(it, locale) } ?: raw

    /**
     * Formats a start/end pair as one readable window, e.g. "9:30 PM – 7:00 AM".
     *
     * The en dash is part of the contract so every window in the app separates the
     * same way.
     */
    fun formatWallClockRange(
        start: String,
        end: String,
        locale: Locale = Locale.getDefault()
    ): String = "${formatWallClock(start, locale)} $RANGE_SEPARATOR ${formatWallClock(end, locale)}"

    // --- internals -----------------------------------------------------------

    private const val PATTERN_CLOCK = "h:mm a"
    private const val PATTERN_CLOCK_SECONDS = "h:mm:ss a"
    private const val PATTERN_CLOCK_WITH_DATE = "h:mm:ss a, MMM d"
    private const val PATTERN_HOUR_LABEL = "h a"
    private const val PATTERN_DATE_TIME = "MMM d, h:mm a"

    /** Arbitrary anchor: only the time-of-day fields of [LocalTime] matter. */
    private val REFERENCE_DATE: LocalDate = LocalDate.of(2000, 1, 1)

    /** Clock-only values are zone-independent; a fixed zone keeps them stable. */
    private val ANCHOR_ZONE: ZoneId = ZoneId.of("UTC")

    private fun anchor(time: LocalTime): ZonedDateTime =
        time.atDate(REFERENCE_DATE).atZone(ANCHOR_ZONE)

    /** Typographic en dash, matching the rest of the product's range notation. */
    const val RANGE_SEPARATOR = "–"

    private val WALL_CLOCK = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?$""")

    private val formatters = ConcurrentHashMap<String, DateTimeFormatter>()

    private fun formatter(pattern: String, locale: Locale): DateTimeFormatter =
        formatters.getOrPut("$pattern\u0000${locale.toLanguageTag()}") {
            DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.STANDARD)
        }

    private fun format(zoned: ZonedDateTime, pattern: String, locale: Locale): String {
        val text = formatter(pattern, locale).format(zoned)
        if (!pattern.contains('a')) return text

        // "en-GB" and several other CLDR locales abbreviate the marker in lower
        // case. Normalise it so the AM/PM marker is always visually identical.
        val marker = formatter("a", locale).format(zoned)
        if (marker.isEmpty() || marker.none(Char::isLowerCase)) return text
        return text.replace(marker, marker.uppercase(Locale.ROOT))
    }

    private fun parseIso(raw: String): Instant? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        try {
            return OffsetDateTime.parse(trimmed).toInstant()
        } catch (_: Exception) {
            // Fall through: some payloads omit the offset and are pure instants.
        }
        try {
            return Instant.parse(trimmed)
        } catch (_: Exception) {
            // Fall through to the naive form.
        }
        // A box that has not been redeployed yet serialises its SQLite datetime
        // columns without an offset ("2026-10-27T16:18:44.429672"). Those columns
        // are always written in UTC, so reading them as UTC is the only honest
        // interpretation; refusing to parse would print raw ISO into the feed.
        return try {
            LocalDateTime.parse(trimmed).toInstant(ZoneOffset.UTC)
        } catch (_: Exception) {
            null
        }
    }

    private fun parseWallClock(raw: String): LocalTime? {
        val match = WALL_CLOCK.matchEntire(raw.trim()) ?: return null
        val hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: return null
        val second = match.groupValues[3].takeIf { it.isNotEmpty() }?.toIntOrNull() ?: 0
        return try {
            LocalTime.of(hour, minute, second)
        } catch (_: Exception) {
            null
        }
    }
}
