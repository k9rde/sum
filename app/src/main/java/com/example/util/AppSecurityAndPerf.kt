package com.example.util

import java.net.URI
import java.util.Locale

object AppSecurityAndPerf {
    const val MAX_APK_DOWNLOAD_BYTES: Long = 200L * 1024L * 1024L
    const val MAX_IMPORT_PAYLOAD_CHARS: Int = 2_000_000
    const val MAX_IMPORT_RECORDS: Int = 300

    val ALLOWED_UPDATE_HOSTS: Set<String> = setOf(
        "k9rde.github.io",
        "github.com",
        "api.github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "codeload.github.com"
    )

    /** Ensures update manifests, APKs, and redirect targets strictly use HTTPS on trusted project hosts. */
    fun isTrustedUpdateUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.US) ?: return false
            val host = uri.host?.lowercase(Locale.US) ?: return false
            scheme == "https" &&
                uri.userInfo == null &&
                (host in ALLOWED_UPDATE_HOSTS || host.endsWith(".githubusercontent.com"))
        }.getOrDefault(false)
    }

    /** Strips control characters and escapes quotes for safe CSV export cells. */
    fun sanitizeCsvCell(raw: String): String {
        val cleaned = raw
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\u0000", "")
        return cleaned.replace("\"", "\"\"")
    }

    /**
     * Prevents accidental rapid-fire taps or network spam against unauthenticated APIs.
     * Injectable clock enables deterministic unit testing.
     */
    class ActionCooldown(
        private val minIntervalMs: Long,
        private val clockMs: () -> Long = { System.currentTimeMillis() }
    ) {
        private var lastAllowedMs: Long = Long.MIN_VALUE

        @Synchronized
        fun tryAcquire(): Boolean {
            val now = clockMs()
            if (lastAllowedMs == Long.MIN_VALUE || now - lastAllowedMs >= minIntervalMs) {
                lastAllowedMs = now
                return true
            }
            return false
        }

        @Synchronized
        fun remainingMs(): Long {
            if (lastAllowedMs == Long.MIN_VALUE) return 0L
            val elapsed = clockMs() - lastAllowedMs
            return (minIntervalMs - elapsed).coerceAtLeast(0L)
        }

        @Synchronized
        fun reset() {
            lastAllowedMs = Long.MIN_VALUE
        }
    }
}
