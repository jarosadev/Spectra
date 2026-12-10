package com.spectra.app.domain

import com.spectra.app.domain.generator.PayloadBuilder
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.ParsedPayload
import com.spectra.app.domain.parser.PayloadParser
import com.spectra.app.domain.parser.WifiEncryption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadBuilderTest {

    @Test
    fun roundTripsUrl() {
        val built = PayloadBuilder.buildUrl("spectra.app/studio")
        assertEquals("https://spectra.app/studio", built)
        assertNull(PayloadBuilder.buildUrl("not a url"))
        assertNull(PayloadBuilder.buildUrl("invalidhost"))

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.Url
        assertEquals(CodeCategory.URL, parsed.category)
        assertEquals("spectra.app", parsed.host)
        assertEquals("https://spectra.app/studio", parsed.normalizedUrl)
    }

    @Test
    fun roundTripsWifiWithSpecialChars() {
        val built = PayloadBuilder.buildWifi(
            ssid = """Studio;Net:5G,1""",
            password = """p"ss\word;42""",
            encryption = WifiEncryption.WPA,
            hidden = true,
        )
        assertNotNull(built)

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.Wifi
        assertEquals("Studio;Net:5G,1", parsed.ssid)
        assertEquals("""p"ss\word;42""", parsed.password)
        assertEquals(WifiEncryption.WPA, parsed.encryption)
        assertTrue(parsed.hidden)
    }

    @Test
    fun roundTripsVCard() {
        val built = PayloadBuilder.buildVCard(
            fullName = "Elena Rojas",
            phone = "+34 600 123 456",
            email = "elena@spectra.app",
            organization = "Spectra Labs",
            address = "Gran Via 10, Madrid",
            url = "https://spectra.app",
        )
        assertNotNull(built)

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.VCard
        assertEquals("Elena Rojas", parsed.fullName)
        assertEquals("+34 600 123 456", parsed.phone)
        assertEquals("elena@spectra.app", parsed.email)
        assertEquals("Spectra Labs", parsed.organization)
        assertEquals("Gran Via 10, Madrid", parsed.address)
        assertEquals("https://spectra.app", parsed.url)
    }

    @Test
    fun roundTripsPhone() {
        val built = PayloadBuilder.buildPhone("+1 555 0142")
        assertEquals("tel:+1 555 0142", built)

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.Phone
        assertEquals("+1 555 0142", parsed.number)
    }

    @Test
    fun roundTripsEmailAndSms() {
        val emailBuilt = PayloadBuilder.buildEmailSms(
            kind = CommsKind.EMAIL,
            recipient = "hello@spectra.app",
            subject = "Quick Hello",
            body = "Offline QR test",
        )
        val parsedEmail = PayloadParser.parse(emailBuilt!!) as ParsedPayload.EmailSms
        assertEquals(CommsKind.EMAIL, parsedEmail.kind)
        assertEquals("hello@spectra.app", parsedEmail.recipient)
        assertEquals("Quick Hello", parsedEmail.subject)
        assertEquals("Offline QR test", parsedEmail.body)

        val smsBuilt = PayloadBuilder.buildEmailSms(
            kind = CommsKind.SMS,
            recipient = "+15550199",
            body = "See you at 7",
        )
        val parsedSms = PayloadParser.parse(smsBuilt!!) as ParsedPayload.EmailSms
        assertEquals(CommsKind.SMS, parsedSms.kind)
        assertEquals("+15550199", parsedSms.recipient)
        assertEquals("See you at 7", parsedSms.body)
    }

    @Test
    fun roundTripsLocation() {
        val built = PayloadBuilder.buildLocation("40.4168", "-3.7038", "Puerta del Sol")
        assertNotNull(built)
        assertNull(PayloadBuilder.buildLocation("95.0", "10.0"))

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.Location
        assertEquals(40.4168, parsed.latitude!!, 0.0001)
        assertEquals(-3.7038, parsed.longitude!!, 0.0001)
        assertEquals("Puerta del Sol", parsed.label)
    }

    @Test
    fun roundTripsCalendarEvent() {
        val start = 1_797_357_600_000L // 2026-12-15T18:00:00Z
        val end = start + 7_200_000L
        val built = PayloadBuilder.buildCalendarEvent(
            summary = "Design Review",
            location = "Studio A",
            description = "Final polish",
            startEpochMillis = start,
            endEpochMillis = end,
        )
        assertNotNull(built)

        val parsed = PayloadParser.parse(built!!) as ParsedPayload.CalendarEvent
        assertEquals("Design Review", parsed.summary)
        assertEquals("Studio A", parsed.location)
        assertEquals("Final polish", parsed.description)
        assertEquals(start, parsed.startEpochMillis)
        assertEquals(end, parsed.endEpochMillis)
    }

    @Test
    fun roundTripsPlainTextAndGtin() {
        val built = PayloadBuilder.buildPlainText("4006381333931")
        val parsed = PayloadParser.parse(built!!, CodeFormat.EAN_13) as ParsedPayload.PlainText
        assertEquals("4006381333931", parsed.text)
        assertTrue(parsed.isGtinProduct)
    }
}
