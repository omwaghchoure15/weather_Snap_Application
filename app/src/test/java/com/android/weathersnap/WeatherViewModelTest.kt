package com.android.weathersnap.presentation.screen.weather

import com.android.weathersnap.data.repository.WeatherRepository
import com.android.weathersnap.data.repository.WeatherResult
import com.android.weathersnap.domain.model.WeatherData
import com.google.gson.Gson
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel

    private val fakeWeather = WeatherData(
        cityName    = "Mumbai",
        country     = "India",
        latitude    = 19.07,
        longitude   = 72.87,
        temperature = 33.0,
        condition   = "Clear sky",
        humidity    = 70,
        windSpeed   = 5.2,
        pressure    = 1008.0,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel  = WeatherViewModel(repository, Gson())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `query shorter than 3 chars clears cities`() = runTest {
        viewModel.onQueryChange("Mu")
        assertEquals(emptyList<Any>(), viewModel.cities.value)
    }

    @Test
    fun `successful city selection transitions state to Success`() = runTest {
        coEvery { repository.getWeather(any(), any(), any(), any()) } returns WeatherResult.Success(fakeWeather)
        val city = com.android.weathersnap.domain.model.CityResult(
            id = 1, name = "Mumbai", country = "India", countryCode = "IN",
            latitude = 19.07, longitude = 72.87,
        )
        viewModel.onCitySelected(city)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is WeatherUiState.Success)
    }

    @Test
    fun `API error transitions state to Error`() = runTest {
        coEvery { repository.getWeather(any(), any(), any(), any()) } returns WeatherResult.Error("Network error")
        val city = com.android.weathersnap.domain.model.CityResult(
            id = 1, name = "Mumbai", country = "India", countryCode = "IN",
            latitude = 19.07, longitude = 72.87,
        )
        viewModel.onCitySelected(city)
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value is WeatherUiState.Error)
        assertEquals("Network error", (viewModel.uiState.value as WeatherUiState.Error).message)
    }

    @Test
    fun `currentWeatherAsJson returns null when state is not Success`() {
        assertNull(viewModel.currentWeatherAsJson())
    }
}
