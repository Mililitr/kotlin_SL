package org.example.weatherapp.presentation

import android.os.Bundle
import android.text.InputFilter
import android.text.Spanned
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.ViewModelProvider
import com.bumptech.glide.Glide
import org.example.weatherapp.R
import org.example.weatherapp.data.RetrofitClient
import org.example.weatherapp.data.WeatherData
import org.example.weatherapp.data.WeatherRepository
import org.example.weatherapp.data.WeatherUiState
import org.example.weatherapp.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var viewModel: WeatherViewModel
    private lateinit var binding: ActivityMainBinding
    private var hasSuccessfulData = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewModel()
        setupInputValidation()
        setupListeners()
        observeUiState()
    }

    private fun setupViewModel() {
        val repository = WeatherRepository(RetrofitClient.weatherApiService)
        val factory = WeatherViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[WeatherViewModel::class.java]
    }

    private fun setupInputValidation() {
        // Add InputFilter to allow only letters and spaces
        val letterSpaceFilter = InputFilter { source, start, end, dest, dstart, dend ->
            for (i in start until end) {
                if (!source[i].isLetter() && source[i] != ' ') {
                    return@InputFilter ""
                }
            }
            null
        }
        binding.cityInput.filters = arrayOf(letterSpaceFilter)

        // Enable/disable search button based on input
        binding.searchButton.isEnabled = false
        binding.cityInput.addTextChangedListener { text ->
            val isNotEmpty = !text.isNullOrBlank()
            binding.searchButton.isEnabled = isNotEmpty
        }
    }

    private fun setupListeners() {
        binding.searchButton.setOnClickListener {
            val city = binding.cityInput.text.toString()
            viewModel.searchWeather(city)
            hideKeyboard()
        }

        binding.refreshButton.setOnClickListener {
            viewModel.refreshWeather()
        }

        binding.cityInput.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event?.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_ENTER)
            ) {
                val city = binding.cityInput.text.toString()
                viewModel.searchWeather(city)
                hideKeyboard()
                true
            } else {
                false
            }
        }
    }

    private fun observeUiState() {
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is WeatherUiState.Initial -> showInitialState()
                is WeatherUiState.Loading -> showLoadingState()
                is WeatherUiState.Success -> showSuccessState(state.weatherData)
                is WeatherUiState.Error -> showErrorState(state.message)
            }
        }
    }

    private fun showInitialState() {
        fadeOut(binding.progressBar)
        fadeOut(binding.weatherContainer)
        fadeOut(binding.refreshButton)
        fadeOut(binding.errorText)
        updateSearchButtonState()
    }

    private fun showLoadingState() {
        fadeIn(binding.progressBar)
        fadeOut(binding.weatherContainer)
        fadeOut(binding.refreshButton)
        fadeOut(binding.errorText)
        binding.searchButton.isEnabled = false
        binding.refreshButton.isEnabled = false
    }

    private fun showSuccessState(weatherData: WeatherData) {
        fadeOut(binding.progressBar)
        fadeIn(binding.weatherContainer)
        fadeIn(binding.refreshButton)
        fadeOut(binding.errorText)
        updateSearchButtonState()
        binding.refreshButton.isEnabled = true
        hasSuccessfulData = true

        binding.cityNameText.text = weatherData.cityName
        binding.temperatureText.text = weatherData.temperature
        binding.descriptionText.text = weatherData.description
        binding.humidityText.text = weatherData.humidity
        binding.windSpeedText.text = weatherData.windSpeed

        weatherData.iconUrl?.let { url ->
            Glide.with(this)
                .load(url)
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(binding.weatherIcon)
        }
    }

    private fun showErrorState(message: String) {
        fadeOut(binding.progressBar)
        fadeIn(binding.errorText)
        binding.errorText.text = message
        
        // If we have previous successful data, keep it visible
        if (hasSuccessfulData) {
            fadeIn(binding.weatherContainer)
            fadeIn(binding.refreshButton)
            binding.refreshButton.isEnabled = true
        } else {
            fadeOut(binding.weatherContainer)
            fadeOut(binding.refreshButton)
        }
        
        updateSearchButtonState()
    }

    private fun fadeIn(view: View) {
        if (view.visibility == View.VISIBLE && view.alpha == 1f) return
        
        view.alpha = 0f
        view.visibility = View.VISIBLE
        view.animate()
            .alpha(1f)
            .setDuration(300)
            .setListener(null)
    }

    private fun fadeOut(view: View) {
        if (view.visibility == View.GONE) return
        
        view.animate()
            .alpha(0f)
            .setDuration(300)
            .withEndAction {
                view.visibility = View.GONE
            }
    }

    private fun updateSearchButtonState() {
        val isNotEmpty = !binding.cityInput.text.isNullOrBlank()
        binding.searchButton.isEnabled = isNotEmpty
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let {
            imm.hideSoftInputFromWindow(it.windowToken, 0)
        }
    }
}
