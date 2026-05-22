package com.android.weathersnap.data.repository

import com.android.weathersnap.data.local.ReportDao
import com.android.weathersnap.data.local.ReportEntity
import com.android.weathersnap.domain.model.WeatherData
import com.android.weathersnap.domain.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReportRepository @Inject constructor(
    private val dao: ReportDao,
) {
    fun getAllReports(): Flow<List<WeatherReport>> =
        dao.getAllReports().map { list -> list.map { it.toDomain() } }

    suspend fun saveReport(
        weather: WeatherData,
        imagePath: String,
        originalSizeBytes: Long,
        compressedSizeBytes: Long,
        notes: String,
    ): Long = withContext(Dispatchers.IO) {
        dao.insertReport(
            ReportEntity(
                cityName            = weather.cityName,
                country             = weather.country,
                latitude            = weather.latitude,
                longitude           = weather.longitude,
                temperature         = weather.temperature,
                condition           = weather.condition,
                humidity            = weather.humidity,
                windSpeed           = weather.windSpeed,
                pressure            = weather.pressure,
                imagePath           = imagePath,
                originalSizeBytes   = originalSizeBytes,
                compressedSizeBytes = compressedSizeBytes,
                notes               = notes,
                timestamp           = System.currentTimeMillis(),
            )
        )
    }

    private fun ReportEntity.toDomain() = WeatherReport(
        id                  = id,
        weather             = WeatherData(
            cityName    = cityName,
            country     = country,
            latitude    = latitude,
            longitude   = longitude,
            temperature = temperature,
            condition   = condition,
            humidity    = humidity,
            windSpeed   = windSpeed,
            pressure    = pressure,
        ),
        imagePath           = imagePath,
        originalSizeBytes   = originalSizeBytes,
        compressedSizeBytes = compressedSizeBytes,
        notes               = notes,
        timestamp           = timestamp,
    )
}
