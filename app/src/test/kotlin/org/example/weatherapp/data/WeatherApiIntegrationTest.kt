package org.example.weatherapp.data

import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

/**
 * Integration tests for Weather API using MockWebServer
 * Tests the full flow from API to Repository
 */
class WeatherApiIntegrationTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var apiService: WeatherApiService
    private lateinit var repository: WeatherRepository

    @Before
    fun setup() {
        // Initialize MockWebServer
        mockWebServer = MockWebServer()
        mockWebServer.start()

        // Create Retrofit instance pointing to MockWebServer
        val retrofit = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        // Create API service and repository
        apiService = retrofit.create(WeatherApiService::class.java)
        repository = WeatherRepository(apiService)
    }

    @After
    fun teardown() {
        mockWebServer.shutdown()
    }

    // ========== Successful Response Tests ==========

    @Test
    fun `test successful weather data retrieval`() = runTest {
        // Arrange - Mock successful API response
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(createSuccessfulWeatherJson())
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isSuccess)
        val weatherResponse = result.getOrNull()
        assertNotNull(weatherResponse)
        assertEquals("Moscow", weatherResponse?.name)
        assertEquals(20.5, weatherResponse?.main?.temp, 0.01)
        assertEquals(65, weatherResponse?.main?.humidity)
        assertEquals(5.5, weatherResponse?.wind?.speed, 0.01)
        assertEquals("Clear", weatherResponse?.weather?.get(0)?.main)
        assertEquals("clear sky", weatherResponse?.weather?.get(0)?.description)
    }

    @Test
    fun `test API request contains correct query parameters`() = runTest {
        // Arrange
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(createSuccessfulWeatherJson())
        mockWebServer.enqueue(mockResponse)

        // Act
        repository.getWeather("London", "my_api_key")

        // Assert - Verify request parameters
        val request = mockWebServer.takeRequest()
        assertEquals("/weather", request.path?.substringBefore('?'))
        assertTrue(request.path?.contains("q=London") == true)
        assertTrue(request.path?.contains("appid=my_api_key") == true)
        assertTrue(request.path?.contains("units=metric") == true)
        assertTrue(request.path?.contains("lang=ru") == true)
    }

    @Test
    fun `test weather data with different temperature values`() = runTest {
        // Arrange - Test with negative temperature
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(createWeatherJsonWithTemp(-15.3))
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Yakutsk", "test_api_key")

        // Assert
        assertTrue(result.isSuccess)
        assertEquals(-15.3, result.getOrNull()?.main?.temp, 0.01)
    }

    // ========== Error Scenario Tests ==========

    @Test
    fun `test 404 city not found error`() = runTest {
        // Arrange - Mock 404 response
        val mockResponse = MockResponse()
            .setResponseCode(404)
            .setBody("""{"cod":"404","message":"city not found"}""")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("NonExistentCity", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is HttpException)
        assertEquals(404, (exception as HttpException).code())
    }

    @Test
    fun `test 401 unauthorized error - invalid API key`() = runTest {
        // Arrange - Mock 401 response
        val mockResponse = MockResponse()
            .setResponseCode(401)
            .setBody("""{"cod":401,"message":"Invalid API key"}""")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "invalid_key")

        // Assert
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is HttpException)
        assertEquals(401, (exception as HttpException).code())
    }

    @Test
    fun `test 500 server error`() = runTest {
        // Arrange - Mock 500 response
        val mockResponse = MockResponse()
            .setResponseCode(500)
            .setBody("""{"message":"Internal server error"}""")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is HttpException)
        assertEquals(500, (exception as HttpException).code())
    }

    @Test
    fun `test 503 service unavailable error`() = runTest {
        // Arrange - Mock 503 response
        val mockResponse = MockResponse()
            .setResponseCode(503)
            .setBody("""{"message":"Service temporarily unavailable"}""")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is HttpException)
        assertEquals(503, (exception as HttpException).code())
    }

    @Test
    fun `test timeout error`() = runTest {
        // Arrange - Mock delayed response to simulate timeout
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody(createSuccessfulWeatherJson())
            .setBodyDelay(5, TimeUnit.SECONDS)
        mockWebServer.enqueue(mockResponse)

        // Create a new Retrofit with short timeout
        val retrofitWithTimeout = Retrofit.Builder()
            .baseUrl(mockWebServer.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .client(
                okhttp3.OkHttpClient.Builder()
                    .readTimeout(1, TimeUnit.SECONDS)
                    .build()
            )
            .build()

        val apiServiceWithTimeout = retrofitWithTimeout.create(WeatherApiService::class.java)
        val repositoryWithTimeout = WeatherRepository(apiServiceWithTimeout)

        // Act
        val result = repositoryWithTimeout.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
        val exception = result.exceptionOrNull()
        assertTrue(exception is SocketTimeoutException || exception?.cause is SocketTimeoutException)
    }

    @Test
    fun `test malformed JSON response`() = runTest {
        // Arrange - Mock response with invalid JSON
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody("""{"invalid": "json structure""")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
    }

    @Test
    fun `test empty response body`() = runTest {
        // Arrange - Mock empty response
        val mockResponse = MockResponse()
            .setResponseCode(200)
            .setBody("")
        mockWebServer.enqueue(mockResponse)

        // Act
        val result = repository.getWeather("Moscow", "test_api_key")

        // Assert
        assertTrue(result.isFailure)
    }

    // ========== Multiple Cities Test ==========

    @Test
    fun `test multiple sequential requests for different cities`() = runTest {
        // Arrange - Queue multiple responses
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(createWeatherJsonForCity("Moscow", 20.0))
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(createWeatherJsonForCity("London", 15.0))
        )
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(createWeatherJsonForCity("Tokyo", 25.0))
        )

        // Act & Assert - First request
        val result1 = repository.getWeather("Moscow", "test_api_key")
        assertTrue(result1.isSuccess)
        assertEquals("Moscow", result1.getOrNull()?.name)
        assertEquals(20.0, result1.getOrNull()?.main?.temp, 0.01)

        // Act & Assert - Second request
        val result2 = repository.getWeather("London", "test_api_key")
        assertTrue(result2.isSuccess)
        assertEquals("London", result2.getOrNull()?.name)
        assertEquals(15.0, result2.getOrNull()?.main?.temp, 0.01)

        // Act & Assert - Third request
        val result3 = repository.getWeather("Tokyo", "test_api_key")
        assertTrue(result3.isSuccess)
        assertEquals("Tokyo", result3.getOrNull()?.name)
        assertEquals(25.0, result3.getOrNull()?.main?.temp, 0.01)
    }

    // ========== Helper Methods ==========

    private fun createSuccessfulWeatherJson(): String {
        return """
            {
                "main": {
                    "temp": 20.5,
                    "humidity": 65
                },
                "weather": [
                    {
                        "id": 800,
                        "main": "Clear",
                        "description": "clear sky",
                        "icon": "01d"
                    }
                ],
                "wind": {
                    "speed": 5.5
                },
                "name": "Moscow"
            }
        """.trimIndent()
    }

    private fun createWeatherJsonWithTemp(temp: Double): String {
        return """
            {
                "main": {
                    "temp": $temp,
                    "humidity": 70
                },
                "weather": [
                    {
                        "id": 600,
                        "main": "Snow",
                        "description": "light snow",
                        "icon": "13d"
                    }
                ],
                "wind": {
                    "speed": 3.2
                },
                "name": "Yakutsk"
            }
        """.trimIndent()
    }

    private fun createWeatherJsonForCity(cityName: String, temp: Double): String {
        return """
            {
                "main": {
                    "temp": $temp,
                    "humidity": 60
                },
                "weather": [
                    {
                        "id": 800,
                        "main": "Clear",
                        "description": "clear sky",
                        "icon": "01d"
                    }
                ],
                "wind": {
                    "speed": 4.0
                },
                "name": "$cityName"
            }
        """.trimIndent()
    }
}
