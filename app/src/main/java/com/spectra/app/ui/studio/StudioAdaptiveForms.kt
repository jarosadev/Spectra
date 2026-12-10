package com.spectra.app.ui.studio

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.WifiEncryption
import com.spectra.app.ui.components.SpectraSegmentedControl
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

@Composable
fun FormatSelectorRow(
    selectedFormat: CodeFormat,
    onSelectFormat: (CodeFormat) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CodeFormat.entries.forEach { format ->
            val selected = format == selectedFormat
            Text(
                text = format.displayName,
                color = if (selected) colors.onAccent else colors.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.accent else colors.glassTint)
                    .clickable { onSelectFormat(format) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
fun StudioCategoryForm(
    hazeState: HazeState,
    state: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.format.is2D) {
            val isNumeric = state.format == CodeFormat.EAN_13 ||
                state.format == CodeFormat.EAN_8 ||
                state.format == CodeFormat.UPC_A
            GlassTextField(
                value = state.plainText,
                onValueChange = viewModel::setPlainText,
                label = state.format.displayName,
                placeholder = stringResource(R.string.studio_hint_text),
                keyboardType = if (isNumeric) KeyboardType.Number else KeyboardType.Ascii,
            )
            return@Column
        }

        when (state.category) {
            CodeCategory.URL -> {
                GlassTextField(
                    value = state.urlInput,
                    onValueChange = viewModel::setUrl,
                    label = stringResource(R.string.details_field_url),
                    placeholder = stringResource(R.string.studio_hint_url),
                    keyboardType = KeyboardType.Uri,
                )
            }
            CodeCategory.WIFI -> {
                GlassTextField(
                    value = state.wifiSsid,
                    onValueChange = viewModel::setWifiSsid,
                    label = stringResource(R.string.details_field_ssid),
                    placeholder = stringResource(R.string.studio_hint_ssid),
                )
                SpectraSegmentedControl(
                    options = listOf(
                        Triple(WifiEncryption.WPA, "WPA/WPA2", null),
                        Triple(WifiEncryption.WEP, "WEP", null),
                        Triple(WifiEncryption.OPEN, stringResource(R.string.details_wifi_open), null),
                    ),
                    selected = state.wifiEncryption,
                    onSelect = viewModel::setWifiEncryption,
                )
                if (state.wifiEncryption != WifiEncryption.OPEN) {
                    GlassTextField(
                        value = state.wifiPassword,
                        onValueChange = viewModel::setWifiPassword,
                        label = stringResource(R.string.details_field_password),
                        placeholder = stringResource(R.string.studio_hint_password),
                        keyboardType = KeyboardType.Password,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(SpectraTheme.colors.surfaceCardAlt)
                        .border(1.dp, SpectraTheme.colors.surfaceCardBorder, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.studio_hint_hidden_wifi),
                        color = SpectraTheme.colors.textPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = state.wifiHidden,
                        onCheckedChange = viewModel::setWifiHidden,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = SpectraTheme.colors.onAccent,
                            checkedTrackColor = SpectraTheme.colors.accent,
                        ),
                    )
                }
            }
            CodeCategory.VCARD -> {
                GlassTextField(
                    value = state.vcardName,
                    onValueChange = viewModel::setVCardName,
                    label = stringResource(R.string.details_field_name),
                    placeholder = stringResource(R.string.studio_hint_name),
                )
                GlassTextField(
                    value = state.vcardOrg,
                    onValueChange = viewModel::setVCardOrg,
                    label = stringResource(R.string.details_field_org),
                    placeholder = stringResource(R.string.studio_hint_org),
                )
                GlassTextField(
                    value = state.vcardPhone,
                    onValueChange = viewModel::setVCardPhone,
                    label = stringResource(R.string.details_field_phone),
                    placeholder = stringResource(R.string.studio_hint_phone),
                    keyboardType = KeyboardType.Phone,
                )
                GlassTextField(
                    value = state.vcardEmail,
                    onValueChange = viewModel::setVCardEmail,
                    label = stringResource(R.string.details_field_email),
                    placeholder = stringResource(R.string.studio_hint_email),
                    keyboardType = KeyboardType.Email,
                )
                GlassTextField(
                    value = state.vcardAddress,
                    onValueChange = viewModel::setVCardAddress,
                    label = stringResource(R.string.details_field_address),
                    placeholder = stringResource(R.string.studio_hint_address),
                )
                GlassTextField(
                    value = state.vcardUrl,
                    onValueChange = viewModel::setVCardUrl,
                    label = stringResource(R.string.details_field_website),
                    placeholder = stringResource(R.string.studio_hint_url),
                    keyboardType = KeyboardType.Uri,
                )
            }
            CodeCategory.PHONE -> {
                GlassTextField(
                    value = state.phoneNumber,
                    onValueChange = viewModel::setPhoneNumber,
                    label = stringResource(R.string.details_field_phone),
                    placeholder = stringResource(R.string.studio_hint_phone),
                    keyboardType = KeyboardType.Phone,
                )
            }
            CodeCategory.EMAIL_SMS -> {
                SpectraSegmentedControl(
                    options = listOf(
                        Triple(CommsKind.EMAIL, stringResource(R.string.studio_comms_email), null),
                        Triple(CommsKind.SMS, stringResource(R.string.studio_comms_sms), null),
                    ),
                    selected = state.commsKind,
                    onSelect = viewModel::setCommsKind,
                )
                GlassTextField(
                    value = state.commsRecipient,
                    onValueChange = viewModel::setCommsRecipient,
                    label = stringResource(R.string.details_field_recipient),
                    placeholder = if (state.commsKind == CommsKind.EMAIL) {
                        stringResource(R.string.studio_hint_email)
                    } else {
                        stringResource(R.string.studio_hint_phone)
                    },
                    keyboardType = if (state.commsKind == CommsKind.EMAIL) KeyboardType.Email else KeyboardType.Phone,
                )
                if (state.commsKind == CommsKind.EMAIL) {
                    GlassTextField(
                        value = state.commsSubject,
                        onValueChange = viewModel::setCommsSubject,
                        label = stringResource(R.string.details_field_subject),
                        placeholder = stringResource(R.string.studio_hint_subject),
                    )
                }
                GlassTextField(
                    value = state.commsBody,
                    onValueChange = viewModel::setCommsBody,
                    label = stringResource(R.string.details_field_message),
                    placeholder = stringResource(R.string.studio_hint_message),
                    singleLine = false,
                )
            }
            CodeCategory.LOCATION -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassTextField(
                        value = state.latitude,
                        onValueChange = viewModel::setLatitude,
                        label = "Lat",
                        placeholder = stringResource(R.string.studio_hint_latitude),
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                    GlassTextField(
                        value = state.longitude,
                        onValueChange = viewModel::setLongitude,
                        label = "Lng",
                        placeholder = stringResource(R.string.studio_hint_longitude),
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                    )
                }
                GlassTextField(
                    value = state.locationLabel,
                    onValueChange = viewModel::setLocationLabel,
                    label = stringResource(R.string.details_field_location),
                    placeholder = stringResource(R.string.studio_hint_location_label),
                )
            }
            CodeCategory.EVENT -> {
                GlassTextField(
                    value = state.eventTitle,
                    onValueChange = viewModel::setEventTitle,
                    label = stringResource(R.string.details_field_event),
                    placeholder = stringResource(R.string.studio_hint_event_title),
                )
                EventDateTimeRow(
                    label = stringResource(R.string.studio_event_start),
                    epochMillis = state.eventStartMillis,
                    onPickDate = { pickDate(context, state.eventStartMillis, viewModel::setEventStartMillis) },
                    onPickTime = { pickTime(context, state.eventStartMillis, viewModel::setEventStartMillis) },
                )
                EventDateTimeRow(
                    label = stringResource(R.string.studio_event_end),
                    epochMillis = state.eventEndMillis,
                    onPickDate = { pickDate(context, state.eventEndMillis, viewModel::setEventEndMillis) },
                    onPickTime = { pickTime(context, state.eventEndMillis, viewModel::setEventEndMillis) },
                )
                GlassTextField(
                    value = state.eventLocation,
                    onValueChange = viewModel::setEventLocation,
                    label = stringResource(R.string.details_field_location),
                    placeholder = stringResource(R.string.studio_hint_event_location),
                )
                GlassTextField(
                    value = state.eventDescription,
                    onValueChange = viewModel::setEventDescription,
                    label = stringResource(R.string.details_field_description),
                    placeholder = stringResource(R.string.studio_hint_event_desc),
                    singleLine = false,
                )
            }
            CodeCategory.TEXT -> {
                GlassTextField(
                    value = state.plainText,
                    onValueChange = viewModel::setPlainText,
                    label = stringResource(R.string.details_field_content),
                    placeholder = stringResource(R.string.studio_hint_text),
                    singleLine = false,
                )
            }
        }
    }
}

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    val colors = SpectraTheme.colors
    val fieldContainer = if (colors.isDark) colors.surfaceCardAlt else Color(0xFFF7F7FA)
    val fieldBorder = if (colors.isDark) Color.White.copy(alpha = 0.20f) else Color(0xFFC5CCD6)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = colors.textSecondary.copy(alpha = 0.72f)) },
        singleLine = singleLine,
        maxLines = if (singleLine) 1 else 4,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedContainerColor = fieldContainer,
            unfocusedContainerColor = fieldContainer,
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = fieldBorder,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.textSecondary,
            cursorColor = colors.accent,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun EventDateTimeRow(
    label: String,
    epochMillis: Long,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
) {
    val colors = SpectraTheme.colors
    val zdt = Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault())
    val dateStr = zdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    val timeStr = zdt.format(DateTimeFormatter.ofPattern("HH:mm"))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceCardAlt)
            .border(1.dp, colors.surfaceCardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.18f))
                .clickable(onClick = onPickDate)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(dateStr, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.18f))
                .clickable(onClick = onPickTime)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Text(timeStr, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
        }
    }
}

private fun pickDate(context: Context, currentMillis: Long, onSelected: (Long) -> Unit) {
    val zdt = Instant.ofEpochMilli(currentMillis).atZone(ZoneId.systemDefault())
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val updated = ZonedDateTime.of(
                year,
                month + 1,
                dayOfMonth,
                zdt.hour,
                zdt.minute,
                0,
                0,
                ZoneId.systemDefault(),
            )
            onSelected(updated.toInstant().toEpochMilli())
        },
        zdt.year,
        zdt.monthValue - 1,
        zdt.dayOfMonth,
    ).show()
}

private fun pickTime(context: Context, currentMillis: Long, onSelected: (Long) -> Unit) {
    val zdt = Instant.ofEpochMilli(currentMillis).atZone(ZoneId.systemDefault())
    TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val updated = zdt.withHour(hourOfDay).withMinute(minute).withSecond(0).withNano(0)
            onSelected(updated.toInstant().toEpochMilli())
        },
        zdt.hour,
        zdt.minute,
        true,
    ).show()
}
