package com.vibedevs3.netnest.core.network

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Validates and normalizes NetNest Box LAN base URLs.
 * Enforces local LAN address isolation and rejects public/cloud targets.
 */
object BoxUrlValidator {

    /**
     * Default port used by the NetNest One (Debian/Avahi) appliance. Pass it as
     * [normalizeAndValidate]'s `defaultPort` when the user typed a bare hostname
     * for a NetNest One box.
     */
    const val NETNEST_ONE_PORT = 8000

    /**
     * Default port used by the NetNest Lite (ESP32) appliance. Lite serves plain
     * HTTP on port 80, so it must never be silently rewritten to 8000.
     */
    const val NETNEST_LITE_PORT = 80

    private const val API_V1_PATH = "/api/v1/"
    private val IPV4_REGEX = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
    private val SINGLE_LABEL_REGEX = Regex("""^[a-zA-Z0-9]([a-zA-Z0-9\-]{0,61}[a-zA-Z0-9])?$""")
    private val EXPLICIT_PORT_REGEX = Regex(""":\d+(/|$)""")

    /**
     * Normalizes and validates a user or scanner provided Box URL string.
     *
     * Permitted:
     * - RFC 1918 Private IPv4 (10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16, 169.254.0.0/16)
     * - Loopback (127.0.0.0/8, localhost)
     * - Local hostnames (*.local or single-label hostnames without dots)
     * - Schemes: http, https
     *
     * Rejected:
     * - Public internet IPs (e.g. 8.8.8.8)
     * - Cloud / public domain names (e.g. api.netnest.io, google.com)
     * - Unsupported schemes (ftp, ws, etc.)
     *
     * Returns normalized URL ending with "/api/v1/".
     *
     * @param defaultPort Port to use when the input omits one. When null the
     *   scheme default is used (80 for http, 443 for https). Passing
     *   [NETNEST_ONE_PORT] keeps the historical NetNest One behaviour for manual
     *   entry, while leaving NetNest Lite (port 80) untouched.
     */
    fun normalizeAndValidate(rawUrl: String, defaultPort: Int? = null): Result<String> {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) {
            return Result.failure(IllegalArgumentException("Box URL cannot be empty"))
        }

        val candidate = if (trimmed.contains("://")) {
            if (!trimmed.startsWith("http://", ignoreCase = true) &&
                !trimmed.startsWith("https://", ignoreCase = true)
            ) {
                return Result.failure(
                    IllegalArgumentException("Unsupported scheme in '$rawUrl'. Only HTTP and HTTPS are permitted.")
                )
            }
            trimmed
        } else {
            "http://$trimmed"
        }

        val parsed = candidate.toHttpUrlOrNull()
            ?: return Result.failure(IllegalArgumentException("Malformed URL format: $rawUrl"))

        val scheme = parsed.scheme.lowercase()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("Unsupported scheme '$scheme'. Only HTTP and HTTPS are permitted."))
        }

        val host = parsed.host
        if (!isAllowedHost(host)) {
            return Result.failure(
                IllegalArgumentException("Disallowed host '$host'. Only local LAN IP addresses or local network hostnames are permitted.")
            )
        }

        val port = when {
            EXPLICIT_PORT_REGEX.containsMatchIn(candidate) -> parsed.port
            defaultPort != null -> defaultPort
            scheme == "https" -> 443
            else -> 80
        }

        if (port !in 1..65535) {
            return Result.failure(IllegalArgumentException("Invalid port: $port"))
        }

        val normalizedUrl = "$scheme://$host:$port$API_V1_PATH"
        return Result.success(normalizedUrl)
    }

    /**
     * Host only from a stored Box URL. Drops scheme, port, and path so parent UI
     * never shows `:8000/api/v1`.
     */
    fun hostOnly(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        val candidate = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        return candidate.toHttpUrlOrNull()?.host?.takeIf { it.isNotBlank() }
    }

    /**
     * Checks whether the provided host is a private LAN IPv4 address, loopback, or local network hostname.
     */
    fun isAllowedHost(host: String): Boolean {
        if (isPrivateIpv4(host)) return true
        if (host.equals("localhost", ignoreCase = true)) return true
        if (host.endsWith(".local", ignoreCase = true) && host.length > 6) return true
        if (!host.contains(".") && SINGLE_LABEL_REGEX.matches(host)) return true
        return false
    }

    private fun isPrivateIpv4(host: String): Boolean {
        val match = IPV4_REGEX.matchEntire(host) ?: return false
        val (o1, o2, o3, o4) = match.destructured
        val p1 = o1.toIntOrNull() ?: return false
        val p2 = o2.toIntOrNull() ?: return false
        val p3 = o3.toIntOrNull() ?: return false
        val p4 = o4.toIntOrNull() ?: return false

        if (p1 !in 0..255 || p2 !in 0..255 || p3 !in 0..255 || p4 !in 0..255) {
            return false
        }

        return when {
            // 127.0.0.0/8 (Loopback)
            p1 == 127 -> true
            // 10.0.0.0/8 (Private)
            p1 == 10 -> true
            // 172.16.0.0/12 (Private: 172.16.x.x - 172.31.x.x)
            p1 == 172 && p2 in 16..31 -> true
            // 192.168.0.0/16 (Private)
            p1 == 192 && p2 == 168 -> true
            // 169.254.0.0/16 (Link-local)
            p1 == 169 && p2 == 254 -> true
            else -> false
        }
    }
}
