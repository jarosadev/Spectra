package com.spectra.app.ui.studio

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.data.barcode.CodeBitmapGenerator
import com.spectra.app.data.export.CodeImageExporter
import com.spectra.app.domain.generator.ContrastChecker
import com.spectra.app.domain.generator.ContrastLevel
import com.spectra.app.domain.generator.ValidationError
import com.spectra.app.domain.generator.ValidationResult
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.components.LiquidGlassSurface
import com.spectra.app.ui.components.SpectraCard
import com.spectra.app.ui.home.labelRes
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ForegroundSwatches = listOf(
    0xFF000000.toInt(),
    0xFF0F172A.toInt(),
    0xFF065F46.toInt(),
    0xFF0369A1.toInt(),
    0xFF5B21B6.toInt(),
    0xFF9F1239.toInt(),
    0xFFFFFFFF.toInt(),
)

private val BackgroundSwatches = listOf(
    0xFFFFFFFF.toInt(),
    0xFFFFFBEB.toInt(),
    0xFFECFDF5.toInt(),
    0xFFF0F9FF.toInt(),
    0xFFF5F3FF.toInt(),
    0xFF0F172A.toInt(),
)

@Composable
fun QrStudioScreen(
    hazeState: HazeState,
    viewModel: StudioViewModel,
    onBack: () -> Unit,
    onShowToast: (String, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()
    val studioOverlayHaze = rememberHazeState()

    var showTypePicker by rememberSaveable { mutableStateOf(false) }
    var showColorSheet by rememberSaveable { mutableStateOf(false) }

    val savedNotice = stringResource(R.string.studio_saved_notice)
    val savedGalleryNotice = stringResource(R.string.export_saved_gallery)
    val saveErrorNotice = stringResource(R.string.export_save_error)
    val shareTitle = stringResource(R.string.export_share_title)
    val shareErrorNotice = stringResource(R.string.export_share_error)

    val previewItem = state.previewItem
    var liveBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(
        previewItem?.rawValue,
        previewItem?.format,
        previewItem?.fgColorArgb,
        previewItem?.bgColorArgb,
    ) {
        liveBitmap = if (previewItem != null) {
            withContext(Dispatchers.Default) {
                CodeBitmapGenerator.generate(
                    rawValue = previewItem.rawValue,
                    format = previewItem.format,
                    fgColorArgb = previewItem.fgColorArgb,
                    bgColorArgb = previewItem.bgColorArgb,
                    widthPx = if (previewItem.format.is2D) 640 else 840,
                    heightPx = if (previewItem.format.is2D) 640 else 320,
                )
            }
        } else {
            null
        }
    }

    val contrastReport = remember(state.fgColorArgb, state.bgColorArgb) {
        ContrastChecker.evaluate(state.fgColorArgb, state.bgColorArgb)
    }
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val activeSelectorLabel = if (state.format.is2D && state.format == CodeFormat.QR_CODE) {
        stringResource(state.category.labelRes())
    } else {
        state.format.displayName
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(studioOverlayHaze)
                .statusBarsPadding()
                .imePadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 12.dp,
                bottom = bottomInset + 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Focused Top Bar: Back + Interactive Type/Format Switcher + Color Customizer Icon
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    LiquidGlassPill(hazeState = hazeState, onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colors.textPrimary,
                            modifier = Modifier.padding(11.dp).size(20.dp),
                        )
                    }

                    LiquidGlassPill(
                        hazeState = hazeState,
                        tint = colors.glassTintStrong,
                        onClick = { showTypePicker = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = activeSelectorLabel,
                                color = colors.textPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    LiquidGlassPill(
                        hazeState = hazeState,
                        onClick = { showColorSheet = true },
                    ) {
                        Box(
                            modifier = Modifier.padding(11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = stringResource(R.string.studio_colors_section),
                                tint = if (contrastReport.level != ContrastLevel.OPTIMAL) Color(0xFFF59E0B) else colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Clean Live Preview Card
            item {
                SpectraCard(
                    shape = RoundedCornerShape(26.dp),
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
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(state.bgColorArgb))
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = liveBitmap!!.asImageBitmap(),
                                    contentDescription = previewItem.displayTitle,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(if (previewItem.format.is2D) 196.dp else 112.dp),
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
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surfaceCardAlt),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.QrCode2,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(34.dp),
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

            // Focused Adaptive Form (no extra clutter!)
            item {
                SpectraCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StudioCategoryForm(
                        hazeState = hazeState,
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }

        // Floating Bottom Action Bar (hidden whenever a modal sheet is open so controls never overlap!)
        val actionsEnabled = previewItem != null
        val showBottomBar = !showTypePicker && !showColorSheet
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .fillMaxWidth()
                    .alpha(if (actionsEnabled) 1f else 0.45f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Primary floating Save to Favorites CTA
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .shadow(elevation = 10.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(colors.primaryButton)
                        .clickable(enabled = actionsEnabled) {
                            viewModel.saveToHistory {
                                onShowToast(savedNotice, false)
                            }
                        }
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = colors.onPrimaryButton,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.studio_action_save),
                        color = colors.onPrimaryButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }

                // Floating Liquid Glass PNG (auto-saves to history) & Share capsule
                LiquidGlassSurface(
                    hazeState = studioOverlayHaze,
                    shape = CircleShape,
                    tint = colors.glassTintStrong,
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .clickable(enabled = actionsEnabled) {
                                    val item = previewItem ?: return@clickable
                                    viewModel.ensureSavedToHistory()
                                    scope.launch {
                                        CodeImageExporter.savePngToGallery(context, item)
                                            .onSuccess { onShowToast(savedGalleryNotice, false) }
                                            .onFailure { onShowToast(saveErrorNotice, true) }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = stringResource(R.string.action_save_png),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .clickable(enabled = actionsEnabled) {
                                    val item = previewItem ?: return@clickable
                                    viewModel.ensureSavedToHistory()
                                    scope.launch {
                                        CodeImageExporter.createSharePngIntent(context, item, shareTitle)
                                            .onSuccess { chooser ->
                                                runCatching { context.startActivity(chooser) }
                                                    .onFailure { onShowToast(shareErrorNotice, true) }
                                            }
                                            .onFailure { onShowToast(shareErrorNotice, true) }
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.action_share_png),
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // On-demand Type & Format Picker Liquid Glass Sheet
        StudioTypePickerSheet(
            visible = showTypePicker,
            hazeState = studioOverlayHaze,
            selectedFormat = state.format,
            selectedCategory = state.category,
            onSelectCategory = { cat ->
                viewModel.selectCategory(cat)
                showTypePicker = false
            },
            onSelectFormat = { fmt ->
                viewModel.selectFormat(fmt)
                showTypePicker = false
            },
            onDismiss = { showTypePicker = false },
        )

        // On-demand Color & WCAG Contrast Liquid Glass Sheet
        StudioColorSheet(
            visible = showColorSheet,
            hazeState = studioOverlayHaze,
            fgColorArgb = state.fgColorArgb,
            bgColorArgb = state.bgColorArgb,
            contrastReport = contrastReport,
            onSelectColors = { fg, bg -> viewModel.selectColors(fg, bg) },
            onDismiss = { showColorSheet = false },
        )
    }
}

@Composable
private fun StudioTypePickerSheet(
    visible: Boolean,
    hazeState: HazeState,
    selectedFormat: CodeFormat,
    selectedCategory: CodeCategory,
    onSelectCategory: (CodeCategory) -> Unit,
    onSelectFormat: (CodeFormat) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SpectraTheme.colors
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            SpectraCard(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
                containerColor = colors.surfaceCard,
                borderColor = colors.surfaceCardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.35f)),
                    )
                    Text(
                        text = stringResource(R.string.studio_category_label),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    CodeCategory.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { cat ->
                                val selected = selectedFormat == CodeFormat.QR_CODE && cat == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) colors.primaryButton else colors.surfaceCardAlt)
                                        .clickable { onSelectCategory(cat) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(cat.labelRes()),
                                        color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.studio_format_label),
                        color = colors.textSecondary,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    val formats = listOf(
                        CodeFormat.QR_CODE,
                        CodeFormat.EAN_13,
                        CodeFormat.EAN_8,
                        CodeFormat.UPC_A,
                        CodeFormat.CODE_128,
                        CodeFormat.PDF_417,
                        CodeFormat.DATA_MATRIX,
                        CodeFormat.AZTEC,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        formats.forEach { fmt ->
                            val selected = fmt == selectedFormat
                            Text(
                                text = fmt.displayName,
                                color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (selected) colors.primaryButton else colors.surfaceCardAlt)
                                    .clickable { onSelectFormat(fmt) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioColorSheet(
    visible: Boolean,
    hazeState: HazeState,
    fgColorArgb: Int,
    bgColorArgb: Int,
    contrastReport: com.spectra.app.domain.generator.ContrastReport,
    onSelectColors: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SpectraTheme.colors
    BackHandler(enabled = visible, onBack = onDismiss)

    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            SpectraCard(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
                containerColor = colors.surfaceCard,
                borderColor = colors.surfaceCardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(36.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.35f)),
                    )
                    Text(
                        text = stringResource(R.string.studio_colors_section),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.studio_fg_label),
                        swatches = ForegroundSwatches,
                        selectedArgb = fgColorArgb,
                        onSelect = { fg -> onSelectColors(fg, bgColorArgb) },
                    )
                    ColorSwatchRow(
                        label = stringResource(R.string.studio_bg_label),
                        swatches = BackgroundSwatches,
                        selectedArgb = bgColorArgb,
                        onSelect = { bg -> onSelectColors(fgColorArgb, bg) },
                    )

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
                            .clip(RoundedCornerShape(14.dp))
                            .background(badgeColor.copy(alpha = 0.16f))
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

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        Text(
                            text = stringResource(R.string.action_done),
                            color = colors.onPrimaryButton,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.primaryButton)
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 22.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchRow(
    label: String,
    swatches: List<Int>,
    selectedArgb: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = SpectraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = label, color = colors.textSecondary, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            swatches.forEach { argb ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.accent else colors.surfaceCardBorder,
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
    val err = (state.validation as? ValidationResult.Invalid)?.error
        ?: return stringResource(R.string.studio_val_invalid_form)
    return when (err) {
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
