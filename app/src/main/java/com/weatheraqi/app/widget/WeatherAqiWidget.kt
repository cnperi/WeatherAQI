package com.weatheraqi.app.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.weatheraqi.app.MainActivity
import com.weatheraqi.app.WeatherAqiApplication
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetVisualStyle
import com.weatheraqi.app.work.AqiRefreshCoordinator
import com.weatheraqi.app.work.RefreshOutcome
import com.weatheraqi.app.work.WidgetRefreshScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class WeatherAqiWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as WeatherAqiApplication
        val stored = app.container.preferencesStore.state.first()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val snapshot = WidgetSnapshot.fromStoredState(stored, systemDark = systemDark)
        val wallpaperTint = WidgetGraphics.extractWallpaperThemeColor(context)

        provideContent {
            when (snapshot.visualStyle) {
                WidgetVisualStyle.WEATHER_SCENIC -> WeatherScenicWidgetContent(
                    snapshot = snapshot,
                    wallpaperTintArgb = wallpaperTint
                )
                WidgetVisualStyle.THEMED -> ThemedWeatherAqiWidgetContent(snapshot = snapshot)
                WidgetVisualStyle.CLASSIC_SOLID -> ClassicWeatherAqiWidgetContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun WeatherScenicWidgetContent(
    snapshot: WidgetSnapshot,
    wallpaperTintArgb: Int
) {
    val mainTextColor = Color(0xFFFAFCFF)
    val subTextColor = Color(0xFFE0E6F0)
    val aqiColor = Color(snapshot.scenicAqiTextArgb)
    val chipBgColor = Color(0x2EFFFFFF)
    val chipFgColor = mainTextColor
    val badgeBgColor = Color(snapshot.levelAccentArgb)
    val badgeFgColor = Color(snapshot.levelBadgeFgArgb)

    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 20.dp
    val hPad = if (isSmallCorner) 12.dp else 16.dp
    val vPad = if (isSmallCorner) 10.dp else 13.dp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) FontWeight.Bold else FontWeight.Normal

    val scenicBitmap = WidgetGraphics.createWeatherScenicBitmap(
        kind = snapshot.weatherKind,
        isNight = snapshot.isNightScene,
        wallpaperTintArgb = wallpaperTintArgb,
        scrimDensity = snapshot.scrimDensity,
        widthPx = 360,
        heightPx = 270
    )
    val spectrumBitmap = WidgetGraphics.createSpectrumBarBitmap(
        aqi = snapshot.aqiValue,
        knobColorArgb = snapshot.levelAccentArgb
    )
    val stdTime = if (snapshot.shortTimeText.isNotEmpty()) {
        "${snapshot.standardShortLabel} · ${snapshot.shortTimeText}"
    } else {
        snapshot.standardShortLabel
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadius)
            .clickable(actionStartActivity<MainActivity>())
    ) {
        Image(
            provider = ImageProvider(scenicBitmap),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.fillMaxSize()
        )

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.stationName,
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(mainTextColor),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Text(
                    text = stdTime,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(subTextColor),
                        fontSize = 10.sp
                    )
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(8.dp)
                        .background(chipBgColor)
                        .clickable(actionRunCallback<RefreshWidgetAction>())
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = snapshot.refreshLabel,
                        style = TextStyle(
                            color = ColorProvider(chipFgColor),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.defaultWeight())

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snapshot.aqiText,
                    style = TextStyle(
                        color = ColorProvider(aqiColor),
                        fontSize = 40.sp,
                        fontWeight = aqiWeight
                    )
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(12.dp)
                        .background(badgeBgColor)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = snapshot.levelLabel,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(badgeFgColor),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (snapshot.weatherTempText != null) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = snapshot.weatherTempText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(mainTextColor),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (!snapshot.weatherDescText.isNullOrBlank()) {
                            Text(
                                text = snapshot.weatherDescText,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(subTextColor),
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Image(
                provider = ImageProvider(spectrumBitmap),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(14.dp)
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = snapshot.bottomMetaLine ?: snapshot.updatedAtText,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 10.5.sp
                )
            )
        }
    }
}

@Composable
private fun ThemedWeatherAqiWidgetContent(snapshot: WidgetSnapshot) {
    val isDark = snapshot.isDarkTheme
    val bgColor = if (isDark) Color(0xFF1B2136) else Color(0xFFFFFFFF)
    val mainTextColor = if (isDark) Color(0xFFF4F7FF) else Color(0xFF161C2A)
    val subTextColor = if (isDark) Color(0xFF9CA8C6) else Color(0xFF5C6A82)
    val chipBgColor = if (isDark) Color(0xFF2B3554) else Color(0xFFEBF2FF)
    val chipFgColor = if (isDark) Color(0xFFD6E2FF) else Color(0xFF2563EB)
    val badgeBgColor = Color(snapshot.levelAccentArgb)
    val badgeFgColor = Color(snapshot.levelBadgeFgArgb)

    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 20.dp
    val hPad = if (isSmallCorner) 12.dp else 16.dp
    val vPad = if (isSmallCorner) 10.dp else 13.dp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) FontWeight.Bold else FontWeight.Normal

    val spectrumBitmap = WidgetGraphics.createSpectrumBarBitmap(
        aqi = snapshot.aqiValue,
        knobColorArgb = snapshot.levelAccentArgb
    )
    val stdTime = if (snapshot.shortTimeText.isNotEmpty()) {
        "${snapshot.standardShortLabel} · ${snapshot.shortTimeText}"
    } else {
        snapshot.standardShortLabel
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadius)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = hPad, vertical = vPad)
    ) {
        // Row 1: City name + Standard/Time + Refresh button
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.stationName,
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(mainTextColor),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = stdTime,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 10.sp
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(8.dp)
                    .background(chipBgColor)
                    .clickable(actionRunCallback<RefreshWidgetAction>())
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = snapshot.refreshLabel,
                    style = TextStyle(
                        color = ColorProvider(chipFgColor),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Row 2: Big AQI + Colored level pill on left; Open-Meteo temp & condition on right
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.aqiText,
                style = TextStyle(
                    color = ColorProvider(mainTextColor),
                    fontSize = 40.sp,
                    fontWeight = aqiWeight
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(12.dp)
                    .background(badgeBgColor)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = snapshot.levelLabel,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(badgeFgColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.defaultWeight())
            if (snapshot.weatherTempText != null) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = snapshot.weatherTempText,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(mainTextColor),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (!snapshot.weatherDescText.isNullOrBlank()) {
                        Text(
                            text = snapshot.weatherDescText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(subTextColor),
                                fontSize = 10.sp
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = GlanceModifier.height(4.dp))

        // Row 3: 6-color AQI spectrum bar
        Image(
            provider = ImageProvider(spectrumBitmap),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(14.dp)
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        // Row 4: Bottom summary line
        Text(
            text = snapshot.bottomMetaLine ?: snapshot.updatedAtText,
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(subTextColor),
                fontSize = 10.5.sp
            )
        )
    }
}

@Composable
private fun ClassicWeatherAqiWidgetContent(snapshot: WidgetSnapshot) {
    val bgColor = Color(snapshot.bgColorArgb)
    val fgColor = Color(snapshot.fgColorArgb)
    val mutedFgColor = fgColor.copy(alpha = 0.85f)
    val chipBgColor = fgColor.copy(alpha = 0.16f)
    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 16.dp
    val hPad = if (isSmallCorner) 10.dp else 14.dp
    val vPad = if (isSmallCorner) 10.dp else 12.dp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) {
        FontWeight.Bold
    } else {
        FontWeight.Normal
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadius)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = hPad, vertical = vPad)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.stationName,
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(fgColor.copy(alpha = 0.92f)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .cornerRadius(8.dp)
                    .background(chipBgColor)
                    .clickable(actionRunCallback<RefreshWidgetAction>())
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = snapshot.refreshLabel,
                    style = TextStyle(
                        color = ColorProvider(fgColor),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal
                    )
                )
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom
        ) {
            Text(
                text = snapshot.aqiText,
                style = TextStyle(
                    color = ColorProvider(fgColor),
                    fontSize = 46.sp,
                    fontWeight = aqiWeight
                )
            )
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.padding(bottom = 5.dp)) {
                Text(
                    text = snapshot.levelLabel,
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(fgColor),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                if (snapshot.dominantPollutant != null) {
                    Text(
                        text = "${snapshot.dominantPrefix}${snapshot.dominantPollutant}",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(mutedFgColor),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                    )
                }
            }
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.standardShortLabel,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(mutedFgColor),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = snapshot.updatedAtText,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(mutedFgColor),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? WeatherAqiApplication ?: return
        val outcome = withTimeoutOrNull(12_000L) {
            AqiRefreshCoordinator.refreshSelectedStation(
                repository = app.container.waqiRepository,
                store = app.container.preferencesStore
            )
        }
        if (outcome == RefreshOutcome.SUCCESS) {
            app.container.updateWidgets()
        } else {
            WidgetRefreshScheduler.triggerImmediate(context)
        }
    }
}
