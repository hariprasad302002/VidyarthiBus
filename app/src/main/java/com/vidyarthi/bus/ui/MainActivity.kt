package com.vidyarthi.bus.ui

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.vidyarthi.bus.R
import com.vidyarthi.bus.databinding.ActivityMainBinding
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.CrowdStatus
import com.vidyarthi.bus.util.NetworkUtils
import com.vidyarthi.bus.util.TimeUtils
import com.vidyarthi.bus.util.UserPreferences
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MainViewModel by viewModels()
    private lateinit var userId: String
    private var routeList: List<BusRoute> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)

        userId = UserPreferences.getUserId(this)

        if (!NetworkUtils.isConnected(this)) {
            Toast.makeText(this, "No internet connection. Please connect to use Vidyarthi-Bus.", Toast.LENGTH_LONG).show()
        }

        setupObservers()
        setupClickListeners()
    }

    private fun setupObservers() {
        lifecycleScope.launch {
            viewModel.routes.collect { routes ->
                routeList = routes
                val names = mutableListOf("Select a route…") + routes.map { it.routeName }
                val adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_item, names)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                binding.spinnerRoutes.adapter = adapter

                if (routes.isEmpty()) {
                    binding.tvNoRoutes.visibility = View.VISIBLE
                    binding.cardStatus.visibility = View.GONE
                } else {
                    binding.tvNoRoutes.visibility = View.GONE
                }
            }
        }

        lifecycleScope.launch {
            viewModel.routeStatus.collect { status ->
                status ?: return@collect
                binding.cardStatus.visibility = View.VISIBLE
                binding.cardReporting.visibility = View.VISIBLE

                val (colorRes, icon, label) = when (status.currentCrowdLevel) {
                    CrowdStatus.EMPTY -> Triple(R.color.crowd_empty, "🟢", "EMPTY")
                    CrowdStatus.MODERATE -> Triple(R.color.crowd_moderate, "🟡", "MODERATE")
                    CrowdStatus.FULL -> Triple(R.color.crowd_full, "🔴", "FULL")
                }

                binding.tvCrowdIcon.text = icon
                binding.tvCrowdLevel.text = label
                binding.tvCrowdLevel.setTextColor(ContextCompat.getColor(this@MainActivity, colorRes))
                binding.tvActiveUsers.text = "${status.activeUsers} students reported"
                binding.tvLastUpdated.text = "Updated ${TimeUtils.getRelativeTime(status.lastUpdated)}"
                binding.crowdIndicatorBar.setBackgroundColor(ContextCompat.getColor(this@MainActivity, colorRes))
            }
        }

        lifecycleScope.launch {
            viewModel.reportSuccess.collect { success ->
                if (success) {
                    Toast.makeText(this@MainActivity, "✅ Report submitted! Thank you.", Toast.LENGTH_SHORT).show()
                    viewModel.clearReportSuccess()
                }
            }
        }
    }

    private fun setupClickListeners() {
        binding.spinnerRoutes.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) {
                    binding.cardStatus.visibility = View.GONE
                    binding.cardReporting.visibility = View.GONE
                    return
                }
                viewModel.selectRoute(routeList[position - 1])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        binding.btnEmpty.setOnClickListener { submitReport(CrowdStatus.EMPTY) }
        binding.btnModerate.setOnClickListener { submitReport(CrowdStatus.MODERATE) }
        binding.btnFull.setOnClickListener { submitReport(CrowdStatus.FULL) }

        binding.btnTrackBus.setOnClickListener {
            val selected = viewModel.selectedRoute.value ?: return@setOnClickListener
            val intent = Intent(this, BusTrackingActivity::class.java).apply {
                putExtra("ROUTE_ID", selected.routeId)
                putExtra("ROUTE_NAME", selected.routeName)
                putExtra("POLYLINE", selected.polylinePoints)
            }
            startActivity(intent)
        }
    }

    private fun submitReport(status: CrowdStatus) {
        if (!NetworkUtils.isConnected(this)) {
            Toast.makeText(this, "No internet connection.", Toast.LENGTH_SHORT).show()
            return
        }
        viewModel.reportCrowd(userId, status)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_admin -> {
                startActivity(Intent(this, AdminLoginActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
