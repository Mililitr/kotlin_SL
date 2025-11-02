package org.example.weatherapp.data

sealed class WeatherUiState {
    object Initial : WeatherUiState()
    object Loading : WeatherUiState()
    data class Success(val weatherData: WeatherData) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

data class WeatherData(
    val cityName: String,
    val temperature: String,
    val humidity: String,
    val windSpeed: String,
    val description: String,
    val iconUrl: String?
)
