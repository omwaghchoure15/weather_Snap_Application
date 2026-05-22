package com.android.weathersnap.domain.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class WeatherData(
    val cityName: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val temperature: Double,
    val condition: String,
    val humidity: Int,
    val windSpeed: Double,
    val pressure: Double,
) : Parcelable

data class WeatherReport(
    val id: Long = 0,
    val weather: WeatherData,
    val imagePath: String,
    val originalSizeBytes: Long,
    val compressedSizeBytes: Long,
    val notes: String,
    val timestamp: Long,
)

data class CityResult(
    val id: Int?,
    val name: String?,
    val country: String?,
    val countryCode: String?,
    val latitude: Double,
    val longitude: Double,
)
