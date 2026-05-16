package com.vidyarthi.bus.model

data class BusRoute(
    val routeId: String = "",
    val routeName: String = "",
    val stops: List<String> = emptyList(),
    val isActive: Boolean = true,
    val polylinePoints: String = "" // For route mapping
)

data class BusLocation(
    val busId: String = "",
    val routeId: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val lastUpdated: Long = System.currentTimeMillis()
)

data class CrowdReport(
    val userId: String = "",
    val routeId: String = "",
    val crowdStatus: CrowdStatus = CrowdStatus.EMPTY,
    val timestamp: Long = System.currentTimeMillis()
)

data class RouteStatus(
    val routeId: String = "",
    val currentCrowdLevel: CrowdStatus = CrowdStatus.EMPTY,
    val activeUsers: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)

enum class CrowdStatus(val displayName: String, val colorRes: Int) {
    EMPTY("Empty", 0),
    MODERATE("Moderate", 1),
    FULL("Full", 2);

    companion object {
        fun fromString(value: String): CrowdStatus = when (value.uppercase()) {
            "EMPTY" -> EMPTY
            "MODERATE" -> MODERATE
            "FULL" -> FULL
            else -> EMPTY
        }
    }
}
