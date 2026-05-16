package com.vidyarthi.bus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.CrowdStatus
import com.vidyarthi.bus.model.RouteStatus
import com.vidyarthi.bus.repository.BusRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainViewModel : ViewModel() {

    private val repository = BusRepository()

    private val _routes = MutableStateFlow<List<BusRoute>>(emptyList())
    val routes: StateFlow<List<BusRoute>> = _routes.asStateFlow()

    private val _selectedRoute = MutableStateFlow<BusRoute?>(null)
    val selectedRoute: StateFlow<BusRoute?> = _selectedRoute.asStateFlow()

    private val _routeStatus = MutableStateFlow<RouteStatus?>(null)
    val routeStatus: StateFlow<RouteStatus?> = _routeStatus.asStateFlow()

    private val _reportSuccess = MutableStateFlow(false)
    val reportSuccess: StateFlow<Boolean> = _reportSuccess.asStateFlow()

    init {
        loadRoutes()
    }

    private fun loadRoutes() {
        viewModelScope.launch {
            repository.getRoutes().collect { _routes.value = it }
        }
    }

    fun selectRoute(route: BusRoute) {
        _selectedRoute.value = route
        viewModelScope.launch {
            repository.getRouteStatus(route.routeId).collect { _routeStatus.value = it }
        }
    }

    fun reportCrowd(userId: String, status: CrowdStatus) {
        val routeId = _selectedRoute.value?.routeId ?: return
        repository.reportCrowd(userId, routeId, status)
        _reportSuccess.value = true
    }

    fun clearReportSuccess() { _reportSuccess.value = false }
}
