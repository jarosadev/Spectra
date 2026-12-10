package com.spectra.app.ui.settings

import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.spectra.app.R
import com.spectra.app.domain.model.AuroraAccent
import com.spectra.app.domain.model.ThemePreference
import com.spectra.app.ui.components.GlassSegmentedControl
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.history.BulkConfirmGlassDialog
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState

@Composable
fun SettingsScreen(
    hazeState: HazeState,
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val prefs = state.preferences
    var showClearDialog by remember { mutableStateOf(false) }

    val clearedNotice = stringResource(R.string.settings_cleared_notice)
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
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
                        text = stringResource(R.string.settings_title),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Appearance & Language Card
            item {
                LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.appearance_sheet_title),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )

                        SettingsSubLabel(R.string.appearance_theme_section)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            GlassSegmentedControl(
                                hazeState = hazeState,
                                options = listOf(
                                    ThemePreference.DARK to stringResource(R.string.theme_dark),
                                    ThemePreference.LIGHT to stringResource(R.string.theme_light),
                                    ThemePreference.SYSTEM to stringResource(R.string.theme_system),
                                ),
                                selected = prefs.themePreference,
                                onSelect = viewModel::setTheme,
                            )
                        }

                        SettingsSubLabel(R.string.appearance_aurora_section)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            GlassSegmentedControl(
                                hazeState = hazeState,
                                options = listOf(
                                    AuroraAccent.EMERALD to stringResource(R.string.aurora_emerald),
                                    AuroraAccent.OCEAN to stringResource(R.string.aurora_ocean),
                                    AuroraAccent.AMETHYST to stringResource(R.string.aurora_amethyst),
                                ),
                                selected = prefs.auroraAccent,
                                onSelect = viewModel::setAccent,
                            )
                        }

                        SettingsSubLabel(R.string.appearance_language_section)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            GlassSegmentedControl(
                                hazeState = hazeState,
                                options = listOf(
                                    "" to stringResource(R.string.language_system),
                                    "es" to stringResource(R.string.language_spanish),
                                    "en" to stringResource(R.string.language_english),
                                ),
                                selected = prefs.languageTag,
                                onSelect = { tag ->
                                    viewModel.setLanguageTag(tag)
                                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                                },
                            )
                        }
                    }
                }
            }

            // Scanner Behavior Switches Card
            item {
                LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_scanner_section),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_haptic_title),
                            subtitle = stringResource(R.string.settings_haptic_subtitle),
                            checked = prefs.hapticEnabled,
                            onCheckedChange = viewModel::setHapticEnabled,
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_autocopy_title),
                            subtitle = stringResource(R.string.settings_autocopy_subtitle),
                            checked = prefs.autoCopyEnabled,
                            onCheckedChange = viewModel::setAutoCopyEnabled,
                        )
                        SettingsSwitchRow(
                            title = stringResource(R.string.settings_batch_title),
                            subtitle = stringResource(R.string.settings_batch_subtitle),
                            checked = prefs.batchScanDefault,
                            onCheckedChange = viewModel::setBatchScanDefault,
                        )
                    }
                }
            }

            // 100% Offline & Private Card
            item {
                LiquidGlassCard(
                    hazeState = hazeState,
                    tint = colors.accent.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = colors.accent, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_privacy_title),
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = stringResource(R.string.settings_saved_count, state.savedCount),
                                    color = colors.accent,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.settings_privacy_body),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )

                        if (state.savedCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFFEF4444).copy(alpha = 0.20f))
                                    .clickable { showClearDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(20.dp))
                                Box(Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.history_clear_all),
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showClearDialog) {
            BulkConfirmGlassDialog(
                hazeState = hazeState,
                title = stringResource(R.string.history_confirm_clear_title),
                body = stringResource(R.string.history_confirm_clear_body),
                confirmLabel = stringResource(R.string.history_clear_all),
                onCancel = { showClearDialog = false },
                onConfirm = {
                    showClearDialog = false
                    viewModel.clearHistory {
                        Toast.makeText(context, clearedNotice, Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
    }
}

@Composable
private fun SettingsSubLabel(resId: Int) {
    Text(
        text = stringResource(resId),
        color = SpectraTheme.colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = SpectraTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.glassTint)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, color = colors.textSecondary, style = MaterialTheme.typography.labelMedium)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
            ),
        )
    }
}
