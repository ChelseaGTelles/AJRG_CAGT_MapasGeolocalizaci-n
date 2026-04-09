package com.wiz.findmyhouse.ui.viewmodel

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wiz.findmyhouse.data.MapRepository
import com.wiz.findmyhouse.model.AddressSuggestion
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

class MapViewModel(
    private val repository: MapRepository,
    private val prefs: SharedPreferences
) : ViewModel() {

    var homeAddress by mutableStateOf(prefs.getString("home_address", "") ?: "")
        private set

    var homeLocation by mutableStateOf<GeoPoint?>(
        if (prefs.contains("home_lat")) {
            GeoPoint(
                prefs.getFloat("home_lat", 0f).toDouble(),
                prefs.getFloat("home_lon", 0f).toDouble()
            )
        } else null
    )
        private set

    var currentLocation by mutableStateOf<GeoPoint?>(null)
    
    var routePoints by mutableStateOf<List<GeoPoint>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    var suggestions by mutableStateOf<List<AddressSuggestion>>(emptyList())
        private set

    var isSearchingSuggestions by mutableStateOf(false)
        private set

    private var searchJob: Job? = null

    fun updateHome(label: String, point: GeoPoint) {
        homeAddress = label
        homeLocation = point
        routePoints = emptyList()
        
        prefs.edit().apply {
            putString("home_address", label)
            putFloat("home_lat", point.latitude.toFloat())
            putFloat("home_lon", point.longitude.toFloat())
            apply()
        }
    }

    fun onQueryChanged(query: String) {
        searchJob?.cancel()
        if (query.length < 3) {
            suggestions = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(600)
            isSearchingSuggestions = true
            suggestions = repository.searchAddress(query)
            isSearchingSuggestions = false
        }
    }

    fun calculateRoute() {
        val origin = currentLocation
        val destination = homeLocation
        if (origin != null && destination != null) {
            viewModelScope.launch {
                isLoading = true
                routePoints = repository.fetchRoute(origin, destination)
                isLoading = false
            }
        }
    }
}
