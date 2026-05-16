package com.vidyarthi.bus.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vidyarthi.bus.R
import com.vidyarthi.bus.databinding.ItemAdminRouteBinding
import com.vidyarthi.bus.model.BusRoute
import com.vidyarthi.bus.model.CrowdStatus
import com.vidyarthi.bus.model.RouteStatus
import com.vidyarthi.bus.util.TimeUtils

class AdminRouteAdapter(
    private val onSimulate: (BusRoute) -> Unit,
    private val onReset: (BusRoute) -> Unit,
    private val onDelete: (BusRoute) -> Unit
) : RecyclerView.Adapter<AdminRouteAdapter.ViewHolder>() {

    private var routes: List<BusRoute> = emptyList()
    private var statuses: Map<String, RouteStatus> = emptyMap()

    fun submitList(routes: List<BusRoute>, statuses: Map<String, RouteStatus>) {
        this.routes = routes
        this.statuses = statuses
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: ItemAdminRouteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(route: BusRoute, status: RouteStatus?) {
            binding.tvRouteName.text = route.routeName
            binding.tvStops.text = if (route.stops.isEmpty()) "No stops defined"
            else route.stops.joinToString(" → ")

            val crowd = status?.currentCrowdLevel ?: CrowdStatus.EMPTY
            val activeUsers = status?.activeUsers ?: 0
            val lastUpdated = status?.lastUpdated ?: 0L

            val (colorRes, label) = when (crowd) {
                CrowdStatus.EMPTY -> Pair(R.color.crowd_empty, "🟢 Empty")
                CrowdStatus.MODERATE -> Pair(R.color.crowd_moderate, "🟡 Moderate")
                CrowdStatus.FULL -> Pair(R.color.crowd_full, "🔴 Full")
            }

            binding.tvCrowdStatus.text = label
            binding.tvCrowdStatus.setTextColor(ContextCompat.getColor(binding.root.context, colorRes))
            binding.tvActiveUsers.text = "$activeUsers active user(s)"
            binding.tvLastUpdated.text = if (lastUpdated > 0) "Updated ${TimeUtils.getRelativeTime(lastUpdated)}" else "No data yet"

            binding.btnSimulate.setOnClickListener { onSimulate(route) }
            binding.btnReset.setOnClickListener { onReset(route) }
            binding.btnDelete.setOnClickListener { onDelete(route) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemAdminRouteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val route = routes[position]
        holder.bind(route, statuses[route.routeId])
    }

    override fun getItemCount() = routes.size
}
