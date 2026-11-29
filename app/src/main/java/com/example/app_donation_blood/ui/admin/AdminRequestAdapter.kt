package com.example.app_donation_blood.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.ItemAdminRequestBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminRequestAdapter(
    private val onForceFulfill: (BloodRequest) -> Unit,
    private val onCancel: (BloodRequest) -> Unit,
    private val onDelete: (BloodRequest) -> Unit
) : ListAdapter<BloodRequest, AdminRequestAdapter.RequestViewHolder>(DiffCallback) {

    inner class RequestViewHolder(private val binding: ItemAdminRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        fun bind(request: BloodRequest) {
            val context = binding.root.context

            binding.tvAdminReqBloodGroup.text = request.bloodGroup
            binding.tvAdminReqPatientName.text = request.patientName.ifBlank { "Patient Request" }
            binding.tvAdminReqHospital.text = "${request.hospital} • ${request.city}"
            binding.tvAdminReqUnits.text = "${request.unitsNeeded} ${if (request.unitsNeeded > 1) "Units" else "Unit"} Needed"
            binding.tvAdminReqPhone.text = request.contactPhone.ifBlank { "No Contact Phone" }

            // Urgency badge
            if (request.urgency.equals(BloodRequest.URGENCY_EMERGENCY, ignoreCase = true)) {
                binding.tvAdminReqUrgency.text = "Emergency"
                binding.tvAdminReqUrgency.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.emergency_bg)
                )
                binding.tvAdminReqUrgency.setTextColor(
                    ContextCompat.getColor(context, R.color.emergency_red)
                )
            } else {
                binding.tvAdminReqUrgency.text = "Normal"
                binding.tvAdminReqUrgency.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.admin_surface_card)
                )
                binding.tvAdminReqUrgency.setTextColor(
                    ContextCompat.getColor(context, R.color.admin_text_secondary)
                )
            }

            // Status Badge
            when (request.status) {
                BloodRequest.STATUS_OPEN -> {
                    binding.tvAdminReqStatusBadge.text = "Open"
                    binding.tvAdminReqStatusBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.status_open_bg)
                    )
                    binding.tvAdminReqStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.status_open_text)
                    )
                    binding.btnAdminForceFulfill.visibility = View.VISIBLE
                    binding.btnAdminCancelRequest.visibility = View.VISIBLE
                }
                BloodRequest.STATUS_ACCEPTED -> {
                    binding.tvAdminReqStatusBadge.text = "Accepted"
                    binding.tvAdminReqStatusBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.status_accepted_bg)
                    )
                    binding.tvAdminReqStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.status_accepted_text)
                    )
                    binding.btnAdminForceFulfill.visibility = View.VISIBLE
                    binding.btnAdminCancelRequest.visibility = View.VISIBLE
                }
                BloodRequest.STATUS_FULFILLED -> {
                    binding.tvAdminReqStatusBadge.text = "Fulfilled"
                    binding.tvAdminReqStatusBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.status_fulfilled_bg)
                    )
                    binding.tvAdminReqStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.status_fulfilled_text)
                    )
                    binding.btnAdminForceFulfill.visibility = View.GONE
                    binding.btnAdminCancelRequest.visibility = View.GONE
                }
                else -> {
                    binding.tvAdminReqStatusBadge.text = request.status.ifBlank { "Cancelled" }
                    binding.tvAdminReqStatusBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.status_cancelled_bg)
                    )
                    binding.tvAdminReqStatusBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.status_cancelled_text)
                    )
                    binding.btnAdminForceFulfill.visibility = View.GONE
                    binding.btnAdminCancelRequest.visibility = View.GONE
                }
            }

            // Additional Notes
            if (request.additionalNotes.isNotBlank()) {
                binding.tvAdminReqNotes.visibility = View.VISIBLE
                binding.tvAdminReqNotes.text = "Note: ${request.additionalNotes}"
            } else {
                binding.tvAdminReqNotes.visibility = View.GONE
            }

            // Date & ID
            val formattedDate = if (request.createdAt > 0) dateFormat.format(Date(request.createdAt)) else "Unknown"
            val shortId = if (request.requestId.length > 8) "${request.requestId.take(4)}...${request.requestId.takeLast(4)}" else request.requestId
            binding.tvAdminReqDate.text = "ID: $shortId • $formattedDate"

            // Actions
            binding.btnAdminForceFulfill.setOnClickListener { onForceFulfill(request) }
            binding.btnAdminCancelRequest.setOnClickListener { onCancel(request) }
            binding.btnAdminDeleteRequest.setOnClickListener { onDelete(request) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemAdminRequestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<BloodRequest>() {
            override fun areItemsTheSame(oldItem: BloodRequest, newItem: BloodRequest): Boolean {
                return oldItem.requestId == newItem.requestId
            }

            override fun areContentsTheSame(oldItem: BloodRequest, newItem: BloodRequest): Boolean {
                return oldItem == newItem
            }
        }
    }
}

