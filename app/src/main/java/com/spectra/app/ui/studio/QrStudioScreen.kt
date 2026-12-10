package com.spectra.app.ui.studio

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.data.barcode.CodeBitmapGenerator
import com.spectra.app.data.export.CodeImageExporter
import com.spectra.app.domain.generator.ContrastChecker
import com.spectra.app.domain.generator.ContrastLevel
import com.spectra.app.domain.generator.ValidationError
import com.spectra.app.domain.generator.ValidationResult
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.home.labelRes
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ForegroundSwatches = listOf(
    Color(0xFF000000),
    Color(0xFF0F172A),
    Color(0xFF065F46),
    Color(0xFF0369A1),
    Color(0xFF5B21B6),
    Color(0xFF9F1239),
    Color(0xFFFFFFFF),
)

private val BackgroundSwatches = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFFDF8EE),
    Color(0xFFECFDF5),
    Color(0xFFF0F9FF),
    Color(0xFFF5F3FF),
    Color(0xFF0F172A),
)

@Composable
fun QrStudioScreen(
    hazeState: HazeState,
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()

    val previewItem = state.previewItem
    val contrastReport = remember(state.fgColorArgb, state.bgColorArgb) {
        ContrastChecker.evaluate(state.fgColorArgb, state.bgColorArgb)
    }

    val liveBitmap by produceState<Bitmap?>(
        initialValue = null,
        previewItem?.rawValue,
        previewItem?.format,
        state.fgColorArgb,
        state.bgColorArgb,
    ) {
        val current = previewItem
        value = if (current == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                CodeBitmapGenerator.generate(
                    rawValue = current.rawValue,
                    format = current.format,
                    widthPx = if (current.format.is2D) 560 else 800,
                    heightPx = if (current.format.is2D) 560 else 300,
                    fgColorArgb = state.fgColorArgb,
                    bgColorArgb = state.bgColorArgb,
                    quietZonePx = 22,
                )
            }
        }
    }

    val savedNotice = stringResource(R.string.studio_saved_notice)
    val savedGalleryNotice = stringResource(R.string.export_saved_gallery)
    val saveErrorNotice = stringResource(R.string.export_save_error)
    val shareTitle = stringResource(R.string.export_share_title)
    val shareErrorNotice = stringResource(R.string.export_share_error)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomInset + 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LiquidGlassPill(hazeState = hazeState, onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = colors.textPrimary,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.studio_title),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        // Live Real-Time Code Preview Card
        item {
            LiquidGlassCard(
                hazeState = hazeState,
                shape = RoundedCornerShape(30.dp),
                tint = colors.glassTintStrong,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (liveBitmap != null && previewItem != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(state.bgColorArgb))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = liveBitmap!!.asImageBitmap(),
                                contentDescription = previewItem.displayTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (previewItem.format.is2D) 200.dp else 118.dp),
                            )
                        }
                        val validResult = state.validation as? ValidationResult.Valid
                        validResult?.autoCompletedCheckDigit?.let { checkDigit ->
                            Text(
                                text = stringResource(R.string.studio_val_auto_checksum, checkDigit),
                                color = colors.accent,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.glassTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 20.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = colors.accent.copy(alpha = 0.7f),
                                    modifier = Modifier.size(40.dp),
                                )
                                Text(
                                    text = validationMessage(state),
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Format Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.studio_format_label),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                )
                FormatSelectorRow(
                    selectedFormat = state.format,
                    onSelectFormat = viewModel::selectFormat,
                )
            }
        }

        // Category Selector (for 2D codes)
        if (state.format.is2D) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.studio_category_label),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CodeCategory.entries.forEach { cat ->
                            val selected = cat == state.category
                            Text(
                                text = stringResource(cat.labelRes()),
                                color = if (selected) colors.onAccent else colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else colors.glassTint)
                                    .clickable { viewModel.selectCategory(cat) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        // Adaptive Category Form
        item {
            LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                StudioCategoryForm(
                    hazeState = hazeState,
                    state = state,
                    viewModel = viewModel,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        // Color Customization + WCAG Contrast Badge
        item {
            LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.studio_colors_section),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )

                    ColorSwatchRow(
                        label = stringResource(R.string.studio_fg_label),
                        swatches = ForegroundSwatches,
                        selectedArgb = state.fgColorArgb,
                        onSelect = { fg -> viewModel.selectColors(fg, state.bgColorArgb) },
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.studio_bg_label),
                        swatches = BackgroundSwatches,
                        selectedArgb = state.bgColorArgb,
                        onSelect = { bg -> viewModel.selectColors(state.fgColorArgb, bg) },
                    )

                    // Live WCAG Contrast Glass Badge
                    val (badgeColor, badgeIcon, badgeText) = when (contrastReport.level) {
                        ContrastLevel.OPTIMAL -> Triple(
                            Color(0xFF10B981),
                            Icons.Rounded.CheckCircle,
                            stringResource(R.string.studio_contrast_optimal, contrastReport.ratio),
                        )
                        ContrastLevel.LOW_CONTRAST -> Triple(
                            Color(0xFFEF4444),
                            Icons.Rounded.Warning,
                            stringResource(R.string.studio_contrast_low, contrastReport.ratio),
                        )
                        ContrastLevel.INVERTED_WARNING -> Triple(
                            Color(0xFFF59E0B),
                            Icons.Rounded.Warning,
                            stringResource(R.string.studio_contrast_inverted, contrastReport.ratio),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(badgeColor.copy(alpha = 0.18f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(18.dp))
                        Text(
                            text = badgeText,
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Actions: Save to Room, Save PNG, Share PNG
        item {
            val enabled = previewItem != null
            Column(
                modifier = Modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.45f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(enabled = enabled) {
                            viewModel.saveToHistory {
                                Toast.makeText(context, savedNotice, Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = stringResource(R.string.studio_action_save),
                        color = colors.onAccent,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidGlassPill(
                        hazeState = hazeState,
                        tint = colors.glassTintStrong,
                        onClick = if (enabled) {
                            {
                                val item = previewItem!!
                                scope.launch {
                                    CodeImageExporter.savePngToGallery(context, item)
                                        .onSuccess { Toast.makeText(context, savedGalleryNotice, Toast.LENGTH_SHORT).show() }
                                        .onFailure { Toast.makeText(context, saveErrorNotice, Toast.LENGTH_SHORT).show() }
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.action_save_png), color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    LiquidGlassPill(
                        hazeState = hazeState,
                        tint = colors.glassTintStrong,
                        onClick = if (enabled) {
                            {
                                val item = previewItem!!
                                scope.launch {
                                    CodeImageExporter.createSharePngIntent(context, item, shareTitle)
                                        .onSuccess { intent ->
                                            runCatching { context.startActivity(intent) }
                                                .onFailure { Toast.makeText(context, shareErrorNotice, Toast.LENGTH_SHORT).show() }
                                        }
                                        .onFailure { Toast.makeText(context, shareErrorNotice, Toast.LENGTH_SHORT).show() }
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(stringResource(R.string.action_share_png), color = colors.textPrimary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Color>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = SpectraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, color = colors.textSecondary, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            swatches.forEach { swatch ->
                val argb = swatch.toArgb()
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.accent else colors.specularHigh.copy(alpha = 0.45f),
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) },
                )
            }
        }
    }
}

@Composable
private fun validationMessage(state: StudioUiState): String {
    val validation = state.validation
    if (validation == null) {
        val hasInput = state.urlInput.isNotBlank() ||
            state.wifiSsid.isNotBlank() ||
            state.vcardName.isNotBlank() ||
            state.phoneNumber.isNotBlank() ||
            state.commsRecipient.isNotBlank() ||
            state.latitude.isNotBlank() ||
            state.longitude.isNotBlank() ||
            state.eventTitle.isNotBlank() ||
            state.plainText.isNotBlank()
        return if (hasInput) {
            stringResource(R.string.studio_val_invalid_form)
        } else {
            stringResource(R.string.studio_val_empty)
        }
    }
    return when (validation) {
        is ValidationResult.Valid -> ""
        is ValidationResult.Invalid -> when (val err = validation.error) {
            ValidationError.Empty -> stringResource(R.string.studio_val_empty)
            ValidationError.NonNumeric -> stringResource(R.string.studio_val_non_numeric)
            is ValidationError.InvalidLength -> stringResource(
                R.string.studio_val_invalid_length,
                err.validLengths.joinToString("/"),
            )
            is ValidationError.InvalidChecksum -> stringResource(
                R.string.studio_val_bad_checksum,
                err.actualDigit,
                err.expectedDigit,
            )
            ValidationError.NonPrintableAscii -> stringResource(R.string.studio_val_ascii_only)
            is ValidationError.TooLong -> stringResource(R.string.studio_val_too_long, err.maxLimit)
        }
    }
}
