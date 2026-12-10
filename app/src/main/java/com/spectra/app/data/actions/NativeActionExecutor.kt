package com.spectra.app.data.actions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.widget.Toast
import com.spectra.app.R
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.ParsedPayload
import com.spectra.app.domain.parser.WifiEncryption
import com.spectra.app.ui.scanner.ScannerFeedback

object NativeActionExecutor {

    fun execute(context: Context, parsed: ParsedPayload) {
        when (parsed) {
            is ParsedPayload.Url -> openUrl(context, parsed)
            is ParsedPayload.Wifi -> connectWifi(context, parsed)
            is ParsedPayload.VCard -> addContact(context, parsed)
            is ParsedPayload.Phone -> dialPhone(context, parsed)
            is ParsedPayload.EmailSms -> sendComms(context, parsed)
            is ParsedPayload.Location -> openLocation(context, parsed)
            is ParsedPayload.CalendarEvent -> addCalendarEvent(context, parsed)
            is ParsedPayload.PlainText -> {
                ScannerFeedback.copyToClipboard(context, context.getString(R.string.app_name), parsed.text)
                Toast.makeText(context, context.getString(R.string.scanner_copied_notice), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openUrl(context: Context, url: ParsedPayload.Url) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.normalizedUrl))
        launchSafely(context, intent)
    }

    private fun connectWifi(context: Context, wifi: ParsedPayload.Wifi) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            wifi.ssid.isNotBlank() &&
            wifi.encryption != WifiEncryption.WEP
        ) {
            val builder = WifiNetworkSuggestion.Builder()
                .setSsid(wifi.ssid)
                .setIsHiddenSsid(wifi.hidden)

            if (wifi.encryption == WifiEncryption.WPA && wifi.password.isNotEmpty()) {
                builder.setWpa2Passphrase(wifi.password)
            }

            val suggestions = arrayListOf(builder.build())
            val intent = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).apply {
                putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, suggestions)
            }
            if (launchSafely(context, intent, showErrorToast = false)) {
                return
            }
        }

        // API 26–29 (or WEP / fallback): copy password if present and open Wi-Fi settings.
        if (wifi.password.isNotEmpty()) {
            ScannerFeedback.copyToClipboard(context, wifi.ssid.ifBlank { "Wi-Fi" }, wifi.password)
            Toast.makeText(context, context.getString(R.string.action_wifi_settings_copied), Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, context.getString(R.string.action_wifi_settings_open), Toast.LENGTH_SHORT).show()
        }
        launchSafely(context, Intent(Settings.ACTION_WIFI_SETTINGS))
    }

    private fun addContact(context: Context, vcard: ParsedPayload.VCard) {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            if (vcard.fullName.isNotBlank()) putExtra(ContactsContract.Intents.Insert.NAME, vcard.fullName)
            vcard.phone?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
            vcard.email?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
            vcard.organization?.let { putExtra(ContactsContract.Intents.Insert.COMPANY, it) }
            vcard.address?.let { putExtra(ContactsContract.Intents.Insert.POSTAL, it) }
            vcard.url?.let { putExtra(ContactsContract.Intents.Insert.NOTES, it) }
        }
        launchSafely(context, intent)
    }

    private fun dialPhone(context: Context, phone: ParsedPayload.Phone) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phone.number)}"))
        launchSafely(context, intent)
    }

    private fun sendComms(context: Context, comms: ParsedPayload.EmailSms) {
        val intent = when (comms.kind) {
            CommsKind.EMAIL -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${Uri.encode(comms.recipient)}")).apply {
                comms.subject?.let { putExtra(Intent.EXTRA_SUBJECT, it) }
                comms.body?.let { putExtra(Intent.EXTRA_TEXT, it) }
            }
            CommsKind.SMS -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(comms.recipient)}")).apply {
                comms.body?.let { putExtra("sms_body", it) }
            }
        }
        launchSafely(context, intent)
    }

    private fun openLocation(context: Context, location: ParsedPayload.Location) {
        val uri = when {
            location.rawUri.startsWith("geo:", true) ||
                location.rawUri.startsWith("http://", true) ||
                location.rawUri.startsWith("https://", true) -> Uri.parse(location.rawUri)
            location.latitude != null && location.longitude != null -> {
                val labelPart = location.label?.let { "(${Uri.encode(it)})" }.orEmpty()
                Uri.parse("geo:${location.latitude},${location.longitude}?q=${location.latitude},${location.longitude}$labelPart")
            }
            else -> Uri.parse("geo:0,0?q=${Uri.encode(location.label ?: location.rawUri)}")
        }
        launchSafely(context, Intent(Intent.ACTION_VIEW, uri))
    }

    private fun addCalendarEvent(context: Context, event: ParsedPayload.CalendarEvent) {
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            if (event.summary.isNotBlank()) putExtra(CalendarContract.Events.TITLE, event.summary)
            event.location?.let { putExtra(CalendarContract.Events.EVENT_LOCATION, it) }
            event.description?.let { putExtra(CalendarContract.Events.DESCRIPTION, it) }
            event.startEpochMillis?.let { putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
            event.endEpochMillis?.let { putExtra(CalendarContract.EXTRA_EVENT_END_TIME, it) }
        }
        launchSafely(context, intent)
    }

    private fun launchSafely(
        context: Context,
        intent: Intent,
        showErrorToast: Boolean = true,
    ): Boolean {
        val result = runCatching {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
        if (result.isFailure && showErrorToast) {
            Toast.makeText(context, context.getString(R.string.action_no_app_error), Toast.LENGTH_SHORT).show()
        }
        return result.isSuccess
    }
}
