package com.example.app_donation_blood.ui.donor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.ItemDonorRequestBinding

class DonorRequestAdapter(
    private val onDetailsClick: (BloodRequest) -> Unit,
    private val onReportClick: (BloodRequest) -> Unit
) : ListAdapter<DonorRequestItem, DonorRequestAdapter.DonorRequestViewHolder>(DiffCallback) {

    inner class DonorRequestViewHolder(private val binding: ItemDonorRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DonorRequestItem) {
            val request = item.request
            val context = binding.root.context

            // Urgency Badge
            if (request.urgency == BloodRequest.URGENCY_EMERGENCY) {
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_badge_emergency)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.emergency_red))
                binding.badgeUrgency.text = context.getString(R.string.emergency_badge_text)
                val pulse = AnimationUtils.loadAnimation(context, R.anim.anim_pulse)
                binding.badgeUrgency.startAnimation(pulse)
            } else {
                binding.badgeUrgency.clearAnimation()
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                binding.badgeUrgency.text = request.urgency.uppercase()
            }

            // Own Request Badge
            if (item.isOwnRequest) {
                binding.badgeOwnRequest.visibility = View.VISIBLE
                binding.btnItemDetails.text = "View Your Request"
            } else {
                binding.badgeOwnRequest.visibility = View.GONE
                binding.btnItemDetails.text = "View & Accept"
            }

            // Incompatible Badge
            if (!item.isCompatible) {
                binding.badgeIncompatible.visibility = View.VISIBLE
            } else {
                binding.badgeIncompatible.visibility = View.GONE
            }

            // Distance Badge
            if (item.distanceFormatted.isNotBlank()) {
                binding.tvItemDistance.text = "📍 ${item.distanceFormatted}"
                binding.tvItemDistance.visibility = View.VISIBLE
            } else if (request.city.isNotBlank()) {
                binding.tvItemDistance.text = "📍 ${request.city}"
                binding.tvItemDistance.visibility = View.VISIBLE
            } else {
                binding.tvItemDistance.visibility = View.GONE
            }

            // Blood Group & Details
            binding.tvItemBloodGroup.text = request.bloodGroup
            binding.tvItemHospital.text = request.hospital
            binding.tvItemCityUnits.text = "${request.city} • ${request.unitsNeeded} unit(s) needed"

            val dateText = if (request.neededByDateFormatted.isNotBlank()) {
                request.neededByDateFormatted
            } else {
                "ASAP"
            }
            binding.tvItemNeededBy.text = "Needed by: $dateText"

            // Click Handlers
            binding.root.setOnClickListener { onDetailsClick(request) }
            binding.btnItemDetails.setOnClickListener { onDetailsClick(request) }
            binding.btnItemReport.setOnClickListener { onReportClick(request) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonorRequestViewHolder {
        val binding = ItemDonorRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DonorRequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonorRequestViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<DonorRequestItem>() {
        override fun areItemsTheSame(oldItem: DonorRequestItem, newItem: DonorRequestItem): Boolean {
            return oldItem.request.requestId == newItem.request.requestId
        }

        override fun areContentsTheSame(oldItem: DonorRequestItem, newItem: DonorRequestItem): Boolean {
            return oldItem == newItem
        }
    }
}

