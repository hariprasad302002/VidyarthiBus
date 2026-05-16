package com.vidyarthi.bus.ui

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.google.maps.android.PolyUtil
import com.vidyarthi.bus.R
import com.vidyarthi.bus.databinding.ActivityBusTrackingBinding
import com.vidyarthi.bus.repository.BusRepository
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

class BusTrackingActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var binding: ActivityBusTrackingBinding
    private lateinit var mMap: GoogleMap
    private val repository = BusRepository()
    
    private var busMarker: Marker? = null
    private var routePolyline: Polyline? = null
    private var lastLocation: LatLng? = null
    
    private var routeId: String? = null
    private var routeName: String? = null
    private var polylinePoints: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBusTrackingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        routeId = intent.getStringExtra("ROUTE_ID")
        routeName = intent.getStringExtra("ROUTE_NAME")
        polylinePoints = intent.getStringExtra("POLYLINE")

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Track: $routeName"
        binding.tvRouteName.text = routeName ?: "Live Tracking"

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        binding.fabCenter.setOnClickListener {
            lastLocation?.let {
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(it, 16f))
            } ?: Toast.makeText(this, "Bus location not received yet", Toast.LENGTH_SHORT).show()
        }

        binding.btnSimulateLive.setOnClickListener {
            simulateMove()
        }
    }

    private fun simulateMove() {
        val id = routeId ?: return
        // Fallback to Sir MVIT coordinates if no last location exists
        val baseLat = lastLocation?.latitude ?: 13.1509
        val baseLng = lastLocation?.longitude ?: 77.6097
        
        val newLat = baseLat + (Math.random() - 0.5) * 0.002
        val newLng = baseLng + (Math.random() - 0.5) * 0.002
        
        lifecycleScope.launch {
            repository.updateBusLocation(id, newLat, newLng) { success, error ->
                if (!success) {
                    Toast.makeText(this@BusTrackingActivity, "Simulate Failed: $error", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@BusTrackingActivity, "Bus location updated!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.setPadding(0, 200, 0, 0)
        
        drawRoutePath()
        startTracking()
    }

    private fun drawRoutePath() {
        if (polylinePoints.isNullOrEmpty()) return

        try {
            val path = PolyUtil.decode(polylinePoints!!)
            if (path.isNotEmpty()) {
                // 1. Add Dark Path with thick black color
                routePolyline = mMap.addPolyline(
                    PolylineOptions()
                        .addAll(path)
                        .color(Color.parseColor("#121212")) // Near pure black
                        .width(16f)
                        .geodesic(true)
                        .zIndex(1f)
                )
                
                // 2. Add White Outline for better visibility
                mMap.addPolyline(
                    PolylineOptions()
                        .addAll(path)
                        .color(Color.WHITE)
                        .width(20f)
                        .zIndex(0.5f)
                )
                
                // 3. Add Start Position Marker (Green)
                mMap.addMarker(
                    MarkerOptions()
                        .position(path.first())
                        .title("Start: ${routeName}")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                )

                // 4. Add Stop Position Marker (Red)
                mMap.addMarker(
                    MarkerOptions()
                        .position(path.last())
                        .title("Stop: ${routeName}")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                )
                
                // Zoom to fit the entire route
                val boundsBuilder = LatLngBounds.Builder()
                path.forEach { boundsBuilder.include(it) }
                mMap.moveCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 200))
            }
        } catch (e: Exception) {
            Log.e("Tracking", "Polyline error: ${e.message}")
        }
    }

    private fun startTracking() {
        val id = routeId ?: return
        lifecycleScope.launch {
            repository.getBusLocation(id)
                .catch { e ->
                    Log.e("Tracking", "Firebase Error: ${e.message}")
                    runOnUiThread {
                        Toast.makeText(this@BusTrackingActivity, "Database Error: ${e.message}", Toast.LENGTH_LONG).show()
                        binding.tvBusStatus.text = "Connection Error"
                        binding.tvBusStatus.setTextColor(Color.RED)
                    }
                }
                .collect { location ->
                    if (location != null) {
                        val pos = LatLng(location.latitude, location.longitude)
                        lastLocation = pos
                        updateBusMarker(pos)
                        binding.tvBusStatus.text = "Bus is Live"
                        binding.tvBusStatus.setTextColor(Color.parseColor("#2E7D32"))
                    } else {
                        binding.tvBusStatus.text = "Waiting for bus signal..."
                        binding.tvBusStatus.setTextColor(Color.GRAY)
                    }
                }
        }
    }

    private fun updateBusMarker(position: LatLng) {
        if (busMarker == null) {
            busMarker = mMap.addMarker(
                MarkerOptions()
                    .position(position)
                    .title("Current Bus")
                    .zIndex(2f)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE))
            )
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 16f))
        } else {
            busMarker?.position = position
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
