package com.weatheraqi.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.weatheraqi.app.BuildConfig
import com.weatheraqi.app.data.model.AppLanguage
import com.weatheraqi.app.data.model.AppThemeMode
import com.weatheraqi.app.data.model.AqiColorPalette
import com.weatheraqi.app.data.model.AqiColorResolver
import com.weatheraqi.app.data.model.AqiLevel
import com.weatheraqi.app.data.model.AqiStandard
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.Attribution
import com.weatheraqi.app.data.model.MeasurementUnit
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.data.model.StationNameFormatter
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetScrimDensity
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.ui.WeatherAqiUiState
import com.weatheraqi.app.ui.i18n.LocalAppStrings
import com.weatheraqi.app.ui.theme.LocalWeatherAqiColors

private enum class SettingsSection {
    THEME,
    LANGUAGE,
    REFRESH,
    WIDGET_STYLE,
    UNIT,
    STANDARD,
    TOKEN,
    ABOUT
}

@Composable
fun SettingsScreen(
    uiState: WeatherAqiUiState,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectRefreshInterval: (RefreshInterval) -> Unit,
    onSelectStandard: (AqiStandard) -> Unit,
    onSelectMeasurementUnit: (MeasurementUnit) -> Unit,
    onSelectWidgetVisualStyle: (WidgetVisualStyle) -> Unit,
    onSelectWidgetScrimDensity: (WidgetScrimDensity) -> Unit,
    onSelectCornerStyle: (WidgetCornerStyle) -> Unit,
    onSelectTextWeight: (AqiTextWeight) -> Unit,
    onSelectColorPalette: (AqiColorPalette) -> Unit,
    onSaveCustomToken: (String) -> Unit,
    onClearCustomToken: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    val strings = LocalAppStrings.current
    var expandedSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
    var tokenInput by remember { mutableStateOf("") }

    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) null else section
    }

    val tokenSummary = when {
        uiState.hasCustomToken -> strings.tokenCustomSummary
        uiState.hasBuiltInToken -> strings.tokenBuiltInSummary
        else -> strings.tokenUnsetSummary
    }

    Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "theme_card") {
                    ExpandableSettingsCard(
                        title = strings.secThemeTitle,
                        summary = strings.themeLabel(uiState.appThemeMode).substringBefore('（').substringBefore(" ("),
                        expanded = expandedSection == SettingsSection.THEME,
                        onToggle = { toggleSection(SettingsSection.THEME) }
                    ) {
                        Text(
                            text = strings.secThemeSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppThemeMode.entries.forEach { mode ->
                                UnifiedOptionCard(
                                    title = strings.themeLabel(mode),
                                    subtitle = strings.themeDesc(mode),
                                    selected = uiState.appThemeMode == mode,
                                    onClick = { onSelectThemeMode(mode) }
                                )
                            }
                        }
                    }
                }

                item(key = "language_card") {
                    ExpandableSettingsCard(
                        title = strings.secLanguageTitle,
                        summary = strings.languageLabel(uiState.appLanguage).substringBefore('（').substringBefore(" ("),
                        expanded = expandedSection == SettingsSection.LANGUAGE,
                        onToggle = { toggleSection(SettingsSection.LANGUAGE) }
                    ) {
                        Text(
                            text = strings.secLanguageSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                UnifiedOptionCard(
                                    title = strings.languageLabel(lang),
                                    subtitle = strings.languageDesc(lang),
                                    selected = uiState.appLanguage == lang,
                                    onClick = { onSelectLanguage(lang) }
                                )
                            }
                        }
                    }
                }

                item(key = "refresh_card") {
                    ExpandableSettingsCard(
                        title = strings.secRefreshTitle,
                        summary = strings.secRefreshSummary(strings.refreshLabel(uiState.refreshInterval)),
                        expanded = expandedSection == SettingsSection.REFRESH,
                        onToggle = { toggleSection(SettingsSection.REFRESH) }
                    ) {
                        Text(
                            text = strings.secRefreshDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        RefreshInterval.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { interval ->
                                    UnifiedOptionCard(
                                        title = strings.refreshLabel(interval),
                                        selected = uiState.refreshInterval == interval,
                                        onClick = { onSelectRefreshInterval(interval) },
                                        modifier = Modifier.weight(1f),
                                        compact = true
                                    )
                                }
                            }
                        }
                        Text(
                            text = strings.secRefreshNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item(key = "widget_style_card") {
                    val visualSummary = strings.widgetVisualStyleLabel(uiState.widgetVisualStyle)
                        .substringBefore('（')
                        .substringBefore(" (")
                    val cornerSummary = strings.cornerStyleLabel(uiState.widgetCornerStyle)
                    val weightSummary = strings.textWeightLabel(uiState.aqiTextWeight).substringBefore('（')

                    ExpandableSettingsCard(
                        title = strings.secWidgetTitle,
                        summary = "$visualSummary · $cornerSummary · $weightSummary",
                        expanded = expandedSection == SettingsSection.WIDGET_STYLE,
                        onToggle = { toggleSection(SettingsSection.WIDGET_STYLE) }
                    ) {
                        Text(
                            text = strings.widgetVisualStyleHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WidgetVisualStyle.entries.forEach { visual ->
                                UnifiedOptionCard(
                                    title = strings.widgetVisualStyleLabel(visual),
                                    subtitle = strings.widgetVisualStyleDesc(visual),
                                    selected = uiState.widgetVisualStyle == visual,
                                    onClick = { onSelectWidgetVisualStyle(visual) }
                                )
                            }
                        }

                        if (uiState.widgetVisualStyle == WidgetVisualStyle.WEATHER_SCENIC) {
                            Text(
                                text = strings.widgetScrimDensityHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetScrimDensity.entries.forEach { density ->
                                    UnifiedOptionCard(
                                        title = strings.scrimDensityLabel(density),
                                        selected = uiState.widgetScrimDensity == density,
                                        onClick = { onSelectWidgetScrimDensity(density) },
                                        modifier = Modifier.weight(1f),
                                        compact = true
                                    )
                                }
                            }
                        }

                        Text(
                            text = strings.widgetCornerStyleHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WidgetCornerStyle.entries.forEach { style ->
                                UnifiedOptionCard(
                                    title = strings.cornerStyleLabel(style),
                                    selected = uiState.widgetCornerStyle == style,
                                    onClick = { onSelectCornerStyle(style) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text(
                            text = strings.cornerStyleDesc(uiState.widgetCornerStyle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = strings.widgetTextWeightHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AqiTextWeight.entries.forEach { weight ->
                                UnifiedOptionCard(
                                    title = strings.textWeightLabel(weight),
                                    selected = uiState.aqiTextWeight == weight,
                                    onClick = { onSelectTextWeight(weight) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (uiState.widgetVisualStyle == WidgetVisualStyle.CLASSIC_SOLID) {
                            Text(
                                text = strings.widgetPaletteHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AqiColorPalette.entries.forEach { palette ->
                                    val sampleColors = AqiColorResolver.resolve(
                                        AqiLevel.UNHEALTHY_SENSITIVE,
                                        palette
                                    )
                                    UnifiedOptionCard(
                                        title = strings.paletteLabel(palette),
                                        subtitle = strings.paletteDesc(palette),
                                        selected = uiState.aqiColorPalette == palette,
                                        onClick = { onSelectColorPalette(palette) },
                                        trailing = {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(sampleColors.bgArgb))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "112",
                                                    color = Color(sampleColors.fgArgb),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = if (uiState.aqiTextWeight == AqiTextWeight.BOLD) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Normal
                                                    }
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "unit_card") {
                    ExpandableSettingsCard(
                        title = strings.secUnitTitle,
                        summary = "${strings.unitLabel(uiState.measurementUnit)} (${strings.unitSummary(uiState.measurementUnit)})",
                        expanded = expandedSection == SettingsSection.UNIT,
                        onToggle = { toggleSection(SettingsSection.UNIT) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MeasurementUnit.entries.forEach { unit ->
                                UnifiedOptionCard(
                                    title = strings.unitLabel(unit),
                                    subtitle = strings.unitSummary(unit),
                                    selected = uiState.measurementUnit == unit,
                                    onClick = { onSelectMeasurementUnit(unit) }
                                )
                            }
                        }
                    }
                }

                item(key = "standard_card") {
                    ExpandableSettingsCard(
                        title = strings.secStandardTitle,
                        summary = strings.standardFull(uiState.aqiStandard),
                        expanded = expandedSection == SettingsSection.STANDARD,
                        onToggle = { toggleSection(SettingsSection.STANDARD) }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AqiStandard.entries.forEach { standard ->
                                UnifiedOptionCard(
                                    title = strings.standardFull(standard),
                                    subtitle = if (standard == AqiStandard.US_EPA) {
                                        strings.standardUsDesc
                                    } else {
                                        strings.standardCnDesc
                                    },
                                    selected = uiState.aqiStandard == standard,
                                    onClick = { onSelectStandard(standard) }
                                )
                            }
                        }
                    }
                }

                item(key = "token_card") {
                    ExpandableSettingsCard(
                        title = strings.secTokenTitle,
                        summary = tokenSummary,
                        expanded = expandedSection == SettingsSection.TOKEN,
                        onToggle = { toggleSection(SettingsSection.TOKEN) }
                    ) {
                        val tokenStatusText = when {
                            uiState.hasCustomToken -> strings.tokenStatusCustom
                            uiState.hasBuiltInToken -> strings.tokenStatusBuiltIn
                            else -> strings.tokenStatusUnset
                        }
                        Text(
                            text = tokenStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            visualTransformation = PasswordVisualTransformation(),
                            label = { Text(strings.tokenInputLabel) },
                            placeholder = { Text(strings.tokenInputPlaceholder) }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onSaveCustomToken(tokenInput)
                                    tokenInput = ""
                                },
                                enabled = tokenInput.isNotBlank()
                            ) {
                                Text(strings.tokenSaveButton)
                            }
                            if (uiState.hasCustomToken) {
                                OutlinedButton(onClick = onClearCustomToken) {
                                    Text(strings.tokenClearButton)
                                }
                            }
                        }
                        if (uiState.tokenStatusNotice != null) {
                            Text(
                                text = uiState.tokenStatusNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = strings.tokenApplyLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                runCatching { uriHandler.openUri("https://aqicn.org/data-platform/token/") }
                            }
                        )
                    }
                }

                item(key = "attributions_card") {
                    val stationAttributions = uiState.feed?.attributions.orEmpty()
                    val displayList = stationAttributions.ifEmpty {
                        listOf(
                            Attribution(
                                name = "World Air Quality Index Project (waqi.info)",
                                url = "https://waqi.info/"
                            )
                        )
                    }

                    ExpandableSettingsCard(
                        title = strings.secAboutTitle,
                        summary = strings.secAboutSummary(BuildConfig.VERSION_NAME),
                        expanded = expandedSection == SettingsSection.ABOUT,
                        onToggle = { toggleSection(SettingsSection.ABOUT) }
                    ) {
                        Text(
                            text = strings.secAboutBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• Open-Meteo Weather API (open-meteo.com · CC BY 4.0)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                runCatching { uriHandler.openUri("https://open-meteo.com/") }
                            }
                        )
                        Text(
                            text = "• Natural Earth 1:10m Vector Geography (naturalearthdata.com · Public Domain)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                runCatching { uriHandler.openUri("https://www.naturalearthdata.com/") }
                            }
                        )
                        if (uiState.feed != null) {
                            val stName = StationNameFormatter.formatStationName(
                                uiState.feed.stationName,
                                strings.isEnglish
                            )
                            Text(
                                text = strings.currentStationInstitutions(stName),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        displayList.forEach { attr ->
                            val url = attr.url
                            Text(
                                text = "• ${attr.name}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (url != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textDecoration = if (url != null) TextDecoration.Underline else TextDecoration.None,
                                modifier = if (url != null) {
                                    Modifier.clickable { runCatching { uriHandler.openUri(url) } }
                                } else {
                                    Modifier
                                }
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "WeatherAQI v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
}

@Composable
private fun UnifiedOptionCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    val ext = LocalWeatherAqiColors.current
    val containerColor = if (selected) ext.navActiveBg else ext.innerSurface
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        ext.cardBorder
    }
    val borderWidth = if (selected) 1.5.dp else 1.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (compact) 8.dp else 12.dp,
                    vertical = 10.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(12.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = if (compact) {
                        MaterialTheme.typography.labelLarge
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
private fun ExpandableSettingsCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val ext = LocalWeatherAqiColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ext.cardBg,
        border = BorderStroke(
            if (expanded) 1.2.dp else 1.dp,
            if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else ext.cardBorder
        ),
        shadowElevation = if (ext.isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!expanded) {
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.KeyboardArrowUp
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = ext.divider)
                    content()
                }
            }
        }
    }
}
