package com.spectra.app.ui.home

import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeFormat
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.ThemePreference
import com.spectra.app.ui.components.GlassSegmentedControl
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.components.LiquidGlassSurface
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState

private enum class CreateMode { QR, BARCODE }

@Composable
fun HomeBentoScreen(
    hazeState: HazeState,
    uiState: HomeUiState,
    onClipboardEvaluated: (String?) -> Unit,
    onUseClipboard: () -> Unit,
    onDismissClipboard: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onAccentSelected: (AuroraAccent) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onViewAll: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenStudio: (CodeCategory, CodeFormat, String?) -> Unit = { _, _, _ -> },
    onRecentClick: (CodeItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    var mode by rememberSaveable { mutableStateOf(CreateMode.QR) }
    var showAppearance by rememberSaveable { mutableStateOf(false) }

    // Clipboard may only be read while our window has focus (Android 10+).
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) {
        if (windowFocused) onClipboardEvaluated(readClipboardText(context))
    }

    val savedToast = stringResource(R.string.clipboard_saved_notice)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp, end = 20.dp, top = 12.dp, bottom = bottomInset + 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                TopBar(
                    hazeState = hazeState,
                    languageTag = uiState.preferences.languageTag,
                    onAppearanceClick = onOpenSettings,
                )
            }
            uiState.clipboard?.let { clip ->
                item {
                    ClipboardPill(
                        hazeState = hazeState,
                        suggestion = clip,
                        onOpenInStudio = {
                            onOpenStudio(clip.category, CodeFormat.QR_CODE, clip.text)
                        },
                        onUse = {
                            onUseClipboard()
                            Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                        },
                        onDismiss = onDismissClipboard,
                    )
                }
            }
            item {
                GlassSegmentedControl(
                    hazeState = hazeState,
                    options = listOf(
                        CreateMode.QR to stringResource(R.string.mode_qr),
                        CreateMode.BARCODE to stringResource(R.string.mode_barcode),
                    ),
                    selected = mode,
                    onSelect = { mode = it },
                )
            }
            item {
                SectionTitle(
                    if (mode == CreateMode.QR) R.string.section_quick_create else R.string.section_barcode_formats,
                )
            }
            item {
                if (mode == CreateMode.QR) {
                    QrBentoGrid(
                        hazeState = hazeState,
                        onOpenCategory = { cat -> onOpenStudio(cat, CodeFormat.QR_CODE, null) },
                        onOpen1D = { mode = CreateMode.BARCODE },
                    )
                } else {
                    BarcodeBentoGrid(
                        hazeState = hazeState,
                        onOpenFormat = { fmt -> onOpenStudio(CodeCategory.TEXT, fmt, null) },
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SectionTitle(R.string.section_recent_activity)
                    Text(
                        text = stringResource(R.string.action_view_all),
                        color = colors.accent,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onViewAll)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
            if (uiState.recent.isEmpty()) {
                item { EmptyRecentCard(hazeState) }
            } else {
                items(uiState.recent.size) { index ->
                    val item = uiState.recent[index]
                    RecentRow(hazeState, item, onClick = { onRecentClick(item) })
                }
            }
        }

        AppearanceSheet(
            visible = showAppearance,
            hazeState = hazeState,
            preferences = uiState.preferences,
            onDismiss = { showAppearance = false },
            onThemeSelected = onThemeSelected,
            onAccentSelected = onAccentSelected,
            onLanguageSelected = onLanguageSelected,
        )
    }
}

private fun readClipboardText(context: Context): String? {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    if (!manager.hasPrimaryClip()) return null
    val clip = manager.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()
}

@Composable
private fun SectionTitle(titleRes: Int) {
    Text(
        text = stringResource(titleRes),
        color = SpectraTheme.colors.textPrimary,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun TopBar(hazeState: HazeState, languageTag: String, onAppearanceClick: () -> Unit) {
    val colors = SpectraTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall.copy(
                brush = Brush.horizontalGradient(listOf(colors.accent, colors.aurora.orbSecondary)),
            ),
            fontWeight = FontWeight.ExtraBold,
        )
        val cd = stringResource(R.string.cd_appearance)
        val label = languageTag.takeIf { it.isNotBlank() }?.uppercase()
            ?: stringResource(R.string.appearance_pill_label)
        LiquidGlassPill(hazeState = hazeState, onClick = onAppearanceClick) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = cd, tint = colors.accent, modifier = Modifier.size(20.dp))
                Text(label, color = colors.textPrimary, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun ClipboardPill(
    hazeState: HazeState,
    suggestion: ClipboardSuggestion,
    onOpenInStudio: () -> Unit,
    onUse: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassPill(
        hazeState = hazeState,
        tint = colors.accent.copy(alpha = 0.22f),
        onClick = onOpenInStudio,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Rounded.ContentPaste, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.clipboard_detected_title) + " · " +
                        stringResource(suggestion.category.clipboardLabelRes()),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                )
                Text(
                    text = suggestion.text,
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(R.string.clipboard_action_generate),
                color = colors.onAccent,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.accent)
                    .clickable(onClick = onUse)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_dismiss),
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(6.dp),
            )
        }
    }
}

@Composable
private fun QrBentoGrid(
    hazeState: HazeState,
    onOpenCategory: (CodeCategory) -> Unit,
    onOpen1D: () -> Unit,
) {
    val colors = SpectraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            HeroTile(
                hazeState = hazeState,
                category = CodeCategory.URL,
                subtitleRes = R.string.category_url_subtitle,
                tint = colors.accent.copy(alpha = 0.20f),
                modifier = Modifier.weight(1.15f),
                onClick = { onOpenCategory(CodeCategory.URL) },
            )
            HeroTile(
                hazeState = hazeState,
                category = CodeCategory.WIFI,
                subtitleRes = R.string.category_wifi_subtitle,
                tint = colors.aurora.orbSecondary.copy(alpha = 0.20f),
                modifier = Modifier.weight(1f),
                onClick = { onOpenCategory(CodeCategory.WIFI) },
            )
        }
        val tiles: List<Triple<ImageVector, Int, () -> Unit>> = listOf(
            Triple(CodeCategory.VCARD.icon(), R.string.category_vcard) { onOpenCategory(CodeCategory.VCARD) },
            Triple(CodeCategory.EVENT.icon(), R.string.category_event) { onOpenCategory(CodeCategory.EVENT) },
            Triple(CodeCategory.LOCATION.icon(), R.string.category_location) { onOpenCategory(CodeCategory.LOCATION) },
            Triple(CodeCategory.PHONE.icon(), R.string.category_phone) { onOpenCategory(CodeCategory.PHONE) },
            Triple(CodeCategory.EMAIL_SMS.icon(), R.string.category_email_sms) { onOpenCategory(CodeCategory.EMAIL_SMS) },
            Triple(Icons.Rounded.ViewWeek, R.string.category_barcode_1d, onOpen1D),
        )
        tiles.chunked(3).forEach { rowTiles ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                rowTiles.forEach { (icon, label, click) ->
                    CompactTile(hazeState, icon, stringResource(label), Modifier.weight(1f), click)
                }
            }
        }
    }
}

@Composable
private fun BarcodeBentoGrid(
    hazeState: HazeState,
    onOpenFormat: (CodeFormat) -> Unit,
) {
    val formats = listOf(CodeFormat.EAN_13, CodeFormat.EAN_8, CodeFormat.UPC_A, CodeFormat.CODE_128, CodeFormat.PDF_417, CodeFormat.DATA_MATRIX)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        formats.chunked(3).forEach { rowFormats ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                rowFormats.forEach { format ->
                    CompactTile(hazeState, Icons.Rounded.ViewWeek, format.displayName, Modifier.weight(1f)) {
                        onOpenFormat(format)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroTile(
    hazeState: HazeState,
    category: CodeCategory,
    subtitleRes: Int,
    tint: Color,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        tint = tint,
        shape = RoundedCornerShape(30.dp),
        onClick = onClick,
        modifier = modifier.height(168.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(category.icon(), contentDescription = null, tint = colors.textPrimary)
            }
            Column {
                Text(
                    text = stringResource(category.labelRes()),
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(subtitleRes),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun CompactTile(
    hazeState: HazeState,
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(24.dp),
        onClick = onClick,
        modifier = modifier.height(104.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(26.dp))
            Text(
                text = label,
                color = colors.textPrimary,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyRecentCard(hazeState: HazeState) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
            Text(
                stringResource(R.string.recent_empty_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.recent_empty_subtitle),
                color = colors.textSecondary,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RecentRow(hazeState: HazeState, item: CodeItem, onClick: () -> Unit) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.category.icon(), contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.displayTitle,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    item.rawValue,
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = stringResource(
                    if (item.source == CodeSource.SCANNED) R.string.source_scanned else R.string.source_generated,
                ),
                color = colors.textSecondary,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun AppearanceSheet(
    visible: Boolean,
    hazeState: HazeState,
    preferences: com.spectra.app.domain.model.UserPreferences,
    onDismiss: () -> Unit,
    onThemeSelected: (ThemePreference) -> Unit,
    onAccentSelected: (AuroraAccent) -> Unit,
    onLanguageSelected: (String) -> Unit,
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
            LiquidGlassSurface(
                hazeState = hazeState,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 32.dp),
                tint = colors.glassTintStrong,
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
                    Text(
                        stringResource(R.string.appearance_sheet_title),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    SheetLabel(R.string.appearance_theme_section)
                    ScrollableSegments {
                        GlassSegmentedControl(
                            hazeState = hazeState,
                            options = listOf(
                                ThemePreference.DARK to stringResource(R.string.theme_dark),
                                ThemePreference.LIGHT to stringResource(R.string.theme_light),
                                ThemePreference.SYSTEM to stringResource(R.string.theme_system),
                            ),
                            selected = preferences.themePreference,
                            onSelect = onThemeSelected,
                        )
                    }
                    SheetLabel(R.string.appearance_aurora_section)
                    ScrollableSegments {
                        GlassSegmentedControl(
                            hazeState = hazeState,
                            options = listOf(
                                AuroraAccent.EMERALD to stringResource(R.string.aurora_emerald),
                                AuroraAccent.OCEAN to stringResource(R.string.aurora_ocean),
                                AuroraAccent.AMETHYST to stringResource(R.string.aurora_amethyst),
                            ),
                            selected = preferences.auroraAccent,
                            onSelect = onAccentSelected,
                        )
                    }
                    SheetLabel(R.string.appearance_language_section)
                    ScrollableSegments {
                        GlassSegmentedControl(
                            hazeState = hazeState,
                            options = listOf(
                                "" to stringResource(R.string.language_system),
                                "en" to stringResource(R.string.language_english),
                                "es" to stringResource(R.string.language_spanish),
                            ),
                            selected = preferences.languageTag,
                            onSelect = onLanguageSelected,
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        Text(
                            text = stringResource(R.string.action_done),
                            color = colors.onAccent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable(onClick = onDismiss)
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetLabel(res: Int) {
    Text(
        stringResource(res),
        color = SpectraTheme.colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun ScrollableSegments(content: @Composable () -> Unit) {
    Row(modifier = Modifier.horizontalScroll(rememberScrollState())) { content() }
}
