package com.android.weathersnap.presentation.screen.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.weathersnap.data.repository.WeatherRepository
import com.android.weathersnap.data.repository.WeatherResult
import com.android.weathersnap.domain.model.CityResult
import com.android.weathersnap.domain.model.WeatherData
import com.google.gson.Gson
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class WeatherUiState {
    object Idle: WeatherUiState()
    object Loading: WeatherUiState()
    data class Success(val data: WeatherData): WeatherUiState()
    data class Error(val message: String): WeatherUiState()
}

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val repository: WeatherRepository,
    private val gson: Gson,
) : ViewModel() {

    private val _uiState = MutableStateFlow<WeatherUiState>(WeatherUiState.Idle)
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val _cities = MutableStateFlow<List<CityResult>>(emptyList())
    val cities: StateFlow<List<CityResult>> = _cities.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
        if (newQuery.length <= 2) {
            _cities.value = emptyList()
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300L)
            when (val result = repository.searchCities(newQuery)) {
                is WeatherResult.Success -> _cities.value = result.data
                is WeatherResult.Error -> _cities.value = emptyList()
            }
        }
    }

    fun onCitySelected(city: CityResult) {
        _cities.value = emptyList()
        _query.value  = buildString {
            append(city.name ?: "")
            city.country?.let { append(", $it") }
        }
        _uiState.value = WeatherUiState.Loading
        viewModelScope.launch {
            val result = repository.getWeather(
                cityName  = city.name ?: "",
                country   = city.country ?: "",
                latitude  = city.latitude,
                longitude = city.longitude,
            )
            _uiState.value = when (result) {
                is WeatherResult.Success -> WeatherUiState.Success(result.data)
                is WeatherResult.Error   -> WeatherUiState.Error(result.message)
            }
        }
    }

    /** Serialize the current weather snapshot to JSON for safe nav argument passing. */
    fun currentWeatherAsJson(): String? =
        (_uiState.value as? WeatherUiState.Success)?.data ?.
        let { gson.toJson(it) } ?.
        let { java.net.URLEncoder.encode(it, "UTF-8") }
}
