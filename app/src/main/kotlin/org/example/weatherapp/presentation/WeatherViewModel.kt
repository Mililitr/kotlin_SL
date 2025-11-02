package org.example.weatherapp.presentation

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.example.weatherapp.BuildConfig
import org.example.weatherapp.data.WeatherData
import org.example.weatherapp.data.WeatherRepository
import org.example.weatherapp.data.WeatherResponse
import org.example.weatherapp.data.WeatherUiState
import retrofit2.HttpException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class WeatherViewModel(
    private val repository: WeatherRepository
) : ViewModel() {

    private val _uiState = MutableLiveData<WeatherUiState>(WeatherUiState.Initial)
    val uiState: LiveData<WeatherUiState> = _uiState

    private var currentCity: String = ""

    companion object {
        private const val API_KEY = BuildConfig.OPENWEATHER_API_KEY
        private const val ICON_BASE_URL = "https://openweathermap.org/img/wn/"
    }

    fun searchWeather(cityName: String) {
        if (cityName.isBlank()) {
            // Error message matches string resource: error_empty_city
            _uiState.value = WeatherUiState.Error("Введите название города")
            return
        }

        currentCity = cityName.trim()
        loadWeather(currentCity)
    }

    fun refreshWeather() {
        if (currentCity.isNotBlank()) {
            loadWeather(currentCity)
        }
    }

    private fun loadWeather(cityName: String) {
        _uiState.value = WeatherUiState.Loading

        viewModelScope.launch {
            repository.getWeather(cityName, API_KEY).fold(
                onSuccess = { response ->
                    _uiState.value = WeatherUiState.Success(
                        mapToWeatherData(response)
                    )
                },
                onFailure = { exception ->
                    _uiState.value = WeatherUiState.Error(
                        mapErrorMessage(exception)
                    )
                }
            )
        }
    }

    private fun mapToWeatherData(response: WeatherResponse): WeatherData {
        val temperature = "${response.main.temp.toInt()}°C"
        val humidity = "${response.main.humidity}%"
        val windSpeed = String.format("%.1f м/с", response.wind.speed)
        val description = response.weather.firstOrNull()?.description?.replaceFirstChar { 
            if (it.isLowerCase()) it.titlecase() else it.toString() 
        } ?: ""
        val iconCode = response.weather.firstOrNull()?.icon
        val iconUrl = iconCode?.let { "$ICON_BASE_URL${it}@2x.png" }

        return WeatherData(
            cityName = response.name,
            temperature = temperature,
            humidity = humidity,
            windSpeed = windSpeed,
            description = description,
            iconUrl = iconUrl
        )
    }

    private fun mapErrorMessage(exception: Throwable): String {
        // Error messages match string resources in strings.xml
        return when (exception) {
            is UnknownHostException -> "Нет подключения к интернету" // error_no_internet
            is SocketTimeoutException -> "Превышено время ожидания" // error_timeout
            is HttpException -> {
                when (exception.code()) {
                    404 -> "Город не найден" // error_city_not_found
                    401 -> "Ошибка авторизации" // error_auth
                    in 500..599 -> "Ошибка сервера, попробуйте позже" // error_server
                    else -> "Произошла ошибка: ${exception.code()}" // error_http format
                }
            }
            else -> "Неизвестная ошибка: ${exception.message}" // error_unknown format
        }
    }
}
