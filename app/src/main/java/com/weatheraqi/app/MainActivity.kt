package com.weatheraqi.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.weatheraqi.app.ui.AppTab
import com.weatheraqi.app.ui.WeatherAqiViewModel
import com.weatheraqi.app.ui.components.AppScreenBackdrop
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.i18n.appStringsFor
import com.weatheraqi.app.ui.screens.FavoritesScreen
import com.weatheraqi.app.ui.screens.HomeScreen
import com.weatheraqi.app.ui.screens.SettingsScreen
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors
import com.weatheraqi.app.ui.theme.WeatherAqiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as WeatherAqiApplication).container
        setContent {
            val vm: WeatherAqiViewModel = viewModel(
                factory = WeatherAqiViewModel.factory(appContainer)
            )
            WeatherAqiApp(viewModel = vm)
        }
    }
}

@Composable
fun WeatherAqiApp(viewModel: WeatherAqiViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.appLanguage) { appStringsFor(uiState.appLanguage) }

    WeatherAqiTheme(themeMode = uiState.appThemeMode) {
        CompositionLocalProvider(LocalAppStrings provides strings) {
            val ext = LocalWeatherAqiColors.current
            val locationPermissions = arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
            val permissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val granted = results.values.any { it }
                viewModel.onLocationPermissionResult(granted)
            }

            LaunchedEffect(Unit) {
                if (uiState.selectedStationId == null && uiState.needsLocationPermission) {
                    permissionLauncher.launch(locationPermissions)
                }
            }

            // Full edge-to-edge backdrop behind status bar, content, and rounded bottom bar corners
            AppScreenBackdrop(modifier = Modifier.fillMaxSize()) {
                val topBorderColor = if (ext.isDark) Color(0xFF283252) else Color(0xFFE2EAF8)
                val selectedIconTint = if (ext.isDark) Color(0xFFF4F7FF) else MaterialTheme.colorScheme.primary
                val selectedTextTint = if (ext.isDark) Color(0xFFA5B8FF) else MaterialTheme.colorScheme.primary

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        Surface(
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                            color = ext.navBg,
                            shadowElevation = if (ext.isDark) 0.dp else 8.dp,
                            modifier = Modifier.drawWithContent {
                                drawContent()
                                val r = 22.dp.toPx()
                                val strokePx = 1.dp.toPx()
                                val half = strokePx / 2f
                                val topPath = Path().apply {
                                    moveTo(half, r)
                                    arcTo(
                                        rect = Rect(half, half, r * 2f - half, r * 2f - half),
                                        startAngleDegrees = 180f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                    lineTo(size.width - r, half)
                                    arcTo(
                                        rect = Rect(
                                            size.width - r * 2f + half,
                                            half,
                                            size.width - half,
                                            r * 2f - half
                                        ),
                                        startAngleDegrees = 270f,
                                        sweepAngleDegrees = 90f,
                                        forceMoveTo = false
                                    )
                                }
                                drawPath(
                                    path = topPath,
                                    color = topBorderColor,
                                    style = Stroke(width = strokePx)
                                )
                            }
                        ) {
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.selectedTab == tab
                                    val icon = when (tab) {
                                        AppTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                                        AppTab.FAVORITES -> if (selected) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
                                        AppTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                                    }
                                    val tabTitle = strings.tabLabel(tab)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = { Icon(icon, contentDescription = tabTitle) },
                                        label = { Text(tabTitle) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = selectedIconTint,
                                            selectedTextColor = selectedTextTint,
                                            indicatorColor = ext.navActiveBg,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val contentModifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)

                    when (uiState.selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onRefresh = viewModel::refreshHome,
                            onToggleFavorite = viewModel::toggleCurrentFeedFavorite,
                            onSelectStation = { stationId -> viewModel.selectStationAndOpenHome(stationId) },
                            onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                            onRequestLocationPermission = { permissionLauncher.launch(locationPermissions) },
                            onGoToSearch = { viewModel.selectTab(AppTab.FAVORITES) },
                            modifier = contentModifier
                        )

                        AppTab.FAVORITES -> FavoritesScreen(
                            uiState = uiState,
                            onQueryChange = viewModel::onSearchQueryChange,
                            onClearQuery = viewModel::clearSearchQuery,
                            onSubmitSearch = viewModel::submitSearch,
                            onSelectStation = { stationId -> viewModel.selectStationAndOpenHome(stationId) },
                            onToggleSearchFavorite = viewModel::toggleSearchItemFavorite,
                            onRemoveFavorite = viewModel::removeFavorite,
                            onRefreshAllFavorites = viewModel::refreshAllFavorites,
                            modifier = contentModifier
                        )

                        AppTab.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onSelectThemeMode = viewModel::setAppThemeMode,
                            onSelectLanguage = viewModel::setAppLanguage,
                            onSelectRefreshInterval = viewModel::setRefreshInterval,
                            onSelectStandard = viewModel::setAqiStandard,
                            onSelectMeasurementUnit = viewModel::setMeasurementUnit,
                            onSelectWidgetVisualStyle = viewModel::setWidgetVisualStyle,
                            onSelectWidgetScrimDensity = viewModel::setWidgetScrimDensity,
                            onSelectCornerStyle = viewModel::setWidgetCornerStyle,
                            onSelectTextWeight = viewModel::setAqiTextWeight,
                            onSelectColorPalette = viewModel::setAqiColorPalette,
                            onSaveCustomToken = viewModel::saveCustomToken,
                            onClearCustomToken = viewModel::clearCustomToken,
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }
}
