package org.example.weatherapp.data

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class WeatherRepositoryTest {

    private lateinit var apiService: WeatherApiService
    private lateinit var repository: WeatherRepository

    @Before
    fun setup() {
        apiService = mockk()
        repository = WeatherRepository(apiService)
    }

    @Test
    fun `getWeather with successful response should return success result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "test_api_key"
        val expectedResponse = createMockWeatherResponse()
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } returns expectedResponse

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(expectedResponse, result.getOrNull())
        coVerify(exactly = 1) { apiService.getCurrentWeather(cityName, apiKey) }
    }

    @Test
    fun `getWeather with network error should return failure result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "test_api_key"
        val exception = UnknownHostException("No internet")
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws exception

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnknownHostException)
        coVerify(exactly = 1) { apiService.getCurrentWeather(cityName, apiKey) }
    }

    @Test
    fun `getWeather with timeout error should return failure result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "test_api_key"
        val exception = SocketTimeoutException("Timeout")
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws exception

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SocketTimeoutException)
    }

    @Test
    fun `getWeather with HTTP 404 error should return failure result`() = runTest {
        // Given
        val cityName = "InvalidCity"
        val apiKey = "test_api_key"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 404
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws httpException

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
        assertEquals(404, (result.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun `getWeather with HTTP 401 error should return failure result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "invalid_key"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 401
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws httpException

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
        assertEquals(401, (result.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun `getWeather with HTTP 500 error should return failure result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "test_api_key"
        val httpException = mockk<HttpException>()
        coEvery { httpException.code() } returns 500
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws httpException

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
        assertEquals(500, (result.exceptionOrNull() as HttpException).code())
    }

    @Test
    fun `getWeather with generic IOException should return failure result`() = runTest {
        // Given
        val cityName = "Moscow"
        val apiKey = "test_api_key"
        val exception = IOException("Network error")
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } throws exception

        // When
        val result = repository.getWeather(cityName, apiKey)

        // Then
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IOException)
    }

    @Test
    fun `getWeather should pass correct parameters to API service`() = runTest {
        // Given
        val cityName = "London"
        val apiKey = "my_api_key"
        val expectedResponse = createMockWeatherResponse(cityName = "London")
        coEvery { apiService.getCurrentWeather(cityName, apiKey) } returns expectedResponse

        // When
        repository.getWeather(cityName, apiKey)

        // Then
        coVerify { apiService.getCurrentWeather(cityName, apiKey) }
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
