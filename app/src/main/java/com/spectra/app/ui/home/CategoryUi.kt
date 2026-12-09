package com.spectra.app.ui.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.ui.graphics.vector.ImageVector
import com.spectra.app.R
import com.spectra.app.domain.model.CodeCategory

fun CodeCategory.icon(): ImageVector = when (this) {
    CodeCategory.URL -> Icons.Rounded.Link
    CodeCategory.WIFI -> Icons.Rounded.Wifi
    CodeCategory.VCARD -> Icons.Rounded.Person
    CodeCategory.PHONE -> Icons.Rounded.Phone
    CodeCategory.EMAIL_SMS -> Icons.Rounded.Email
    CodeCategory.LOCATION -> Icons.Rounded.LocationOn
    CodeCategory.EVENT -> Icons.Rounded.Event
    CodeCategory.TEXT -> Icons.Rounded.Notes
}

@StringRes
fun CodeCategory.labelRes(): Int = when (this) {
    CodeCategory.URL -> R.string.category_url
    CodeCategory.WIFI -> R.string.category_wifi
    CodeCategory.VCARD -> R.string.category_vcard
    CodeCategory.PHONE -> R.string.category_phone
    CodeCategory.EMAIL_SMS -> R.string.category_email_sms
    CodeCategory.LOCATION -> R.string.category_location
    CodeCategory.EVENT -> R.string.category_event
    CodeCategory.TEXT -> R.string.category_text
}

@StringRes
fun CodeCategory.clipboardLabelRes(): Int = when (this) {
    CodeCategory.URL -> R.string.clipboard_type_url
    CodeCategory.WIFI -> R.string.clipboard_type_wifi
    CodeCategory.PHONE -> R.string.clipboard_type_phone
    else -> R.string.clipboard_type_text
}
