package org.example.weatherapp.presentation

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.lifecycle.Observer
import io.mockk.coEvery
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.example.weatherapp.data.*
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: WeatherRepository
    private lateinit var viewModel: WeatherViewModel
    private lateinit var observer: Observer<WeatherUiState>

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = mockk()
        viewModel = WeatherViewModel(repository)
        observer = mockk(relaxed = true)
        viewModel.uiState.observeForever(observer)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        viewModel.uiState.removeObserver(observer)
    }

    @Test
    fun `searchWeather with blank city name should show error`() {
        // When
        viewModel.searchWeather("")

        // Then
        verify { observer.onChanged(WeatherUiState.Error("Введите название города")) }
    }

    @Test
    fun `searchWeather with whitespace city name should show error`() {
        // When
        viewModel.searchWeather("   ")

        // Then
        verify { observer.onChanged(WeatherUiState.Error("Введите название города")) }
    }

    @Test
    fun `searchWeather with valid city should show loading then success`() = runTest {
        // Given
        val cityName = "Moscow"
        val weatherResponse = createMockWeatherResponse()
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(match { it is WeatherUiState.Success }) }
    }

    @Test
    fun `searchWeather with network error should show error message`() = runTest {
        // Given
        val cityName = "Moscow"
        coEvery { repository.getWeather(any(), any()) } returns Result.failure(UnknownHostException())

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(WeatherUiState.Error("Нет подключения к интернету")) }
    }

    @Test
    fun `searchWeather with timeout error should show timeout message`() = runTest {
        // Given
        val cityName = "Moscow"
        coEvery { repository.getWeather(any(), any()) } returns Result.failure(SocketTimeoutException())

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(WeatherUiState.Error("Превышено время ожидания")) }
    }

    @Test
    fun `searchWeather with 404 error should show city not found message`() = runTest {
        // Given
        val cityName = "InvalidCity"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 404
        coEvery { repository.getWeather(any(), any()) } returns Result.failure(httpException)

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(WeatherUiState.Error("Город не найден")) }
    }

    @Test
    fun `searchWeather with 401 error should show auth error message`() = runTest {
        // Given
        val cityName = "Moscow"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 401
        coEvery { repository.getWeather(any(), any()) } returns Result.failure(httpException)

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(WeatherUiState.Error("Ошибка авторизации")) }
    }

    @Test
    fun `searchWeather with 500 error should show server error message`() = runTest {
        // Given
        val cityName = "Moscow"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 500
        coEvery { repository.getWeather(any(), any()) } returns Result.failure(httpException)

        // When
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify { observer.onChanged(WeatherUiState.Loading) }
        verify { observer.onChanged(WeatherUiState.Error("Ошибка сервера, попробуйте позже")) }
    }

    @Test
    fun `refreshWeather should reload weather for current city`() = runTest {
        // Given
        val cityName = "Moscow"
        val weatherResponse = createMockWeatherResponse()
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // First search to set current city
        viewModel.searchWeather(cityName)
        testDispatcher.scheduler.advanceUntilIdle()

        // When
        viewModel.refreshWeather()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then - should be called twice (search + refresh)
        verify(exactly = 2) { observer.onChanged(WeatherUiState.Loading) }
        verify(exactly = 2) { observer.onChanged(match { it is WeatherUiState.Success }) }
    }

    @Test
    fun `refreshWeather without previous search should do nothing`() = runTest {
        // When
        viewModel.refreshWeather()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then - only initial state should be set
        verify(exactly = 1) { observer.onChanged(WeatherUiState.Initial) }
    }

    @Test
    fun `mapToWeatherData should format data correctly`() = runTest {
        // Given
        val weatherResponse = createMockWeatherResponse(
            temp = 25.7,
            humidity = 65,
            windSpeed = 3.5,
            description = "облачно",
            cityName = "Москва",
            icon = "04d"
        )
        coEvery { repository.getWeather(any(), any()) } returns Result.success(weatherResponse)

        // When
        viewModel.searchWeather("Moscow")
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        verify {
            observer.onChanged(match { state ->
                if (state is WeatherUiState.Success) {
                    state.weatherData.temperature == "25°C" &&
                    state.weatherData.humidity == "65%" &&
                    state.weatherData.windSpeed == "3.5 м/с" &&
                    state.weatherData.description == "Облачно" &&
                    state.weatherData.cityName == "Москва" &&
                    state.weatherData.iconUrl == "https://openweathermap.org/img/wn/04d@2x.png"
                } else false
            })
        }
    }

    private fun createMockWeatherResponse(
        temp: Double = 20.0,
        humidity: Int = 50,
        windSpeed: Double = 5.0,
        description: String = "clear sky",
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
