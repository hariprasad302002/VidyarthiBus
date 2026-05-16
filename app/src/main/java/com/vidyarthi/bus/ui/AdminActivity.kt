package com.vidyarthi.bus.ui

import android.graphics.Color
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.vidyarthi.bus.databinding.ActivityAdminBinding
import com.vidyarthi.bus.databinding.DialogAddRouteBinding
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.RouteStatus
import kotlinx.coroutines.launch

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding
    private val viewModel: AdminViewModel by viewModels()
    private lateinit var adapter: AdminRouteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Admin Panel"

        setupChart()

        adapter = AdminRouteAdapter(
            onSimulate = { route -> 
                viewModel.simulateBusLocation(route.routeId) { success, error ->
                    if (success) {
                        Toast.makeText(this, "Simulating bus for ${route.routeName}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Simulation failed: $error", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onReset = { route -> viewModel.resetRoute(route.routeId) },
            onDelete = { route ->
                AlertDialog.Builder(this)
                    .setTitle("Delete Route")
                    .setMessage("Delete \"${route.routeName}\"? This cannot be undone.")
                    .setPositiveButton("Delete") { _, _ -> viewModel.deleteRoute(route.routeId) }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        )

        binding.rvRoutes.adapter = adapter

        setupObservers()

        binding.fabAddRoute.setOnClickListener { showAddRouteDialog() }

        binding.btnResetAll.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Reset All Routes")
                .setMessage("This will clear all crowd reports for every route. Continue?")
                .setPositiveButton("Reset All") { _, _ ->
                    viewModel.resetAll()
                    Toast.makeText(this, "All routes reset.", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun setupChart() {
        binding.barChart.apply {
            description.isEnabled = false
            setDrawGridBackground(false)
            setDrawBarShadow(false)
            setDrawValueAboveBar(true)
            setPinchZoom(false)
            setScaleEnabled(false)
            
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                labelRotationAngle = -45f
            }
            
            axisLeft.apply {
                setDrawGridLines(true)
                axisMinimum = 0f
            }
            
            axisRight.isEnabled = false
            legend.isEnabled = false
        }
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.routes.collect { routes ->
                lifecycleScope.launch {
                    viewModel.statuses.collect { statuses ->
                        adapter.submitList(routes, statuses)
                        updateChart(routes, statuses)
                    }
                }
            }
        }
    }

    private fun updateChart(routes: List<BusRoute>, statuses: Map<String, RouteStatus>) {
        if (routes.isEmpty()) {
            binding.barChart.clear()
            return
        }

        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()

        routes.forEachIndexed { index, route ->
            val count = statuses[route.routeId]?.activeUsers?.toFloat() ?: 0f
            entries.add(BarEntry(index.toFloat(), count))
            labels.add(route.routeName)
        }

        val dataSet = BarDataSet(entries, "Reports per Route").apply {
            color = Color.parseColor("#1565C0") // primary color
            valueTextColor = Color.BLACK
            valueTextSize = 10f
        }

        binding.barChart.apply {
            data = BarData(dataSet).apply {
                barWidth = 0.6f
            }
            xAxis.valueFormatter = IndexAxisValueFormatter(labels)
            notifyDataSetChanged()
            invalidate()
        }
    }

    private fun showAddRouteDialog() {
        val dialogBinding = DialogAddRouteBinding.inflate(layoutInflater)
        AlertDialog.Builder(this)
            .setTitle("Add New Route")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val name = dialogBinding.etRouteName.text.toString().trim()
                val stops = dialogBinding.etStops.text.toString().trim()
                val polyline = dialogBinding.etPolyline.text.toString().trim()
                
                if (name.isEmpty()) {
                    Toast.makeText(this, "Route name is required.", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewModel.addRoute(name, stops, polyline)
                Toast.makeText(this, "Route \"$name\" added.", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
