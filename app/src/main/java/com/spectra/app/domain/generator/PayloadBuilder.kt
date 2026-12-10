package com.spectra.app.domain.generator

import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.WifiEncryption
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Pure-JVM builder for all 8 Spectra payload categories.
 * Every built payload is round-trip compatible with [com.spectra.app.domain.parser.PayloadParser].
 */
object PayloadBuilder {

    private val icalUtcFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    fun buildUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.contains(' ')) return null
        val normalized = if (
            trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
        val host = uri.host?.trim().orEmpty()
        if (host.isEmpty()) return null
        if (!host.equals("localhost", ignoreCase = true) && !host.contains('.')) return null
        return normalized
    }

    fun buildWifi(
        ssid: String,
        password: String,
        encryption: WifiEncryption,
        hidden: Boolean = false,
    ): String? {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) return null
        val typeToken = when (encryption) {
            WifiEncryption.WPA -> "WPA"
            WifiEncryption.WEP -> "WEP"
            WifiEncryption.OPEN -> "nopass"
        }
        val escapedSsid = escapeQrValue(cleanSsid)
        val escapedPass = if (encryption == WifiEncryption.OPEN) "" else escapeQrValue(password)
        val hiddenPart = if (hidden) "H:true;" else ""
        return "WIFI:T:$typeToken;S:$escapedSsid;P:$escapedPass;$hiddenPart;"
    }

    fun buildVCard(
        fullName: String,
        phone: String = "",
        email: String = "",
        organization: String = "",
        address: String = "",
        url: String = "",
    ): String? {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty()) return null
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${escapeVCardValue(cleanName)}")
            if (organization.isNotBlank()) appendLine("ORG:${escapeVCardValue(organization.trim())}")
            if (phone.isNotBlank()) appendLine("TEL;TYPE=CELL:${phone.trim()}")
            if (email.isNotBlank()) appendLine("EMAIL:${email.trim()}")
            if (address.isNotBlank()) appendLine("ADR:;;${escapeVCardValue(address.trim())};;;;")
            if (url.isNotBlank()) appendLine("URL:${url.trim()}")
            append("END:VCARD")
        }
    }

    fun buildPhone(number: String): String? {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return null
        val normalized = cleaned.removePrefix("tel:").removePrefix("TEL:").trim()
        if (normalized.isEmpty()) return null
        return "tel:$normalized"
    }

    fun buildEmailSms(
        kind: CommsKind,
        recipient: String,
        subject: String = "",
        body: String = "",
    ): String? {
        val cleanRecipient = recipient.trim()
        if (cleanRecipient.isEmpty()) return null
        return when (kind) {
            CommsKind.EMAIL -> {
                val params = buildList {
                    if (subject.isNotBlank()) add("subject=${urlEncode(subject.trim())}")
                    if (body.isNotBlank()) add("body=${urlEncode(body.trim())}")
                }
                if (params.isEmpty()) {
                    "mailto:$cleanRecipient"
                } else {
                    "mailto:$cleanRecipient?${params.joinToString("&")}"
                }
            }
            CommsKind.SMS -> {
                val cleanBody = body.trim()
                if (cleanBody.isEmpty()) "smsto:$cleanRecipient" else "smsto:$cleanRecipient:$cleanBody"
            }
        }
    }

    fun buildLocation(
        latitudeText: String,
        longitudeText: String,
        label: String = "",
        mapsUrlFallback: String = "",
    ): String? {
        val rawFallback = mapsUrlFallback.trim()
        if (rawFallback.isNotEmpty() && latitudeText.isBlank() && longitudeText.isBlank()) {
            return buildUrl(rawFallback)
        }
        val lat = latitudeText.trim().toDoubleOrNull() ?: return null
        val lng = longitudeText.trim().toDoubleOrNull() ?: return null
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        val latStr = "%.6f".format(java.util.Locale.US, lat).trimEnd('0').trimEnd('.')
        val lngStr = "%.6f".format(java.util.Locale.US, lng).trimEnd('0').trimEnd('.')
        val cleanLabel = label.trim()
        return if (cleanLabel.isEmpty()) {
            "geo:$latStr,$lngStr"
        } else {
            "geo:$latStr,$lngStr?q=$latStr,$lngStr(${urlEncode(cleanLabel)})"
        }
    }

    fun buildCalendarEvent(
        summary: String,
        location: String = "",
        description: String = "",
        startEpochMillis: Long?,
        endEpochMillis: Long?,
    ): String? {
        val cleanSummary = summary.trim()
        if (cleanSummary.isEmpty()) return null
        val start = startEpochMillis?.let { icalUtcFormatter.format(Instant.ofEpochMilli(it)) }
        val effectiveEndMillis = when {
            endEpochMillis != null && startEpochMillis != null && endEpochMillis >= startEpochMillis -> endEpochMillis
            startEpochMillis != null -> startEpochMillis + 3_600_000L
            else -> endEpochMillis
        }
        val end = effectiveEndMillis?.let { icalUtcFormatter.format(Instant.ofEpochMilli(it)) }

        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("BEGIN:VEVENT")
            appendLine("SUMMARY:${escapeVCardValue(cleanSummary)}")
            if (location.isNotBlank()) appendLine("LOCATION:${escapeVCardValue(location.trim())}")
            if (description.isNotBlank()) appendLine("DESCRIPTION:${escapeVCardValue(description.trim())}")
            if (start != null) appendLine("DTSTART:$start")
            if (end != null) appendLine("DTEND:$end")
            appendLine("END:VEVENT")
            append("END:VCALENDAR")
        }
    }

    fun buildPlainText(text: String): String? = text.trim().takeIf { it.isNotEmpty() }

    private fun escapeQrValue(input: String): String {
        val out = StringBuilder(input.length)
        for (ch in input) {
            if (ch == '\\' || ch == ';' || ch == ',' || ch == ':' || ch == '"') {
                out.append('\\')
            }
            out.append(ch)
        }
        return out.toString()
    }

    private fun escapeVCardValue(input: String): String =
        input.replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
