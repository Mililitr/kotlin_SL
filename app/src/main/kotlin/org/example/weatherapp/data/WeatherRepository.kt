package org.example.weatherapp.data

class WeatherRepository(
    private val apiService: WeatherApiService
) {
    suspend fun getWeather(cityName: String, apiKey: String): Result<WeatherResponse> {
        return try {
            val response = apiService.getCurrentWeather(cityName, apiKey)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
