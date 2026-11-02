package com.vibedevs3.netnest.core.common.time

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Contract tests for the app-wide 12-hour clock.
 *
 * These lock the properties every screen depends on: the AM/PM marker always
 * exists, the hour is never zero-padded, midnight and noon are not "0" and "12"
 * by accident, and no locale can silently reintroduce a 24-hour clock.
 */
class NetNestTimeFormatTest {

    private val en: Locale = Locale.US
    private val enGb: Locale = Locale.forLanguageTag("en-GB")
    private val bn: Locale = Locale.forLanguageTag("bn-BD")
    private val dhaka: ZoneId = ZoneId.of("Asia/Dhaka")

    @Test
    fun `midnight renders as 12 AM`() {
        assertEquals("12:00 AM", NetNestTimeFormat.formatClock(LocalTime.MIDNIGHT, en))
    }

    @Test
    fun `noon renders as 12 PM`() {
        assertEquals("12:00 PM", NetNestTimeFormat.formatClock(LocalTime.NOON, en))
    }

    @Test
    fun `morning time keeps AM marker and drops the leading zero`() {
        assertEquals("9:05 AM", NetNestTimeFormat.formatClock(LocalTime.of(9, 5), en))
    }

    @Test
    fun `evening time converts to PM`() {
        assertEquals("9:30 PM", NetNestTimeFormat.formatClock(LocalTime.of(21, 30), en))
    }

    @Test
    fun `last minute of the day is 11 59 PM`() {
        assertEquals("11:59 PM", NetNestTimeFormat.formatClock(LocalTime.of(23, 59), en))
    }

    @Test
    fun `every hour of the day renders a twelve hour clock with a marker`() {
        for (hour in 0..23) {
            val rendered = NetNestTimeFormat.formatClock(LocalTime.of(hour, 0), en)
            val expectedMarker = if (hour < 12) "AM" else "PM"
            val displayedHour = rendered.substringBefore(":").toIntOrNull()

            assertTrue(rendered.endsWith(" $expectedMarker"), "hour $hour rendered as '$rendered'")
            assertTrue(displayedHour in 1..12, "hour $hour rendered as '$rendered'")
        }
    }

    @Test
    fun `lowercase locale marker is normalised to upper case`() {
        // en-GB abbreviates the day period as "am"/"pm" in CLDR.
        assertEquals("9:30 PM", NetNestTimeFormat.formatClock(LocalTime.of(21, 30), enGb))
        assertEquals("9:30 AM", NetNestTimeFormat.formatClock(LocalTime.of(9, 30), enGb))
    }

    @Test
    fun `bangla locale still renders latin digits`() {
        val rendered = NetNestTimeFormat.formatClock(LocalTime.of(21, 30), bn)
        assertTrue(rendered.contains("9:30"), "expected latin digits, got '$rendered'")
        assertFalse(
            rendered.any { it in '\u09E6'..'\u09EF' },
            "expected no bengali digits, got '$rendered'"
        )
    }

    @Test
    fun `iso instant with Z renders in the requested zone`() {
        assertEquals(
            "9:18 PM",
            NetNestTimeFormat.formatIsoClock("2026-10-27T15:18:33.809310Z", dhaka, en)
        )
    }

    @Test
    fun `iso instant with explicit offset renders correctly`() {
        assertEquals(
            "9:18 PM",
            NetNestTimeFormat.formatIsoClock("2026-10-27T21:18:33+06:00", dhaka, en)
        )
    }

    @Test
    fun `iso with seconds keeps seconds when asked`() {
        assertEquals(
            "9:18:33 PM",
            NetNestTimeFormat.formatIsoClockWithSeconds("2026-10-27T15:18:33Z", dhaka, en)
        )
    }

    @Test
    fun `unparsable iso is returned verbatim instead of throwing`() {
        assertEquals("not-a-date", NetNestTimeFormat.formatIsoClock("not-a-date", dhaka, en))
        assertEquals("", NetNestTimeFormat.formatIsoClock("", dhaka, en))
    }

    @Test
    fun `naive timestamp from an older box is read as UTC`() {
        // SQLite has no timezone type, so a box that predates the offset fix emits
        // "2026-10-27T16:18:44.429672". Those columns are always written in UTC.
        assertEquals(
            "10:18:44 PM",
            NetNestTimeFormat.formatIsoClockWithSeconds("2026-10-27T16:18:44.429672", dhaka, en)
        )
        assertEquals(
            "10:18 PM",
            NetNestTimeFormat.formatIsoClock("2026-10-27T16:18:44.429672", dhaka, en)
        )
    }

    @Test
    fun `naive timestamp without fractional seconds is read as UTC`() {
        assertEquals("10:18 PM", NetNestTimeFormat.formatIsoClock("2026-10-27T16:18:44", dhaka, en))
        assertEquals("12:00 AM", NetNestTimeFormat.formatIsoClock("2026-10-26T18:00:00", dhaka, en))
    }

    @Test
    fun `wall clock values convert to 12 hour`() {
        assertEquals("9:30 PM", NetNestTimeFormat.formatWallClock("21:30", en))
        assertEquals("7:00 AM", NetNestTimeFormat.formatWallClock("07:00", en))
        assertEquals("1:07 PM", NetNestTimeFormat.formatWallClock("13:07", en))
    }

    @Test
    fun `wall clock seconds are tolerated and dropped`() {
        assertEquals("9:30 AM", NetNestTimeFormat.formatWallClock("09:30:00", en))
    }

    @Test
    fun `invalid wall clock is returned verbatim`() {
        assertEquals("24:00", NetNestTimeFormat.formatWallClock("24:00", en))
        assertEquals("7:5", NetNestTimeFormat.formatWallClock("7:5", en))
        assertEquals("", NetNestTimeFormat.formatWallClock("", en))
    }

    @Test
    fun `range uses the product en dash between both clocks`() {
        assertEquals(
            "9:30 PM – 7:00 AM",
            NetNestTimeFormat.formatWallClockRange("21:30", "07:00", en)
        )
    }

    @Test
    fun `chart hour labels stay compact and 12 hour`() {
        assertEquals("12 AM", NetNestTimeFormat.formatHourLabel(LocalTime.MIDNIGHT, en))
        assertEquals("3 PM", NetNestTimeFormat.formatHourLabel(LocalTime.of(15, 0), en))
        assertEquals("9 PM", NetNestTimeFormat.formatHourLabel(LocalTime.of(21, 0), en))
    }

    @Test
    fun `clock with date keeps the day suffix`() {
        val millis = Instant.parse("2026-10-27T15:18:33Z").toEpochMilli()
        assertEquals("9:18:33 PM, Oct 27", NetNestTimeFormat.formatClockAndDate(millis, dhaka, en))
    }

    @Test
    fun `epoch millis renders through the shared clock`() {
        val millis = Instant.parse("2026-10-27T15:18:33Z").toEpochMilli()
        assertEquals("9:18 PM", NetNestTimeFormat.formatClock(millis, dhaka, en))
    }

    @Test
    fun `formatIsoDateTime formats instant with date and clock time`() {
        val result = NetNestTimeFormat.formatIsoDateTime("2026-11-02T13:25:00Z", ZoneId.of("UTC"), en)
        assertEquals("Nov 2, 1:25 PM", result)
    }

    @Test
    fun `formatDateTime formats epoch millis with date and clock time`() {
        val instant = Instant.parse("2026-11-02T13:25:00Z")
        val result = NetNestTimeFormat.formatDateTime(instant.toEpochMilli(), ZoneId.of("UTC"), en)
        assertEquals("Nov 2, 1:25 PM", result)
    }

    @Test
    fun `cached formatters are safe and correct under concurrent use`() {
        val pool = Executors.newFixedThreadPool(8)
        try {
            val futures = (0..23).map { hour ->
                pool.submit<String> {
                    NetNestTimeFormat.formatClock(LocalTime.of(hour, 5), en)
                }
            }
            val rendered = futures.map { it.get(10, TimeUnit.SECONDS) }

            assertEquals(24, rendered.size)
            assertEquals("12:05 AM", rendered[0])
            assertEquals("9:05 PM", rendered[21])
        } finally {
            pool.shutdownNow()
        }
    }
}
