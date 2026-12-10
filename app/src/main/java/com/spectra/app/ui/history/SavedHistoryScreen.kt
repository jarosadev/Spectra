package com.spectra.app.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.spectra.app.ui.components.LiquidGlassPill
import com.spectra.app.ui.components.LiquidGlassSurface
import com.spectra.app.ui.components.SpectraCard
import com.spectra.app.ui.home.icon
import com.spectra.app.ui.home.labelRes
import com.spectra.app.ui.theme.SpectraTheme
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

private enum class BulkConfirmMode { DELETE_SELECTED, CLEAR_ALL }

private fun HistoryFilter.labelRes(): Int = when (this) {
    HistoryFilter.ALL -> R.string.filter_all
    HistoryFilter.FAVORITES -> R.string.filter_favorites
    HistoryFilter.SCANNED -> R.string.filter_scanned
    HistoryFilter.GENERATED -> R.string.filter_generated
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(emptySet<Long>()) }
    var undoCandidate by remember { mutableStateOf<CodeItem?>(null) }
    var confirmDialog by remember { mutableStateOf<BulkConfirmMode?>(null) }

    // Auto-dismiss Undo banner after 4s
    LaunchedEffect(undoCandidate) {
        if (undoCandidate != null) {
            delay(4_000L)
            undoCandidate = null
        }
    }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds = emptySet()
    }

    fun toggleSelection(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
        if (selectedIds.isEmpty()) selectionMode = false
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            // Header / Multi-Select Action Bar
            if (selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LiquidGlassPill(
                        hazeState = hazeState,
                        onClick = {
                            selectionMode = false
                            selectedIds = emptySet()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_cancel),
                            tint = colors.textPrimary,
                            modifier = Modifier.padding(8.dp).size(20.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_selected_count, selectedIds.size),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (selectedIds.isNotEmpty()) {
                        LiquidGlassPill(
                            hazeState = hazeState,
                            tint = Color(0xFFEF4444).copy(alpha = 0.28f),
                            onClick = { confirmDialog = BulkConfirmMode.DELETE_SELECTED },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.history_delete_selected, selectedIds.size),
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                    LiquidGlassPill(
                        hazeState = hazeState,
                        onClick = { confirmDialog = BulkConfirmMode.CLEAR_ALL },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = stringResource(R.string.history_clear_all),
                            tint = colors.textSecondary,
                            modifier = Modifier.padding(8.dp).size(20.dp),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (state.items.isNotEmpty()) {
                        LiquidGlassPill(
                            hazeState = hazeState,
                            onClick = { selectionMode = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Checklist, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.history_select_mode),
                                    color = colors.textPrimary,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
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
                        color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) colors.primaryButton else colors.surfaceCard)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.Transparent else colors.surfaceCardBorder,
                                shape = CircleShape,
                            )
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
                    SpectraCard(modifier = Modifier.fillMaxWidth()) {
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
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = bottomInset + 128.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { item ->
                        val isSelected = item.id in selectedIds
                        if (selectionMode) {
                            SavedHistoryRow(
                                hazeState = hazeState,
                                item = item,
                                selectionMode = true,
                                selected = isSelected,
                                onClick = { toggleSelection(item.id) },
                                onLongClick = { toggleSelection(item.id) },
                                onFavorite = { viewModel.toggleFavorite(item) },
                            )
                        } else {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        undoCandidate = item
                                        viewModel.delete(item)
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                enableDismissFromStartToEnd = false,
                                backgroundContent = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(Color(0xFFEF4444).copy(alpha = 0.78f))
                                            .padding(horizontal = 20.dp),
                                        contentAlignment = Alignment.CenterEnd,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = stringResource(R.string.cd_delete_item),
                                            tint = Color.White,
                                        )
                                    }
                                },
                            ) {
                                SavedHistoryRow(
                                    hazeState = hazeState,
                                    item = item,
                                    selectionMode = false,
                                    selected = false,
                                    onClick = { onItemClick(item) },
                                    onLongClick = {
                                        selectionMode = true
                                        selectedIds = setOf(item.id)
                                    },
                                    onFavorite = { viewModel.toggleFavorite(item) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Undo Liquid Glass Banner suspended above the floating dock
        AnimatedVisibility(
            visible = undoCandidate != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, bottom = bottomInset + 104.dp),
        ) {
            undoCandidate?.let { deleted ->
                LiquidGlassPill(
                    hazeState = hazeState,
                    tint = colors.glassTintStrong,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${stringResource(R.string.history_deleted_undo)}: ${deleted.displayTitle}",
                            color = colors.textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        Text(
                            text = stringResource(R.string.history_undo),
                            color = colors.onAccent,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable {
                                    viewModel.restore(deleted)
                                    undoCandidate = null
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Liquid Glass Confirmation Dialog for Bulk Delete / Clear All
        confirmDialog?.let { mode ->
            BulkConfirmGlassDialog(
                hazeState = hazeState,
                title = when (mode) {
                    BulkConfirmMode.DELETE_SELECTED -> stringResource(R.string.history_confirm_delete_title)
                    BulkConfirmMode.CLEAR_ALL -> stringResource(R.string.history_confirm_clear_title)
                },
                body = when (mode) {
                    BulkConfirmMode.DELETE_SELECTED -> stringResource(R.string.history_confirm_delete_body, selectedIds.size)
                    BulkConfirmMode.CLEAR_ALL -> stringResource(R.string.history_confirm_clear_body)
                },
                confirmLabel = when (mode) {
                    BulkConfirmMode.DELETE_SELECTED -> stringResource(R.string.action_delete)
                    BulkConfirmMode.CLEAR_ALL -> stringResource(R.string.history_clear_all)
                },
                onCancel = { confirmDialog = null },
                onConfirm = {
                    when (mode) {
                        BulkConfirmMode.DELETE_SELECTED -> viewModel.deleteIds(selectedIds)
                        BulkConfirmMode.CLEAR_ALL -> viewModel.clearAll()
                    }
                    confirmDialog = null
                    selectionMode = false
                    selectedIds = emptySet()
                },
            )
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
            .background(if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceCard)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.35f) else colors.surfaceCardBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SavedHistoryRow(
    hazeState: HazeState,
    item: CodeItem,
    selectionMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onFavorite: () -> Unit,
) {
    val colors = SpectraTheme.colors
    SpectraCard(
        shape = RoundedCornerShape(22.dp),
        containerColor = if (selected) colors.accent.copy(alpha = 0.16f) else colors.surfaceCard,
        borderColor = if (selected) colors.accent else colors.surfaceCardBorder,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item.category.icon(), null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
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
            if (!selectionMode) {
                Icon(
                    imageVector = if (item.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = stringResource(R.string.cd_favorite_toggle),
                    tint = if (item.isFavorite) colors.accent else colors.textSecondary,
                    modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onFavorite).padding(8.dp),
                )
            }
        }
    }
}

@Composable
fun BulkConfirmGlassDialog(
    hazeState: HazeState,
    title: String,
    body: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val colors = SpectraTheme.colors
    BackHandler(onBack = onCancel)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel,
            ),
        contentAlignment = Alignment.Center,
    ) {
        LiquidGlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(28.dp),
            tint = colors.glassTintStrong,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(title, color = colors.textPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(body, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.glassTint)
                            .clickable(onClick = onCancel)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                    Text(
                        text = confirmLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444))
                            .clickable(onClick = onConfirm)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
