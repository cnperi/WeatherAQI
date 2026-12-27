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
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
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
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.weatheraqi.app.MainActivity
import com.weatheraqi.app.WeatherAqiApplication
import com.weatheraqi.app.data.model.AqiTextWeight
import com.weatheraqi.app.data.model.WidgetCornerStyle
import com.weatheraqi.app.data.model.WidgetVisualStyle
import kotlinx.coroutines.flow.first

class WeatherAqiMiniWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as WeatherAqiApplication
        val stored = app.container.preferencesStore.state.first()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val snapshot = WidgetSnapshot.fromStoredState(stored, systemDark = systemDark)
        val wallpaperTint = WidgetGraphics.extractWallpaperThemeColor(context)

        provideContent {
            when (snapshot.visualStyle) {
                WidgetVisualStyle.WEATHER_SCENIC -> WeatherScenicMiniWidgetContent(
                    snapshot = snapshot,
                    wallpaperTintArgb = wallpaperTint
                )
                WidgetVisualStyle.THEMED -> ThemedMiniWidgetContent(snapshot = snapshot)
                WidgetVisualStyle.CLASSIC_SOLID -> ClassicMiniWidgetContent(snapshot = snapshot)
            }
        }
    }
}

@Composable
private fun WeatherScenicMiniWidgetContent(
    snapshot: WidgetSnapshot,
    wallpaperTintArgb: Int
) {
    val subTextColor = Color(0xFFEAEEF5)
    val aqiColor = Color(snapshot.scenicAqiTextArgb)

    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 18.dp
    val topPad = if (isSmallCorner) 4.dp else 6.dp
    val bottomPad = if (isSmallCorner) 4.dp else 8.dp
    val edgeHorizontalPad = if (isSmallCorner) 4.dp else 8.dp
    val aqiFontSize = if (snapshot.aqiText.length >= 3) 32.sp else 40.sp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) FontWeight.Bold else FontWeight.Normal

    val rightTimeText = snapshot.shortTimeText.ifEmpty {
        if (snapshot.hasData) {
            if (snapshot.isEnglish) "OK" else "已更新"
        } else {
            snapshot.levelLabel
        }
    }
    val footerLine = "${snapshot.standardShortLabel}·$rightTimeText"
    val scenicBitmap = WidgetGraphics.createWeatherScenicBitmap(
        kind = snapshot.weatherKind,
        isNight = snapshot.isNightScene,
        wallpaperTintArgb = wallpaperTintArgb,
        scrimDensity = snapshot.scrimDensity,
        widthPx = 240,
        heightPx = 240
    )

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
                .padding(top = topPad, bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = snapshot.shortStationName,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = edgeHorizontalPad),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = snapshot.aqiText,
                modifier = GlanceModifier.padding(horizontal = 2.dp),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(aqiColor),
                    fontSize = aqiFontSize,
                    fontWeight = aqiWeight
                )
            )

            Spacer(modifier = GlanceModifier.defaultWeight())

            Text(
                text = footerLine,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = edgeHorizontalPad),
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal,
                    textAlign = TextAlign.Center
                )
            )
        }
    }
}

@Composable
private fun ThemedMiniWidgetContent(snapshot: WidgetSnapshot) {
    val isDark = snapshot.isDarkTheme
    val bgColor = if (isDark) Color(0xFF1B2136) else Color(0xFFFFFFFF)
    val mainTextColor = if (isDark) Color(0xFFF4F7FF) else Color(0xFF161C2A)
    val subTextColor = if (isDark) Color(0xFF9CA8C6) else Color(0xFF5C6A82)

    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 18.dp
    val verticalPad = if (isSmallCorner) 3.dp else 6.dp
    val edgeHorizontalPad = if (isSmallCorner) 5.dp else 12.dp
    val aqiFontSize = if (snapshot.aqiText.length >= 3) 32.sp else 38.sp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) FontWeight.Bold else FontWeight.Normal

    val rightTimeText = snapshot.shortTimeText.ifEmpty {
        if (snapshot.hasData) {
            if (snapshot.isEnglish) "OK" else "已更新"
        } else {
            snapshot.levelLabel
        }
    }
    val accentBitmap = if (isDark) {
        WidgetGraphics.createWaveAccentBitmap(snapshot.levelAccentArgb)
    } else {
        WidgetGraphics.createPillBarBitmap(snapshot.levelAccentArgb)
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadius)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = verticalPad),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = snapshot.shortStationName,
            modifier = GlanceModifier.padding(horizontal = edgeHorizontalPad),
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(subTextColor),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Normal
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = snapshot.aqiText,
            modifier = GlanceModifier.padding(horizontal = 2.dp),
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(mainTextColor),
                fontSize = aqiFontSize,
                fontWeight = aqiWeight
            )
        )

        Image(
            provider = ImageProvider(accentBitmap),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = if (isDark) {
                GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = edgeHorizontalPad)
                    .height(8.dp)
            } else {
                GlanceModifier
                    .width(38.dp)
                    .height(4.dp)
            }
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = edgeHorizontalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.standardShortLabel,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = rightTimeText,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(subTextColor),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}

@Composable
private fun ClassicMiniWidgetContent(snapshot: WidgetSnapshot) {
    val bgColor = Color(snapshot.bgColorArgb)
    val fgColor = Color(snapshot.fgColorArgb)
    val isSmallCorner = snapshot.cornerStyle == WidgetCornerStyle.SMALL
    val cornerRadius = if (isSmallCorner) 10.dp else 16.dp
    val verticalPad = if (isSmallCorner) 3.dp else 6.dp
    val edgeHorizontalPad = if (isSmallCorner) 5.dp else 12.dp
    val aqiFontSize = if (snapshot.aqiText.length >= 3) 34.sp else 42.sp
    val aqiWeight = if (snapshot.aqiTextWeight == AqiTextWeight.BOLD) {
        FontWeight.Bold
    } else {
        FontWeight.Normal
    }
    val rightTimeText = snapshot.shortTimeText.ifEmpty {
        if (snapshot.hasData) {
            if (snapshot.isEnglish) "OK" else "已更新"
        } else {
            snapshot.levelLabel
        }
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(cornerRadius)
            .background(bgColor)
            .clickable(actionStartActivity<MainActivity>())
            .padding(vertical = verticalPad),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = snapshot.shortStationName,
            modifier = GlanceModifier.padding(horizontal = edgeHorizontalPad),
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(fgColor.copy(alpha = 0.90f)),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Normal
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Text(
            text = snapshot.aqiText,
            modifier = GlanceModifier.padding(horizontal = 2.dp),
            maxLines = 1,
            style = TextStyle(
                color = ColorProvider(fgColor),
                fontSize = aqiFontSize,
                fontWeight = aqiWeight
            )
        )

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = edgeHorizontalPad),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = snapshot.standardShortLabel,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(fgColor.copy(alpha = 0.86f)),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal
                )
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = rightTimeText,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(fgColor.copy(alpha = 0.86f)),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Normal
                )
            )
        }
    }
}
