package com.weatheraqi.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.weatheraqi.app.WeatherAqiApplication

class AqiRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? WeatherAqiApplication ?: return Result.failure()
        val container = app.container
        val outcome = AqiRefreshCoordinator.refreshSelectedStation(
            repository = container.waqiRepository,
            store = container.preferencesStore
        )

        return when (outcome) {
            RefreshOutcome.SUCCESS -> {
                container.updateWidgets()
                Result.success()
            }

            RefreshOutcome.RETRY -> {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) Result.retry() else Result.failure()
            }

            RefreshOutcome.FAILURE -> Result.failure()
        }
    }

    companion object {
        private const val MAX_RETRY_ATTEMPTS = 3
    }
}
