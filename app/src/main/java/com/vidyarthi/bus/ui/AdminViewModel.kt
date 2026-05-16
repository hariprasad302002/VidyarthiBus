package com.vidyarthi.bus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.RouteStatus
import com.vidyarthi.bus.repository.BusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel : ViewModel() {

    private val repository = BusRepository()

    private val _routes = MutableStateFlow<List<BusRoute>>(emptyList())
    val routes: StateFlow<List<BusRoute>> = _routes.asStateFlow()

    private val _statuses = MutableStateFlow<Map<String, RouteStatus>>(emptyMap())
    val statuses: StateFlow<Map<String, RouteStatus>> = _statuses.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            repository.getRoutes().collect { _routes.value = it }
        }
        viewModelScope.launch {
            repository.getAllRouteStatuses().collect { _statuses.value = it }
        }
    }

    fun addRoute(name: String, stopsText: String, polyline: String) {
        if (name.isBlank()) return
        val stops = stopsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val key = "route_${System.currentTimeMillis()}"
        repository.addRoute(BusRoute(key, name, stops, true, polyline))
    }

    fun deleteRoute(routeId: String) = repository.deleteRoute(routeId)

    fun resetRoute(routeId: String) = repository.resetRouteStatus(routeId)

    fun resetAll() = repository.resetAllRoutes()

    fun simulateBusLocation(routeId: String, onResult: (Boolean, String?) -> Unit) {
        // Updated to Sir MVIT coordinates (13.1509, 77.6097)
        val lat = 13.1509 + (Math.random() - 0.5) * 0.005
        val lng = 77.6097 + (Math.random() - 0.5) * 0.005
        repository.updateBusLocation(routeId, lat, lng, onResult)
    }
}
