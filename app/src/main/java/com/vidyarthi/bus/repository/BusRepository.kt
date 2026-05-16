package com.vidyarthi.bus.repository

import android.util.Log
import com.google.firebase.database.*
import com.vidyarthi.bus.model.BusLocation
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.CrowdReport
import com.vidyarthi.bus.model.CrowdStatus
import com.vidyarthi.bus.model.RouteStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class BusRepository {

    private val database = FirebaseDatabase.getInstance()
    private val routesRef = database.getReference("routes")
    private val reportsRef = database.getReference("reports")
    private val statusRef = database.getReference("status")
    private val locationRef = database.getReference("locations")

    // ── Routes ──────────────────────────────────────────────────────────────

    fun getRoutes(): Flow<List<BusRoute>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val routes = mutableListOf<BusRoute>()
                snapshot.children.forEach { child ->
                    val routeId = child.key ?: return@forEach
                    val routeName = child.child("routeName").getValue(String::class.java) ?: ""
                    val isActive = child.child("isActive").getValue(Boolean::class.java) ?: true
                    val polyline = child.child("polylinePoints").getValue(String::class.java) ?: ""
                    val stops = mutableListOf<String>()
                    child.child("stops").children.forEach { stop ->
                        stop.getValue(String::class.java)?.let { stops.add(it) }
                    }
                    if (isActive) routes.add(BusRoute(routeId, routeName, stops, isActive, polyline))
                }
                trySend(routes)
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("Firebase", "Routes error: ${error.message}")
                close(error.toException())
            }
        }
        routesRef.addValueEventListener(listener)
        awaitClose { routesRef.removeEventListener(listener) }
    }

    fun addRoute(route: BusRoute) {
        val key = routesRef.push().key ?: return
        routesRef.child(key).setValue(
            mapOf(
                "routeName" to route.routeName,
                "stops" to route.stops,
                "isActive" to route.isActive,
                "polylinePoints" to route.polylinePoints
            )
        ).addOnFailureListener { Log.e("Firebase", "Add route failed: ${it.message}") }
        
        statusRef.child(key).setValue(
            mapOf(
                "routeId" to key,
                "currentCrowdLevel" to "EMPTY",
                "activeUsers" to 0,
                "lastUpdated" to ServerValue.TIMESTAMP
            )
        )
    }

    fun deleteRoute(routeId: String) {
        routesRef.child(routeId).removeValue()
        statusRef.child(routeId).removeValue()
        reportsRef.child(routeId).removeValue()
        locationRef.child(routeId).removeValue()
    }

    // ── Crowd Status ─────────────────────────────────────────────────────────

    fun getRouteStatus(routeId: String): Flow<RouteStatus> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val level = snapshot.child("currentCrowdLevel").getValue(String::class.java) ?: "EMPTY"
                val activeUsers = snapshot.child("activeUsers").getValue(Long::class.java)?.toInt() ?: 0
                val lastUpdated = snapshot.child("lastUpdated").getValue(Long::class.java) ?: 0L
                trySend(RouteStatus(routeId, CrowdStatus.fromString(level), activeUsers, lastUpdated))
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("Firebase", "Status error: ${error.message}")
                close(error.toException())
            }
        }
        statusRef.child(routeId).addValueEventListener(listener)
        awaitClose { statusRef.child(routeId).removeEventListener(listener) }
    }

    fun getAllRouteStatuses(): Flow<Map<String, RouteStatus>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val statuses = mutableMapOf<String, RouteStatus>()
                snapshot.children.forEach { child ->
                    val routeId = child.key ?: return@forEach
                    val level = child.child("currentCrowdLevel").getValue(String::class.java) ?: "EMPTY"
                    val activeUsers = child.child("activeUsers").getValue(Long::class.java)?.toInt() ?: 0
                    val lastUpdated = child.child("lastUpdated").getValue(Long::class.java) ?: 0L
                    statuses[routeId] = RouteStatus(routeId, CrowdStatus.fromString(level), activeUsers, lastUpdated)
                }
                trySend(statuses)
            }
            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        statusRef.addValueEventListener(listener)
        awaitClose { statusRef.removeEventListener(listener) }
    }

    fun reportCrowd(userId: String, routeId: String, status: CrowdStatus) {
        val reportKey = reportsRef.child(routeId).push().key ?: return
        reportsRef.child(routeId).child(reportKey).setValue(
            mapOf(
                "userId" to userId,
                "routeId" to routeId,
                "crowdStatus" to status.name,
                "timestamp" to ServerValue.TIMESTAMP
            )
        )

        statusRef.child(routeId).runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result {
                currentData.child("currentCrowdLevel").value = status.name
                val current = currentData.child("activeUsers").getValue(Long::class.java) ?: 0L
                currentData.child("activeUsers").value = current + 1
                currentData.child("lastUpdated").value = ServerValue.TIMESTAMP
                return Transaction.success(currentData)
            }
            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                if (error != null) Log.e("Firebase", "Report transaction failed: ${error.message}")
            }
        })
    }

    fun resetRouteStatus(routeId: String) {
        statusRef.child(routeId).setValue(
            mapOf(
                "routeId" to routeId,
                "currentCrowdLevel" to "EMPTY",
                "activeUsers" to 0,
                "lastUpdated" to ServerValue.TIMESTAMP
            )
        )
        reportsRef.child(routeId).removeValue()
    }

    fun resetAllRoutes() {
        routesRef.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.children.forEach { child ->
                    child.key?.let { resetRouteStatus(it) }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }

    // ── Live Tracking ────────────────────────────────────────────────────────

    fun getBusLocation(routeId: String): Flow<BusLocation?> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (snapshot.exists()) {
                    val lat = snapshot.child("latitude").getValue(Double::class.java) ?: 0.0
                    val lng = snapshot.child("longitude").getValue(Double::class.java) ?: 0.0
                    val time = snapshot.child("lastUpdated").getValue(Long::class.java) ?: 0L
                    trySend(BusLocation(routeId = routeId, latitude = lat, longitude = lng, lastUpdated = time))
                } else {
                    trySend(null)
                }
            }
            override fun onCancelled(error: DatabaseError) {
                Log.e("Firebase", "Location listen error: ${error.message}")
                close(error.toException())
            }
        }
        locationRef.child(routeId).addValueEventListener(listener)
        awaitClose { locationRef.child(routeId).removeEventListener(listener) }
    }

    fun updateBusLocation(routeId: String, latitude: Double, longitude: Double, onResult: (Boolean, String?) -> Unit) {
        locationRef.child(routeId).setValue(
            mapOf(
                "routeId" to routeId,
                "latitude" to latitude,
                "longitude" to longitude,
                "lastUpdated" to ServerValue.TIMESTAMP
            )
        ).addOnCompleteListener { task ->
            if (task.isSuccessful) onResult(true, null)
            else onResult(false, task.exception?.message)
        }
    }
}
