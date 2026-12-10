package com.spectra.app.domain

import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.ParsedPayload
import com.spectra.app.domain.parser.PayloadParser
import com.spectra.app.domain.parser.WifiEncryption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayloadParserTest {

    @Test
    fun parsesUrlAndNormalizesWww() {
        val res = PayloadParser.classifyAndTitle("www.spectra.app/docs?v=2")
        assertEquals(CodeCategory.URL, res.category)
        assertEquals("spectra.app", res.displayTitle)
        val url = res.parsed as ParsedPayload.Url
        assertEquals("https://www.spectra.app/docs?v=2", url.normalizedUrl)
        assertEquals("spectra.app", url.host)
    }

    @Test
    fun parsesWifiWithEscapedCharactersAndHiddenFlag() {
        val raw = """WIFI:T:WPA;S:Cafe\;Net\:1\,2;P:p\"ss\\word\;!;H:true;;"""
        val res = PayloadParser.classifyAndTitle(raw)
        assertEquals(CodeCategory.WIFI, res.category)
        assertEquals("Cafe;Net:1,2", res.displayTitle)
        val wifi = res.parsed as ParsedPayload.Wifi
        assertEquals("Cafe;Net:1,2", wifi.ssid)
        assertEquals("""p"ss\word;!""", wifi.password)
        assertEquals(WifiEncryption.WPA, wifi.encryption)
        assertTrue(wifi.hidden)
    }

    @Test
    fun parsesOpenWifiNetwork() {
        val res = PayloadParser.parse("WIFI:T:nopass;S:GuestLobby;P:;;") as ParsedPayload.Wifi
        assertEquals("GuestLobby", res.ssid)
        assertEquals("", res.password)
        assertEquals(WifiEncryption.OPEN, res.encryption)
        assertFalse(res.hidden)
    }

    @Test
    fun parsesVCardAndMeCard() {
        val vcardRaw = """
            BEGIN:VCARD
            VERSION:3.0
            FN:Ada Lovelace
            ORG:Analytical Engine Inc
            TEL;TYPE=CELL:+44 20 7946 0000
            EMAIL:ada@engine.org
            ADR:;;12 St James;London;;SW1A;UK
            URL:https://engine.org
            END:VCARD
        """.trimIndent()
        val vRes = PayloadParser.classifyAndTitle(vcardRaw)
        assertEquals(CodeCategory.VCARD, vRes.category)
        assertEquals("Ada Lovelace", vRes.displayTitle)
        val vcard = vRes.parsed as ParsedPayload.VCard
        assertEquals("+44 20 7946 0000", vcard.phone)
        assertEquals("ada@engine.org", vcard.email)
        assertEquals("Analytical Engine Inc", vcard.organization)
        assertEquals("https://engine.org", vcard.url)

        val mecardRaw = """MECARD:N:Turing,Alan;TEL:+44123456;EMAIL:alan@bletchley.uk;ORG:Bletchley;;"""
        val mRes = PayloadParser.classifyAndTitle(mecardRaw)
        assertEquals(CodeCategory.VCARD, mRes.category)
        assertEquals("Alan Turing", mRes.displayTitle)
        val mecard = mRes.parsed as ParsedPayload.VCard
        assertEquals("+44123456", mecard.phone)
        assertEquals("alan@bletchley.uk", mecard.email)
    }

    @Test
    fun parsesPhoneUri() {
        val res = PayloadParser.classifyAndTitle("tel:+1-555-0199")
        assertEquals(CodeCategory.PHONE, res.category)
        assertEquals("+1-555-0199", res.displayTitle)
        assertEquals("+1-555-0199", (res.parsed as ParsedPayload.Phone).number)
    }

    @Test
    fun parsesEmailAndSmsVariants() {
        val mailto = PayloadParser.parse("mailto:hello@spectra.app?subject=Hi%20There&body=Test%20Body") as ParsedPayload.EmailSms
        assertEquals(CommsKind.EMAIL, mailto.kind)
        assertEquals("hello@spectra.app", mailto.recipient)
        assertEquals("Hi There", mailto.subject)
        assertEquals("Test Body", mailto.body)

        val matmsg = PayloadParser.parse("MATMSG:TO:team@spectra.app;SUB:Report;BODY:All\\;good;;") as ParsedPayload.EmailSms
        assertEquals(CommsKind.EMAIL, matmsg.kind)
        assertEquals("team@spectra.app", matmsg.recipient)
        assertEquals("Report", matmsg.subject)
        assertEquals("All;good", matmsg.body)

        val smsto = PayloadParser.parse("SMSTO:+15550100:Meet at 6") as ParsedPayload.EmailSms
        assertEquals(CommsKind.SMS, smsto.kind)
        assertEquals("+15550100", smsto.recipient)
        assertEquals("Meet at 6", smsto.body)

        val sms = PayloadParser.parse("sms:+15550101?body=Hello%20SMS") as ParsedPayload.EmailSms
        assertEquals(CommsKind.SMS, sms.kind)
        assertEquals("+15550101", sms.recipient)
        assertEquals("Hello SMS", sms.body)
    }

    @Test
    fun parsesGeoUriAndMapsUrls() {
        val geoRes = PayloadParser.classifyAndTitle("geo:37.7749,-122.4194?q=37.7749,-122.4194(Golden+Gate)")
        assertEquals(CodeCategory.LOCATION, geoRes.category)
        assertEquals("Golden Gate", geoRes.displayTitle)
        val geo = geoRes.parsed as ParsedPayload.Location
        assertEquals(37.7749, geo.latitude!!, 0.0001)
        assertEquals(-122.4194, geo.longitude!!, 0.0001)

        val gmaps = PayloadParser.parse("https://maps.google.com/?q=40.7128,-74.0060") as ParsedPayload.Location
        assertEquals(CodeCategory.LOCATION, gmaps.category)
        assertEquals(40.7128, gmaps.latitude!!, 0.0001)

        val apple = PayloadParser.parse("https://maps.apple.com/?ll=48.8566,2.3522&q=Paris") as ParsedPayload.Location
        assertEquals(CodeCategory.LOCATION, apple.category)
        assertEquals("Paris", apple.label)
    }

    @Test
    fun parsesCalendarEvent() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            SUMMARY:Spectra Launch
            LOCATION:Madrid
            DESCRIPTION:Offline release party
            DTSTART:20261215T180000Z
            DTEND:20261215T200000Z
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()
        val res = PayloadParser.classifyAndTitle(ics)
        assertEquals(CodeCategory.EVENT, res.category)
        assertEquals("Spectra Launch", res.displayTitle)
        val ev = res.parsed as ParsedPayload.CalendarEvent
        assertEquals("Madrid", ev.location)
        assertEquals("Offline release party", ev.description)
        assertNotNull(ev.startEpochMillis)
        assertNotNull(ev.endEpochMillis)
        assertTrue(ev.endEpochMillis!! > ev.startEpochMillis!!)
    }

    @Test
    fun parsesPlainTextAndFlagsGtinBarcodes() {
        val gtin = PayloadParser.parse("4006381333931", CodeFormat.EAN_13) as ParsedPayload.PlainText
        assertTrue(gtin.isGtinProduct)
        assertEquals("4006381333931", gtin.text)

        val upc = PayloadParser.parse("036000291452", CodeFormat.UPC_A) as ParsedPayload.PlainText
        assertTrue(upc.isGtinProduct)

        val text = PayloadParser.parse("Just a plain note", CodeFormat.QR_CODE) as ParsedPayload.PlainText
        assertFalse(text.isGtinProduct)
        assertEquals("Just a plain note", text.text)
    }
}
