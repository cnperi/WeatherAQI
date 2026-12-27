package com.weatheraqi.app.work

import com.weatheraqi.app.data.local.PreferencesStorage
import com.weatheraqi.app.data.model.WaqiError
import com.weatheraqi.app.data.model.WaqiResult
import com.weatheraqi.app.data.repository.WaqiRepository
import kotlinx.coroutines.flow.first

enum class RefreshOutcome {
    SUCCESS,
    RETRY,
    FAILURE
}

object AqiRefreshCoordinator {
    suspend fun refreshSelectedStation(
        repository: WaqiRepository,
        store: PreferencesStorage
    ): RefreshOutcome {
        val stored = store.state.first()
        val selectedStationId = stored.selectedStationId
        val result = when {
            selectedStationId != null -> repository.fetchStationFeed(selectedStationId)
            stored.lastLocation != null -> repository.fetchGeoFeed(
                lat = stored.lastLocation.latitude,
                lng = stored.lastLocation.longitude
            )
            else -> repository.fetchCurrentLocationFeed()
        }

        return when (result) {
            is WaqiResult.Success -> {
                store.saveCachedFeed(result.data)
                RefreshOutcome.SUCCESS
            }

            is WaqiResult.Failure -> when (result.error) {
                is WaqiError.NetworkError,
                WaqiError.OverQuota -> RefreshOutcome.RETRY

                WaqiError.MissingToken,
                WaqiError.InvalidToken,
                WaqiError.UnknownStation,
                is WaqiError.ApiError,
                is WaqiError.ParseError -> RefreshOutcome.FAILURE
            }
        }
    }
}
