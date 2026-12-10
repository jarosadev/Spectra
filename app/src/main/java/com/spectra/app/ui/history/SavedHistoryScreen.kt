package com.spectra.app.ui.history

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spectra.app.R
import com.spectra.app.domain.model.CodeCategory
import com.spectra.app.domain.model.CodeItem
import com.spectra.app.domain.model.CodeSource
import com.spectra.app.domain.model.HistoryFilter
import com.spectra.app.ui.components.LiquidGlassCard
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.home.icon
import com.spectra.app.ui.home.labelRes
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState

private fun HistoryFilter.labelRes(): Int = when (this) {
    HistoryFilter.ALL -> R.string.filter_all
    HistoryFilter.FAVORITES -> R.string.filter_favorites
    HistoryFilter.SCANNED -> R.string.filter_scanned
    HistoryFilter.GENERATED -> R.string.filter_generated
}

@Composable
fun SavedHistoryScreen(
    hazeState: HazeState,
    viewModel: SavedViewModel,
    onItemClick: (CodeItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = SpectraTheme.colors
    val state by viewModel.uiState.collectAsState()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hasActiveFilter = state.query.isNotBlank() ||
        state.filter != HistoryFilter.ALL ||
        state.selectedCategory != null

    Column(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.saved_title),
                color = colors.textPrimary,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            if (state.items.isNotEmpty()) {
                Text(
                    text = state.items.size.toString(),
                    color = colors.accent,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.18f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        // Liquid Glass Search Bar
        LiquidGlassPill(
            hazeState = hazeState,
            tint = colors.glassTintStrong,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.saved_search_placeholder),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    BasicTextField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.query.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        tint = colors.textSecondary,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .clickable { viewModel.setQuery("") }
                            .padding(2.dp),
                    )
                }
            }
        }

        // Primary HistoryFilter chips
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HistoryFilter.entries.forEach { option ->
                val selected = option == state.filter
                Text(
                    text = stringResource(option.labelRes()),
                    color = if (selected) colors.onAccent else colors.textPrimary,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) colors.accent else colors.glassTint)
                        .clickable { viewModel.setFilter(option) }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Combinable CodeCategory chips
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CategoryFilterChip(
                label = stringResource(R.string.saved_category_all),
                selected = state.selectedCategory == null,
                onClick = { viewModel.setCategory(null) },
            )
            CodeCategory.entries.forEach { cat ->
                CategoryFilterChip(
                    label = stringResource(cat.labelRes()),
                    selected = state.selectedCategory == cat,
                    onClick = { viewModel.setCategory(if (state.selectedCategory == cat) null else cat) },
                )
            }
        }

        if (state.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                LiquidGlassCard(hazeState = hazeState, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                if (hasActiveFilter) R.string.saved_no_matches_title else R.string.recent_empty_title,
                            ),
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                if (hasActiveFilter) R.string.saved_no_matches_subtitle else R.string.recent_empty_subtitle,
                            ),
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomInset + 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.items, key = { it.id }) { item ->
                    SavedHistoryRow(
                        hazeState = hazeState,
                        item = item,
                        onClick = { onItemClick(item) },
                        onFavorite = { viewModel.toggleFavorite(item) },
                        onDelete = { viewModel.delete(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = SpectraTheme.colors
    Text(
        text = label,
        color = if (selected) colors.accent else colors.textSecondary,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.accent.copy(alpha = 0.20f) else colors.glassTint)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun SavedHistoryRow(
    hazeState: HazeState,
    item: CodeItem,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = SpectraTheme.colors
    LiquidGlassCard(
        hazeState = hazeState,
        shape = RoundedCornerShape(22.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.category.icon(), null, tint = colors.accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.displayTitle,
                    color = colors.textPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${item.format.displayName} · " + stringResource(
                        if (item.source == CodeSource.SCANNED) R.string.source_scanned else R.string.source_generated,
                    ),
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = stringResource(R.string.cd_favorite_toggle),
                tint = if (item.isFavorite) colors.accent else colors.textSecondary,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onFavorite).padding(8.dp),
            )
            Icon(
                imageVector = Icons.Rounded.Delete,
                contentDescription = stringResource(R.string.cd_delete_item),
                tint = colors.textSecondary,
                modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onDelete).padding(8.dp),
            )
        }
    }
}
