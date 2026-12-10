package com.spectra.app.ui.details

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.data.barcode.CodeBitmapGenerator
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.parser.CommsKind
import com.spectra.app.domain.parser.ParsedPayload
import com.spectra.app.domain.parser.PayloadParser
import com.spectra.app.domain.parser.WifiEncryption
import com.spectra.app.ui.components.LiquidGlassSurface
import com.spectra.app.ui.home.icon
import com.spectra.app.ui.home.labelRes
import com.spectra.app.ui.scanner.ScannerFeedback
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CodeDetailsGlassSheet(
    item: CodeItem?,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onToggleFavorite: (CodeItem) -> Unit,
    onPrimaryAction: (CodeItem, ParsedPayload) -> Unit,
    onCopy: (CodeItem) -> Unit,
    onSharePng: (CodeItem) -> Unit,
    onSavePng: (CodeItem) -> Unit,
    onDelete: (CodeItem) -> Unit,
) {
    val visible = item != null
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically { it } + fadeIn(),
        exit = slideOutVertically { it } + fadeOut(),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (item != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                SheetBody(
                    item = item,
                    hazeState = hazeState,
                    onDismiss = onDismiss,
                    onToggleFavorite = { onToggleFavorite(item) },
                    onPrimaryAction = { parsed -> onPrimaryAction(item, parsed) },
                    onCopy = { onCopy(item) },
                    onSharePng = { onSharePng(item) },
                    onSavePng = { onSavePng(item) },
                    onDelete = { onDelete(item) },
                )
            }
        }
    }
}

@Composable
private fun SheetBody(
    item: CodeItem,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPrimaryAction: (ParsedPayload) -> Unit,
    onCopy: () -> Unit,
    onSharePng: () -> Unit,
    onSavePng: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    val parsed = remember(item.rawValue, item.format) { PayloadParser.parse(item.rawValue, item.format) }
    val bitmap by produceState<Bitmap?>(initialValue = null, item.rawValue, item.format, item.fgColorArgb, item.bgColorArgb) {
        value = withContext(Dispatchers.Default) {
            CodeBitmapGenerator.generate(
                rawValue = item.rawValue,
                format = item.format,
                widthPx = if (item.format.is2D) 520 else 760,
                heightPx = if (item.format.is2D) 520 else 280,
                fgColorArgb = item.fgColorArgb,
                bgColorArgb = item.bgColorArgb,
                quietZonePx = 20,
            )
        }
    }

    LiquidGlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(32.dp),
        tint = colors.glassTintStrong,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 660.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header: icon + title + favorite + close
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item.category.icon(), contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayTitle,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BadgeChip(text = item.format.displayName, highlighted = true)
                        BadgeChip(text = stringResource(item.category.labelRes()), highlighted = false)
                        if (parsed is ParsedPayload.PlainText && parsed.isGtinProduct) {
                            BadgeChip(text = stringResource(R.string.details_gtin_badge), highlighted = false)
                        }
                    }
                }
                Icon(
                    imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.cd_favorite_toggle),
                    tint = if (item.isFavorite) colors.accent else colors.textSecondary,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleFavorite)
                        .padding(7.dp),
                )
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_dismiss),
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss)
                        .padding(7.dp),
                )
            }

            // Crisp white-framed rendered code image
            if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.White)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = item.displayTitle,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (item.format.is2D) 180.dp else 112.dp),
                    )
                }
            }

            // Parsed structured rows
            ParsedPayloadDetails(
                parsed = parsed,
                onCopyPassword = { password ->
                    ScannerFeedback.copyToClipboard(context, "Wi-Fi", password)
                    Toast.makeText(context, context.getString(R.string.details_password_copied), Toast.LENGTH_SHORT).show()
                },
            )

            // Primary contextual CTA
            val (ctaIcon, ctaLabelRes) = primaryActionSpec(parsed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable { onPrimaryAction(parsed) }
                    .padding(vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ctaIcon, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Text(
                    text = stringResource(ctaLabelRes),
                    color = colors.onAccent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Quick action row: Copy / Share PNG / Save PNG / Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QuickActionButton(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(R.string.action_copy),
                    onClick = onCopy,
                    modifier = Modifier.weight(1f),
                )
                QuickActionButton(
                    icon = Icons.Rounded.Share,
                    label = stringResource(R.string.action_share_png),
                    onClick = onSharePng,
                    modifier = Modifier.weight(1f),
                )
                QuickActionButton(
                    icon = Icons.Rounded.Download,
                    label = stringResource(R.string.action_save_png),
                    onClick = onSavePng,
                    modifier = Modifier.weight(1f),
                )
                QuickActionButton(
                    icon = Icons.Rounded.Delete,
                    label = stringResource(R.string.action_delete),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, highlighted: Boolean) {
    val colors = SpectraTheme.colors
    Text(
        text = text,
        color = if (highlighted) colors.accent else colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (highlighted) colors.accent.copy(alpha = 0.16f) else colors.glassTint)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun ParsedPayloadDetails(
    parsed: ParsedPayload,
    onCopyPassword: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (parsed) {
            is ParsedPayload.Url -> {
                KeyValueRow(stringResource(R.string.details_field_host), parsed.host)
                KeyValueRow(stringResource(R.string.details_field_url), parsed.normalizedUrl, monospace = true)
            }
            is ParsedPayload.Wifi -> {
                KeyValueRow(stringResource(R.string.details_field_ssid), parsed.ssid)
                val secLabel = when (parsed.encryption) {
                    WifiEncryption.WPA -> "WPA / WPA2"
                    WifiEncryption.WEP -> "WEP"
                    WifiEncryption.OPEN -> stringResource(R.string.details_wifi_open)
                }
                KeyValueRow(stringResource(R.string.details_field_security), secLabel)
                if (parsed.password.isNotEmpty()) {
                    WifiPasswordRow(password = parsed.password, onCopy = { onCopyPassword(parsed.password) })
                }
                if (parsed.hidden) {
                    KeyValueRow(stringResource(R.string.details_field_hidden), stringResource(R.string.details_yes))
                }
            }
            is ParsedPayload.VCard -> {
                if (parsed.fullName.isNotBlank()) KeyValueRow(stringResource(R.string.details_field_name), parsed.fullName)
                parsed.organization?.let { KeyValueRow(stringResource(R.string.details_field_org), it) }
                parsed.phone?.let { KeyValueRow(stringResource(R.string.details_field_phone), it) }
                parsed.email?.let { KeyValueRow(stringResource(R.string.details_field_email), it) }
                parsed.address?.let { KeyValueRow(stringResource(R.string.details_field_address), it) }
                parsed.url?.let { KeyValueRow(stringResource(R.string.details_field_website), it) }
            }
            is ParsedPayload.Phone -> {
                KeyValueRow(stringResource(R.string.details_field_phone), parsed.number, monospace = true)
            }
            is ParsedPayload.EmailSms -> {
                KeyValueRow(stringResource(R.string.details_field_recipient), parsed.recipient)
                parsed.subject?.let { KeyValueRow(stringResource(R.string.details_field_subject), it) }
                parsed.body?.let { KeyValueRow(stringResource(R.string.details_field_message), it) }
            }
            is ParsedPayload.Location -> {
                parsed.label?.let { KeyValueRow(stringResource(R.string.details_field_location), it) }
                if (parsed.latitude != null && parsed.longitude != null) {
                    KeyValueRow(
                        stringResource(R.string.details_field_coordinates),
                        "${"%.6f".format(java.util.Locale.US, parsed.latitude)}, ${"%.6f".format(java.util.Locale.US, parsed.longitude)}",
                        monospace = true,
                    )
                }
                KeyValueRow(stringResource(R.string.details_field_url), parsed.rawUri, monospace = true)
            }
            is ParsedPayload.CalendarEvent -> {
                if (parsed.summary.isNotBlank()) KeyValueRow(stringResource(R.string.details_field_event), parsed.summary)
                parsed.location?.let { KeyValueRow(stringResource(R.string.details_field_location), it) }
                parsed.startRaw?.let { KeyValueRow(stringResource(R.string.details_field_start), it) }
                parsed.endRaw?.let { KeyValueRow(stringResource(R.string.details_field_end), it) }
                parsed.description?.let { KeyValueRow(stringResource(R.string.details_field_description), it) }
            }
            is ParsedPayload.PlainText -> {
                KeyValueRow(
                    stringResource(R.string.details_field_content),
                    parsed.text,
                    monospace = parsed.isGtinProduct,
                )
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String, monospace: Boolean = false) {
    val colors = SpectraTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.glassTint)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label, color = colors.textSecondary, style = MaterialTheme.typography.labelMedium)
        Text(
            text = value,
            color = colors.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WifiPasswordRow(password: String, onCopy: () -> Unit) {
    val colors = SpectraTheme.colors
    var visible by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.glassTint)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.details_field_password),
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = if (visible) password else "•".repeat(password.length.coerceIn(6, 16)),
                color = colors.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            contentDescription = stringResource(R.string.cd_toggle_password),
            tint = colors.textPrimary,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { visible = !visible }
                .padding(7.dp),
        )
        Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy_password),
            tint = colors.accent,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable(onClick = onCopy)
                .padding(7.dp),
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.glassTint)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = label, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun primaryActionSpec(parsed: ParsedPayload): Pair<ImageVector, Int> = when (parsed) {
    is ParsedPayload.Url -> Icons.Rounded.OpenInBrowser to R.string.cta_open_url
    is ParsedPayload.Wifi -> Icons.Rounded.Wifi to R.string.cta_connect_wifi
    is ParsedPayload.VCard -> Icons.Rounded.PersonAdd to R.string.cta_add_contact
    is ParsedPayload.Phone -> Icons.Rounded.Call to R.string.cta_call_phone
    is ParsedPayload.EmailSms -> if (parsed.kind == CommsKind.EMAIL) {
        Icons.Rounded.Email to R.string.cta_send_email
    } else {
        Icons.Rounded.Sms to R.string.cta_send_sms
    }
    is ParsedPayload.Location -> Icons.Rounded.Map to R.string.cta_open_map
    is ParsedPayload.CalendarEvent -> Icons.Rounded.Event to R.string.cta_add_event
    is ParsedPayload.PlainText -> Icons.Rounded.ContentCopy to R.string.cta_copy_text
}
