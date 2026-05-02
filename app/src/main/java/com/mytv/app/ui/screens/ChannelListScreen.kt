package com.mytv.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mytv.app.data.model.Channel
import com.mytv.app.data.model.Source
import com.mytv.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelListScreen(
    viewModel: ChannelViewModel,
    onChannelClick: (Channel) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val groups by viewModel.selectedGroup.collectAsState()
    val showFavorites by viewModel.showFavorites.collectAsState()
    val showStable by viewModel.showStable.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sources by viewModel.sources.collectAsState()

    var showAddSourceDialog by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        TopBar(
            showFavorites = showFavorites,
            showStable = showStable,
            searchQuery = searchQuery,
            onFavoritesToggle = { viewModel.toggleFavorites() },
            onStableToggle = { viewModel.toggleStable() },
            onSearch = { viewModel.search(it) },
            onSettingsClick = { showSettings = true },
            channelCount = when (uiState) {
                is ChannelUiState.Success -> (uiState as ChannelUiState.Success).displayedChannels
                else -> 0
            },
            workingCount = when (uiState) {
                is ChannelUiState.Success -> (uiState as ChannelUiState.Success).workingChannels
                else -> 0
            }
        )

        when (uiState) {
            is ChannelUiState.Loading -> LoadingState()
            is ChannelUiState.Empty -> EmptyState(
                hasSources = sources.isNotEmpty(),
                onAddSource = { showAddSourceDialog = true },
                onRefresh = { viewModel.updateAllSources {} }
            )
            is ChannelUiState.Success -> {
                val state = uiState as ChannelUiState.Success
                GroupFilter(
                    groups = state.groups,
                    selectedGroup = groups,
                    onSelectGroup = { viewModel.selectGroup(it) },
                    showStable = showStable,
                    onToggleStable = { viewModel.toggleStable() }
                )
                ChannelGrid(
                    channelGroups = state.channelGroups,
                    favorites = state.favorites,
                    showFavoritesOnly = showFavorites,
                    onChannelClick = onChannelClick,
                    onFavoriteToggle = { channelId, isFav ->
                        viewModel.toggleFavorite(channelId, isFav)
                    }
                )
            }
        }
        }

        if (showAddSourceDialog) {
            AddSourceDialog(
                onDismiss = { showAddSourceDialog = false },
                onAdd = { name, url ->
                    viewModel.addSource(name, url)
                    showAddSourceDialog = false
                }
            )
        }

        if (showSettings) {
            SettingsPanel(
                sources = sources,
                onDismiss = { showSettings = false },
                onRemoveSource = { viewModel.removeSource(it) },
                onAddSource = { showAddSourceDialog = true },
                onUpdateAll = { viewModel.updateAllSources {} },
                onCheckChannels = { viewModel.checkAllChannelsWorking() }
            )
        }
    }
}

@Composable
private fun TopBar(
    showFavorites: Boolean,
    showStable: Boolean,
    searchQuery: String,
    onFavoritesToggle: () -> Unit,
    onStableToggle: () -> Unit,
    onSearch: (String) -> Unit,
    onSettingsClick: () -> Unit,
    channelCount: Int,
    workingCount: Int = channelCount
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x80000000),
                        Color(0x00000000)
                    )
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LiveTv,
                    contentDescription = null,
                    tint = Primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MyTV",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onFavoritesToggle) {
                    Icon(
                        imageVector = if (showFavorites) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "Favorites",
                        tint = if (showFavorites) Primary else TextSecondary
                    )
                }
                IconButton(onClick = { expanded = true }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = TextSecondary
                    )
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextSecondary
                    )
                }
            }
        }

        if (expanded) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearch,
                placeholder = { Text("Search channels...", color = TextMuted) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = SurfaceLight,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextSecondary
                ),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (showStable) "$workingCount stable channels" else "$channelCount channels",
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
            if (!showStable) {
                IconButton(
                    onClick = onStableToggle,
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Show Stable Only",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupFilter(
    groups: List<String>,
    selectedGroup: String?,
    onSelectGroup: (String?) -> Unit,
    showStable: Boolean = false,
    onToggleStable: () -> Unit = {}
) {
    LazyRow(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedGroup == null && !showStable,
                onClick = { onSelectGroup(null) },
                label = { Text("All", color = if (selectedGroup == null && !showStable) TextPrimary else TextSecondary) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = TextPrimary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
        item {
            FilterChip(
                selected = showStable,
                onClick = onToggleStable,
                label = { Text("Stable", color = if (showStable) TextPrimary else TextSecondary) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = TextPrimary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
        items(groups) { group ->
            FilterChip(
                selected = selectedGroup == group,
                onClick = { onSelectGroup(group) },
                label = { Text(group, color = if (selectedGroup == group) TextPrimary else TextSecondary) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = TextPrimary
                ),
                shape = RoundedCornerShape(20.dp)
            )
        }
    }
}

@Composable
private fun ChannelGrid(
    channelGroups: List<ChannelGroupUi>,
    favorites: List<Channel>,
    showFavoritesOnly: Boolean,
    onChannelClick: (Channel) -> Unit,
    onFavoriteToggle: (Long, Boolean) -> Unit
) {
    val channels = if (showFavoritesOnly) favorites else channelGroups.flatMap { it.channels }

    if (channels.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("No channels found", color = TextMuted, style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 180.dp),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        items(channels, key = { it.id }) { channel ->
            ChannelCard(
                channel = channel,
                onClick = { onChannelClick(channel) },
                onFavoriteToggle = onFavoriteToggle
            )
        }
    }
}

@Composable
private fun ChannelCard(
    channel: Channel,
    onClick: () -> Unit,
    onFavoriteToggle: (Long, Boolean) -> Unit
) {
    var isFavorite by remember { mutableStateOf(channel.isFavorite) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .clickable(onClick = onClick)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(12.dp),
                spotColor = CardShadow
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = CardBackground
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (channel.logo != null && channel.logo.isNotEmpty()) {
                AsyncImage(
                    model = channel.logo,
                    contentDescription = channel.name,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(SurfaceLight),
                    contentScale = ContentScale.Fit,
                    error = null
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Primary, AccentSecondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = channel.name.take(1),
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = TextPrimary
                )
                Text(
                    text = channel.group,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = TextMuted
                )
            }

            IconButton(
                modifier = Modifier.size(24.dp),
                onClick = {
                    isFavorite = !isFavorite
                    onFavoriteToggle(channel.id, isFavorite)
                }
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Primary else TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                color = Primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Loading channels...",
                color = TextSecondary,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun EmptyState(
    hasSources: Boolean,
    onAddSource: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.LiveTv,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (hasSources) "No channels loaded" else "No sources added",
                color = TextSecondary,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (hasSources) "Pull down to refresh or add more sources"
                else "Add an M3U source to get started",
                color = TextMuted,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onAddSource,
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Add Source")
                }
                if (hasSources) {
                    OutlinedButton(
                        onClick = onRefresh,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Refresh")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddSourceDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add M3U Source", color = TextPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = SurfaceLight
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("M3U URL", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Primary,
                        unfocusedBorderColor = SurfaceLight
                    ),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(name, url) },
                enabled = name.isNotBlank() && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
private fun SettingsPanel(
    sources: List<Source>,
    onDismiss: () -> Unit,
    onRemoveSource: (Source) -> Unit,
    onAddSource: () -> Unit,
    onUpdateAll: () -> Unit,
    onCheckChannels: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sources", color = TextPrimary) },
        text = {
            Column(modifier = Modifier.widthIn(min = 300.dp)) {
                if (sources.isEmpty()) {
                    Text("No sources configured", color = TextMuted)
                } else {
                    sources.forEach { source ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(source.name, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "${source.channelCount} channels",
                                    color = TextMuted,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            IconButton(onClick = { onRemoveSource(source) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCheckChannels,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentSecondary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Check Channels")
                }
                Button(
                    onClick = { onUpdateAll(); onDismiss() },
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Update All")
                }
                Button(
                    onClick = onAddSource,
                    colors = ButtonDefaults.buttonColors(containerColor = Accent),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Add Source")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextSecondary)
            }
        },
        containerColor = SurfaceDark,
        shape = RoundedCornerShape(16.dp)
    )
}
