package com.android.weathersnap.data.repository

import com.android.weathersnap.data.remote.GeocodingApi
import com.android.weathersnap.data.remote.WeatherApi
import com.android.weathersnap.data.remote.response.toWeatherCondition
import com.android.weathersnap.domain.model.CityResult
import com.android.weathersnap.domain.model.WeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

sealed class WeatherResult<out T> {
    data class Success<T>(val data: T) : WeatherResult<T>()
    data class Error(val message: String) : WeatherResult<Nothing>()
}

@Singleton
class WeatherRepository @Inject constructor(
    private val geocodingApi: GeocodingApi,
    private val weatherApi: WeatherApi,
) {
    // LRU-style cache: evicts oldest entries when size exceeds 50
    private val suggestionCache = object : LinkedHashMap<String, List<CityResult>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: Map.Entry<String, List<CityResult>>) = size > 50
    }

    suspend fun searchCities(query: String): WeatherResult<List<CityResult>> {
        val key = query.trim().lowercase()
        suggestionCache[key]?.let { return WeatherResult.Success(it) }

        return withContext(Dispatchers.IO) {
            try {
                val response = geocodingApi.searchCities(query)
                val cities = (response.results ?: emptyList())
                    .filter { it.name != null }
                    .map {
                        CityResult(
                            id          = it.id,
                            name        = it.name,
                            country     = it.country,
                            countryCode = it.countryCode,
                            latitude    = it.latitude,
                            longitude   = it.longitude,
                        )
                    }
                suggestionCache[key] = cities
                WeatherResult.Success(cities)
            } catch (e: Exception) {
                WeatherResult.Error(e.message ?: "Failed to search cities")
            }
        }
    }

    suspend fun getWeather(
        cityName: String,
        country: String,
        latitude: Double,
        longitude: Double,
    ): WeatherResult<WeatherData> = withContext(Dispatchers.IO) {
        try {
            val response = weatherApi.getWeather(latitude, longitude)
            val weather = WeatherData(
                cityName    = cityName,
                country     = country,
                latitude    = latitude,
                longitude   = longitude,
                temperature = response.current.temperature,
                condition   = response.current.weatherCode.toWeatherCondition(),
                humidity    = response.current.humidity,
                windSpeed   = response.current.windSpeed,
                pressure    = response.current.pressure,
            )
            WeatherResult.Success(weather)
        } catch (e: Exception) {
            WeatherResult.Error(e.message ?: "Failed to fetch weather")
        }
    }
}
