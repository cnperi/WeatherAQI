package com.weatheraqi.app.work

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.weatheraqi.app.WeatherAqiApplication
import com.weatheraqi.app.data.model.RefreshInterval
import com.weatheraqi.app.widget.WeatherAqiMiniWidgetReceiver
import com.weatheraqi.app.widget.WeatherAqiWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

object WidgetRefreshScheduler {
    const val PERIODIC_WORK_NAME = "weather_aqi_periodic_refresh"
    const val IMMEDIATE_WORK_NAME = "weather_aqi_immediate_refresh"
    const val DEFAULT_REFRESH_INTERVAL_MINUTES = 60L

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    fun hasActiveWidgets(context: Context): Boolean {
        val appContext = context.applicationContext
        val mgr = AppWidgetManager.getInstance(appContext)
        val detailCount = mgr.getAppWidgetIds(
            ComponentName(appContext, WeatherAqiWidgetReceiver::class.java)
        ).size
        val miniCount = mgr.getAppWidgetIds(
            ComponentName(appContext, WeatherAqiMiniWidgetReceiver::class.java)
        ).size
        return detailCount + miniCount > 0
    }

    fun schedulePeriodic(
        context: Context,
        intervalMinutes: Long = DEFAULT_REFRESH_INTERVAL_MINUTES,
        updateExisting: Boolean = false
    ) {
        val safeMinutes = intervalMinutes.coerceAtLeast(RefreshInterval.MIN_15.minutes)
        val request = PeriodicWorkRequestBuilder<AqiRefreshWorker>(
            safeMinutes,
            TimeUnit.MINUTES
        )
            .setConstraints(networkConstraints())
            .build()

        val policy = if (updateExisting) {
            ExistingPeriodicWorkPolicy.UPDATE
        } else {
            ExistingPeriodicWorkPolicy.KEEP
        }

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            policy,
            request
        )
    }

    fun schedulePeriodicFromPreferences(context: Context) {
        val appContext = context.applicationContext
        val app = appContext as? WeatherAqiApplication
        if (app == null) {
            schedulePeriodic(appContext)
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            val minutes = runCatching {
                app.container.preferencesStore.state.first().refreshInterval.minutes
            }.getOrDefault(DEFAULT_REFRESH_INTERVAL_MINUTES)
            schedulePeriodic(appContext, intervalMinutes = minutes, updateExisting = false)
        }
    }

    fun triggerImmediate(context: Context) {
        val request = OneTimeWorkRequestBuilder<AqiRefreshWorker>()
            .setConstraints(networkConstraints())
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelPeriodicIfNoWidgets(context: Context) {
        if (!hasActiveWidgets(context)) {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(PERIODIC_WORK_NAME)
        }
    }
}
