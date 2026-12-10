package com.spectra.app.domain.parser

import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

enum class WifiEncryption { WPA, WEP, OPEN }

enum class CommsKind { EMAIL, SMS }

sealed interface ParsedPayload {
    val category: CodeCategory

    data class Url(
        val url: String,
        val normalizedUrl: String,
        val host: String,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.URL
    }

    data class Wifi(
        val ssid: String,
        val password: String,
        val encryption: WifiEncryption,
        val hidden: Boolean,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.WIFI
    }

    data class VCard(
        val fullName: String,
        val phone: String?,
        val email: String?,
        val organization: String?,
        val address: String?,
        val url: String?,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.VCARD
    }

    data class Phone(
        val number: String,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.PHONE
    }

    data class EmailSms(
        val kind: CommsKind,
        val recipient: String,
        val subject: String?,
        val body: String?,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.EMAIL_SMS
    }

    data class Location(
        val latitude: Double?,
        val longitude: Double?,
        val label: String?,
        val rawUri: String,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.LOCATION
    }

    data class CalendarEvent(
        val summary: String,
        val location: String?,
        val description: String?,
        val startRaw: String?,
        val endRaw: String?,
        val startEpochMillis: Long?,
        val endEpochMillis: Long?,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.EVENT
    }

    data class PlainText(
        val text: String,
        val isGtinProduct: Boolean = false,
    ) : ParsedPayload {
        override val category: CodeCategory = CodeCategory.TEXT
    }
}

data class ClassificationResult(
    val category: CodeCategory,
    val displayTitle: String,
    val parsed: ParsedPayload,
)

/**
 * Pure-JVM parser for all 8 Spectra code categories.
 */
object PayloadParser {

    private val gtinFormats = setOf(CodeFormat.EAN_13, CodeFormat.EAN_8, CodeFormat.UPC_A)
    private val mapLatLngRegex = Regex("""(-?\d{1,2}\.\d+),\s*(-?\d{1,3}\.\d+)""")

    fun parse(rawValue: String, format: CodeFormat = CodeFormat.QR_CODE): ParsedPayload {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return ParsedPayload.PlainText("")

        // 1D retail product barcodes are always GTIN product payloads.
        if (format in gtinFormats) {
            return ParsedPayload.PlainText(text = trimmed, isGtinProduct = true)
        }

        val upper = trimmed.uppercase()

        if (upper.startsWith("WIFI:")) {
            return parseWifi(trimmed)
        }
        if (upper.startsWith("BEGIN:VCARD") || upper.startsWith("MECARD:")) {
            return if (upper.startsWith("MECARD:")) parseMeCard(trimmed) else parseVCard(trimmed)
        }
        if (upper.startsWith("BEGIN:VEVENT") || upper.startsWith("BEGIN:VCALENDAR")) {
            return parseCalendarEvent(trimmed)
        }
        if (upper.startsWith("GEO:")) {
            return parseGeoUri(trimmed)
        }
        if (upper.startsWith("TEL:")) {
            val number = trimmed.substring(4).trim()
            return ParsedPayload.Phone(number = number)
        }
        if (upper.startsWith("MAILTO:")) {
            return parseMailto(trimmed)
        }
        if (upper.startsWith("MATMSG:")) {
            return parseMatMsg(trimmed)
        }
        if (upper.startsWith("SMSTO:") || upper.startsWith("SMS:")) {
            return parseSms(trimmed)
        }

        // Check Google/Apple Maps URLs before generic URLs so they open as Location.
        parseMapsUrl(trimmed)?.let { return it }

        if (upper.startsWith("HTTP://") || upper.startsWith("HTTPS://") ||
            (upper.startsWith("WWW.") && !trimmed.contains(' '))
        ) {
            return parseUrl(trimmed)
        }

        return ParsedPayload.PlainText(text = trimmed, isGtinProduct = false)
    }

    fun classifyAndTitle(
        rawValue: String,
        format: CodeFormat = CodeFormat.QR_CODE,
    ): ClassificationResult {
        val parsed = parse(rawValue, format)
        val title = when (parsed) {
            is ParsedPayload.Url -> parsed.host.ifBlank { parsed.normalizedUrl }.take(48)
            is ParsedPayload.Wifi -> parsed.ssid.ifBlank { "Wi-Fi" }.take(48)
            is ParsedPayload.VCard -> parsed.fullName.ifBlank { parsed.organization ?: parsed.phone ?: "Contact" }.take(48)
            is ParsedPayload.Phone -> parsed.number.ifBlank { rawValue.trim() }.take(48)
            is ParsedPayload.EmailSms -> parsed.recipient.ifBlank { parsed.subject ?: rawValue.trim() }.take(48)
            is ParsedPayload.Location -> parsed.label?.takeIf { it.isNotBlank() }?.take(48)
                ?: if (parsed.latitude != null && parsed.longitude != null) {
                    "${"%.5f".format(java.util.Locale.US, parsed.latitude)}, ${"%.5f".format(java.util.Locale.US, parsed.longitude)}"
                } else {
                    "Location"
                }
            is ParsedPayload.CalendarEvent -> parsed.summary.ifBlank { "Event" }.take(48)
            is ParsedPayload.PlainText -> parsed.text.lineSequence().firstOrNull()?.trim().orEmpty().ifBlank { format.displayName }.take(48)
        }
        return ClassificationResult(
            category = parsed.category,
            displayTitle = title,
            parsed = parsed,
        )
    }

    private fun parseWifi(raw: String): ParsedPayload.Wifi {
        val body = raw.substring(5)
        val fields = splitEscaped(body, ';')
        var ssid = ""
        var password = ""
        var typeStr = ""
        var hidden = false

        for (field in fields) {
            val idx = indexOfUnescaped(field, ':')
            if (idx <= 0) continue
            val key = field.substring(0, idx).uppercase()
            val value = unescapeQrValue(field.substring(idx + 1))
            when (key) {
                "S" -> ssid = value
                "P" -> password = value
                "T" -> typeStr = value.uppercase()
                "H" -> hidden = value.equals("true", ignoreCase = true)
            }
        }

        val encryption = when {
            typeStr.contains("WEP") -> WifiEncryption.WEP
            typeStr.contains("WPA") || typeStr.contains("SAE") -> WifiEncryption.WPA
            typeStr == "NOPASS" || (typeStr.isEmpty() && password.isEmpty()) -> WifiEncryption.OPEN
            else -> WifiEncryption.WPA
        }

        return ParsedPayload.Wifi(
            ssid = ssid,
            password = password,
            encryption = encryption,
            hidden = hidden,
        )
    }

    private fun parseVCard(raw: String): ParsedPayload.VCard {
        val unfolded = raw.replace(Regex("""\r?\n[ \t]"""), "")
        val lines = unfolded.split(Regex("""\r?\n"""))

        var fn: String? = null
        var nFormatted: String? = null
        var phone: String? = null
        var email: String? = null
        var org: String? = null
        var adr: String? = null
        var url: String? = null

        for (line in lines) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val keyPart = line.substring(0, colon).uppercase()
            val baseKey = keyPart.substringBefore(';').substringAfter('.')
            val value = unescapeVCardValue(line.substring(colon + 1).trim())
            if (value.isEmpty()) continue

            when (baseKey) {
                "FN" -> if (fn == null) fn = value
                "N" -> if (nFormatted == null) {
                    val parts = value.split(';').map { it.trim() }.filter { it.isNotEmpty() }
                    nFormatted = when {
                        parts.size >= 2 -> "${parts[1]} ${parts[0]}"
                        parts.size == 1 -> parts[0]
                        else -> null
                    }
                }
                "TEL" -> if (phone == null) phone = value
                "EMAIL" -> if (email == null) email = value
                "ORG" -> if (org == null) org = value.replace(';', ' ').trim()
                "ADR" -> if (adr == null) {
                    adr = value.split(';').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
                }
                "URL" -> if (url == null) url = value
            }
        }

        return ParsedPayload.VCard(
            fullName = fn ?: nFormatted ?: org.orEmpty(),
            phone = phone,
            email = email,
            organization = org,
            address = adr,
            url = url,
        )
    }

    private fun parseMeCard(raw: String): ParsedPayload.VCard {
        val body = raw.substring(7)
        val fields = splitEscaped(body, ';')
        var name = ""
        var phone: String? = null
        var email: String? = null
        var org: String? = null
        var adr: String? = null
        var url: String? = null

        for (field in fields) {
            val idx = indexOfUnescaped(field, ':')
            if (idx <= 0) continue
            val key = field.substring(0, idx).uppercase()
            val value = unescapeQrValue(field.substring(idx + 1).trim())
            if (value.isEmpty()) continue
            when (key) {
                "N" -> {
                    val parts = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    name = if (parts.size >= 2) "${parts[1]} ${parts[0]}" else value
                }
                "TEL" -> if (phone == null) phone = value
                "EMAIL" -> if (email == null) email = value
                "ORG" -> if (org == null) org = value
                "ADR" -> if (adr == null) adr = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")
                "URL" -> if (url == null) url = value
            }
        }

        return ParsedPayload.VCard(
            fullName = name.ifBlank { org.orEmpty() },
            phone = phone,
            email = email,
            organization = org,
            address = adr,
            url = url,
        )
    }

    private fun parseMailto(raw: String): ParsedPayload.EmailSms {
        val withoutScheme = raw.substring(7)
        val qIdx = withoutScheme.indexOf('?')
        val recipient = urlDecode(if (qIdx >= 0) withoutScheme.substring(0, qIdx) else withoutScheme).trim()
        val params = if (qIdx >= 0) parseQueryParams(withoutScheme.substring(qIdx + 1)) else emptyMap()
        return ParsedPayload.EmailSms(
            kind = CommsKind.EMAIL,
            recipient = recipient,
            subject = params["subject"],
            body = params["body"],
        )
    }

    private fun parseMatMsg(raw: String): ParsedPayload.EmailSms {
        val body = raw.substring(7)
        val fields = splitEscaped(body, ';')
        var to = ""
        var subject: String? = null
        var msgBody: String? = null

        for (field in fields) {
            val idx = indexOfUnescaped(field, ':')
            if (idx <= 0) continue
            val key = field.substring(0, idx).uppercase()
            val value = unescapeQrValue(field.substring(idx + 1))
            when (key) {
                "TO" -> to = value.trim()
                "SUB" -> subject = value.takeIf { it.isNotBlank() }
                "BODY" -> msgBody = value.takeIf { it.isNotBlank() }
            }
        }
        return ParsedPayload.EmailSms(
            kind = CommsKind.EMAIL,
            recipient = to,
            subject = subject,
            body = msgBody,
        )
    }

    private fun parseSms(raw: String): ParsedPayload.EmailSms {
        val upper = raw.uppercase()
        if (upper.startsWith("SMSTO:")) {
            val rest = raw.substring(6)
            val colon = rest.indexOf(':')
            val number = if (colon >= 0) rest.substring(0, colon).trim() else rest.trim()
            val body = if (colon >= 0) rest.substring(colon + 1).takeIf { it.isNotBlank() } else null
            return ParsedPayload.EmailSms(CommsKind.SMS, number, null, body)
        }
        val rest = raw.substring(4)
        val qIdx = rest.indexOf('?')
        val number = (if (qIdx >= 0) rest.substring(0, qIdx) else rest).trim()
        val params = if (qIdx >= 0) parseQueryParams(rest.substring(qIdx + 1)) else emptyMap()
        return ParsedPayload.EmailSms(
            kind = CommsKind.SMS,
            recipient = number,
            subject = null,
            body = params["body"],
        )
    }

    private fun parseGeoUri(raw: String): ParsedPayload.Location {
        val withoutScheme = raw.substring(4)
        val qIdx = withoutScheme.indexOf('?')
        val coordsPart = if (qIdx >= 0) withoutScheme.substring(0, qIdx) else withoutScheme
        val params = if (qIdx >= 0) parseQueryParams(withoutScheme.substring(qIdx + 1)) else emptyMap()
        val coordParts = coordsPart.split(',')
        val lat = coordParts.getOrNull(0)?.trim()?.toDoubleOrNull()
        val lng = coordParts.getOrNull(1)?.trim()?.toDoubleOrNull()
        val rawQ = params["q"]
        val label = rawQ?.let { q ->
            val parenStart = q.indexOf('(')
            val parenEnd = q.lastIndexOf(')')
            if (parenStart >= 0 && parenEnd > parenStart) {
                q.substring(parenStart + 1, parenEnd).trim()
            } else if (mapLatLngRegex.matches(q.trim())) {
                null
            } else {
                q.trim()
            }
        }
        return ParsedPayload.Location(
            latitude = lat,
            longitude = lng,
            label = label?.takeIf { it.isNotBlank() },
            rawUri = raw,
        )
    }

    private fun parseMapsUrl(raw: String): ParsedPayload.Location? {
        val normalized = if (raw.startsWith("www.", ignoreCase = true)) "https://$raw" else raw
        if (!normalized.startsWith("http://", true) && !normalized.startsWith("https://", true)) return null
        val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.path?.lowercase().orEmpty()
        val isGoogleMaps = host == "maps.google.com" ||
            host == "maps.app.goo.gl" ||
            (host.endsWith("google.com") && path.startsWith("/maps")) ||
            (host == "goo.gl" && path.startsWith("/maps"))
        val isAppleMaps = host == "maps.apple.com"
        if (!isGoogleMaps && !isAppleMaps) return null

        val params = uri.rawQuery?.let { parseQueryParams(it) } ?: emptyMap()
        val qParam = params["q"] ?: params["query"] ?: params["ll"]
        val coordMatch = mapLatLngRegex.find(qParam ?: normalized)
        val lat = coordMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()
        val lng = coordMatch?.groupValues?.getOrNull(2)?.toDoubleOrNull()
        val label = params["q"]?.takeIf { !mapLatLngRegex.matches(it.trim()) }
            ?: params["query"]?.takeIf { !mapLatLngRegex.matches(it.trim()) }
            ?: params["address"]

        return ParsedPayload.Location(
            latitude = lat,
            longitude = lng,
            label = label?.takeIf { it.isNotBlank() },
            rawUri = normalized,
        )
    }

    private fun parseCalendarEvent(raw: String): ParsedPayload.CalendarEvent {
        val unfolded = raw.replace(Regex("""\r?\n[ \t]"""), "")
        val lines = unfolded.split(Regex("""\r?\n"""))

        var summary = ""
        var location: String? = null
        var description: String? = null
        var startRaw: String? = null
        var endRaw: String? = null

        for (line in lines) {
            val colon = line.indexOf(':')
            if (colon <= 0) continue
            val baseKey = line.substring(0, colon).substringBefore(';').uppercase()
            val value = unescapeVCardValue(line.substring(colon + 1).trim())
            if (value.isEmpty()) continue
            when (baseKey) {
                "SUMMARY" -> if (summary.isEmpty()) summary = value
                "LOCATION" -> if (location == null) location = value
                "DESCRIPTION" -> if (description == null) description = value
                "DTSTART" -> if (startRaw == null) startRaw = value
                "DTEND" -> if (endRaw == null) endRaw = value
            }
        }

        return ParsedPayload.CalendarEvent(
            summary = summary,
            location = location,
            description = description,
            startRaw = startRaw,
            endRaw = endRaw,
            startEpochMillis = startRaw?.let(::parseICalTimestamp),
            endEpochMillis = endRaw?.let(::parseICalTimestamp),
        )
    }

    private fun parseUrl(raw: String): ParsedPayload.Url {
        val normalized = if (raw.startsWith("www.", ignoreCase = true)) "https://$raw" else raw
        val host = runCatching { URI(normalized).host?.removePrefix("www.").orEmpty() }.getOrDefault("")
            .ifBlank {
                normalized.substringAfter("://").removePrefix("www.").substringBefore('/').substringBefore('?')
            }
        return ParsedPayload.Url(
            url = raw,
            normalizedUrl = normalized,
            host = host,
        )
    }

    internal fun parseICalTimestamp(value: String): Long? {
        val clean = value.trim()
        return runCatching {
            when {
                clean.endsWith("Z") && clean.length == 16 -> {
                    val fmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
                    LocalDateTime.parse(clean.dropLast(1), fmt).toInstant(ZoneOffset.UTC).toEpochMilli()
                }
                clean.length == 15 && clean[8] == 'T' -> {
                    val fmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
                    LocalDateTime.parse(clean, fmt).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                clean.length == 8 && clean.all { it.isDigit() } -> {
                    val fmt = DateTimeFormatter.ofPattern("yyyyMMdd")
                    LocalDate.parse(clean, fmt).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                else -> null
            }
        }.getOrNull()
    }

    private fun splitEscaped(input: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false
        for (ch in input) {
            if (escaped) {
                current.append('\\').append(ch)
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == delimiter) {
                result.add(current.toString())
                current.setLength(0)
            } else {
                current.append(ch)
            }
        }
        if (escaped) current.append('\\')
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun indexOfUnescaped(input: String, target: Char): Int {
        var escaped = false
        for (i in input.indices) {
            val ch = input[i]
            if (escaped) {
                escaped = false
            } else if (ch == '\\') {
                escaped = true
            } else if (ch == target) {
                return i
            }
        }
        return -1
    }

    private fun unescapeQrValue(input: String): String {
        val out = StringBuilder(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (ch == '\\' && i + 1 < input.length) {
                val next = input[i + 1]
                if (next == '\\' || next == ';' || next == ',' || next == ':' || next == '"') {
                    out.append(next)
                    i += 2
                    continue
                }
            }
            out.append(ch)
            i += 1
        }
        return out.toString()
    }

    private fun unescapeVCardValue(input: String): String =
        input.replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")

    private fun parseQueryParams(query: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val eq = pair.indexOf('=')
            val key = urlDecode(if (eq >= 0) pair.substring(0, eq) else pair).lowercase()
            val value = if (eq >= 0) urlDecode(pair.substring(eq + 1)) else ""
            if (key.isNotEmpty() && value.isNotEmpty()) {
                map[key] = value
            }
        }
        return map
    }

    private fun urlDecode(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)
}
