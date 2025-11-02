package org.example.weatherapp.data

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.example.weatherapp.presentation.WeatherViewModel
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherMapperTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel = WeatherViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `mapToWeatherData should convert temperature correctly`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(temp = 25.7)
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("25°C", state.weatherData.temperature)
    }

    @Test
    fun `mapToWeatherData should convert negative temperature correctly`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(temp = -5.3)
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("-5°C", state.weatherData.temperature)
    }

    @Test
    fun `mapToWeatherData should format humidity correctly`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(humidity = 75)
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("75%", state.weatherData.humidity)
    }

    @Test
    fun `mapToWeatherData should format wind speed correctly`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(windSpeed = 3.5)
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("3.5 м/с", state.weatherData.windSpeed)
    }

    @Test
    fun `mapToWeatherData should format wind speed with one decimal place`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(windSpeed = 10.123)
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("10.1 м/с", state.weatherData.windSpeed)
    }

    @Test
    fun `mapToWeatherData should capitalize first letter of description`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(description = "облачно с прояснениями")
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("Облачно с прояснениями", state.weatherData.description)
    }

    @Test
    fun `mapToWeatherData should handle empty weather list`() = runTest {
        // Given
        val weatherResponse = WeatherResponse(
            main = Main(temp = 20.0, humidity = 50),
            weather = emptyList(),
            wind = Wind(speed = 5.0),
            name = "Moscow"
        )
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("", state.weatherData.description)
        assertNull(state.weatherData.iconUrl)
    }

    @Test
    fun `mapToWeatherData should create correct icon URL`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(icon = "10d")
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("https://openweathermap.org/img/wn/10d@2x.png", state.weatherData.iconUrl)
    }

    @Test
    fun `mapToWeatherData should preserve city name`() = runTest {
        // Given
        val weatherResponse = createWeatherResponse(cityName = "Санкт-Петербург")
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Saint Petersburg")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        assertEquals("Санкт-Петербург", state.weatherData.cityName)
    }

    @Test
    fun `mapToWeatherData should handle all fields together`() = runTest {
        // Given
        val weatherResponse = WeatherResponse(
            main = Main(temp = 18.6, humidity = 82),
            weather = listOf(
                Weather(
                    id = 500,
                    main = "Rain",
                    description = "небольшой дождь",
                    icon = "10d"
                )
            ),
            wind = Wind(speed = 7.2),
            name = "Москва"
        )
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value as WeatherUiState.Success
        with(state.weatherData) {
            assertEquals("Москва", cityName)
            assertEquals("18°C", temperature)
            assertEquals("82%", humidity)
            assertEquals("7.2 м/с", windSpeed)
            assertEquals("Небольшой дождь", description)
            assertEquals("https://openweathermap.org/img/wn/10d@2x.png", iconUrl)
        }
    }

    private fun createWeatherResponse(
        temp: Double = 20.0,
        humidity: Int = 50,
        windSpeed: Double = 5.0,
        description: String = "ясно",
        cityName: String = "Moscow",
        icon: String = "01d"
    ): WeatherResponse {
        return WeatherResponse(
            main = Main(temp = temp, humidity = humidity),
            weather = listOf(
                Weather(
                    id = 800,
                    main = "Clear",
                    description = description,
                    icon = icon
                )
            ),
            wind = Wind(speed = windSpeed),
            name = cityName
        )
    }
}
