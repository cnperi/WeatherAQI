package com.weatheraqi.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.FavoriteStation
import com.weatheraqi.app.data.model.SearchStationItem
import com.weatheraqi.app.data.model.StationNameFormatter
import com.weatheraqi.app.ui.WeatherAqiUiState
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors

private enum class FavoritesViewMode {
    LIST,
    MAP
}

@Composable
fun FavoritesScreen(
    uiState: WeatherAqiUiState,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSubmitSearch: () -> Unit,
    onSelectStation: (Int?) -> Unit,
    onToggleSearchFavorite: (SearchStationItem) -> Unit,
    onRemoveFavorite: (Int) -> Unit,
    onRefreshAllFavorites: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    var viewMode by rememberSaveable { mutableStateOf(FavoritesViewMode.LIST) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val showingSearchResults = uiState.isSearching || uiState.hasSearched || uiState.searchError != null

    Column(modifier = modifier.fillMaxSize()) {
            // Top Header (elevated zIndex so MapView can never overlap)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.favoritesTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FavoritesModeToggle(
                    selected = viewMode,
                    listLabel = strings.modeList,
                    mapLabel = strings.modeMap,
                    onSelect = { viewMode = it }
                )
            }

            when (viewMode) {
                FavoritesViewMode.LIST -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onQueryChange,
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = ext.cardBg,
                                unfocusedContainerColor = ext.cardBg,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = ext.cardBorder
                            ),
                            placeholder = { Text(strings.searchPlaceholder) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty() || showingSearchResults) {
                                    IconButton(onClick = onClearQuery) {
                                        Icon(Icons.Filled.Clear, contentDescription = strings.clear)
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboardController?.hide()
                                    onSubmitSearch()
                                }
                            )
                        )
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                onSubmitSearch()
                            },
                            enabled = !uiState.isSearching,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.searchButton)
                        }
                    }

                    if (uiState.isSearching) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    if (showingSearchResults) {
                        SearchResultsSection(
                            uiState = uiState,
                            onClearSearch = onClearQuery,
                            onRetrySearch = onSubmitSearch,
                            onSelectStation = { stationId -> onSelectStation(stationId) },
                            onToggleFavorite = onToggleSearchFavorite
                        )
                    } else {
                        FavoritesListContent(
                            uiState = uiState,
                            onSelectStation = onSelectStation,
                            onRemoveFavorite = onRemoveFavorite
                        )
                    }
                }

                FavoritesViewMode.MAP -> FavoritesMapSection(
                    uiState = uiState,
                    onSelectStation = onSelectStation,
                    onRefreshAllFavorites = onRefreshAllFavorites,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                )
            }
        }
}

@Composable
private fun FavoritesModeToggle(
    selected: FavoritesViewMode,
    listLabel: String,
    mapLabel: String,
    onSelect: (FavoritesViewMode) -> Unit
) {
    val ext = LocalWeatherAqiColors.current
    Surface(
        shape = RoundedCornerShape(50),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FavoritesViewMode.entries.forEach { mode ->
                val active = mode == selected
                val label = if (mode == FavoritesViewMode.LIST) listLabel else mapLabel
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                        )
                        .clickable { onSelect(mode) }
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (active) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultsSection(
    uiState: WeatherAqiUiState,
    onClearSearch: () -> Unit,
    onRetrySearch: () -> Unit,
    onSelectStation: (Int) -> Unit,
    onToggleFavorite: (SearchStationItem) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${strings.searchResultsPrefix} (${uiState.searchResults.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onClearSearch) {
                Text(strings.backToFavorites)
            }
        }

        if (uiState.searchError != null) {
            ErrorBanner(
                message = uiState.searchError,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                onRetry = if (uiState.searchQuery.isNotBlank()) onRetrySearch else null
            )
        }

        if (uiState.hasSearched && !uiState.isSearching && uiState.searchResults.isEmpty() && uiState.searchError == null) {
            Text(
                text = strings.noSearchMatch,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.searchResults, key = { it.uid }) { item ->
                    val isFav = uiState.favoriteIds.contains(item.uid)
                    SearchStationCard(
                        item = item,
                        isFavorite = isFav,
                        palette = uiState.aqiColorPalette,
                        onClick = { onSelectStation(item.uid) },
                        onToggleFavorite = { onToggleFavorite(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchStationCard(
    item: SearchStationItem,
    isFavorite: Boolean,
    palette: AqiColorPalette,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    val displayName = StationNameFormatter.formatStationName(item.name, strings.isEnglish)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ext.cardBg,
        border = BorderStroke(1.dp, ext.cardBorder),
        shadowElevation = if (ext.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AqiBadge(aqi = item.aqi, palette = palette)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = buildString {
                    append(strings.aqiLevelLabel(item.level))
                    if (!item.observedAt.isNullOrBlank()) {
                        append(" · ")
                        append(item.observedAt)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavorite) strings.unfavorite else strings.favorite,
                    tint = if (isFavorite) {
                        Color(0xFFEF4444)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun FavoritesListContent(
    uiState: WeatherAqiUiState,
    onSelectStation: (Int?) -> Unit,
    onRemoveFavorite: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "ip_location") {
            val isSelected = uiState.selectedStationId == null
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onSelectStation(null) },
                shape = RoundedCornerShape(18.dp),
                color = if (isSelected) ext.navActiveBg else ext.cardBg,
                border = BorderStroke(
                    if (isSelected) 1.5.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder
                ),
                shadowElevation = if (ext.isDark) 0.dp else 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.currentLocationAuto,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.currentLocationAutoSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (isSelected) {
                        SelectedTag()
                    }
                }
            }
        }

        item(key = "section_header") {
            Text(
                text = "${strings.savedStationsPrefix} (${uiState.favorites.size})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (uiState.favorites.isEmpty()) {
            item(key = "empty_favorites") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = ext.cardBg,
                    border = BorderStroke(1.dp, ext.cardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.emptyFavoritesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = strings.emptyFavoritesBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.favorites, key = { it.stationId }) { fav ->
                val matchingFeedAqi = uiState.displayFeed
                    ?.takeIf { it.stationId == fav.stationId }
                    ?.aqi
                val displayAqi = resolveFavoriteDisplayAqi(
                    fav = fav,
                    standard = uiState.aqiStandard,
                    matchingFeedAqi = matchingFeedAqi
                )
                FavoriteStationCard(
                    station = fav,
                    displayAqi = displayAqi,
                    isSelected = uiState.selectedStationId == fav.stationId,
                    palette = uiState.aqiColorPalette,
                    onSelect = { onSelectStation(fav.stationId) },
                    onDelete = { onRemoveFavorite(fav.stationId) }
                )
            }
        }
    }
}

@Composable
private fun FavoriteStationCard(
    station: FavoriteStation,
    displayAqi: Int?,
    isSelected: Boolean,
    palette: AqiColorPalette,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
    val ext = LocalWeatherAqiColors.current
    val displayName = StationNameFormatter.formatStationName(station.name, strings.isEnglish)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) ext.navActiveBg else ext.cardBg,
        border = BorderStroke(
            if (isSelected) 1.5.dp else 1.dp,
            if (isSelected) MaterialTheme.colorScheme.primary else ext.cardBorder
        ),
        shadowElevation = if (ext.isDark) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AqiBadge(aqi = displayAqi, palette = palette)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = displayName,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isSelected) {
                        SelectedTag()
                    }
                }
                Text(
                    text = station.lastUpdated?.let { "${strings.updatedAtPrefix}$it" }
                        ?: "${strings.stationPrefix}${station.stationId}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = strings.deleteFavorite,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SelectedTag() {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primary
    ) {
        Text(
            text = strings.activeHomeBadge,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}
