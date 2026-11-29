package com.example.app_donation_blood.ui.patient

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.ItemPatientRequestBinding
import com.example.app_donation_blood.utils.PrivacyRuleHelper

class PatientRequestAdapter(
    private val onCancelClick: (BloodRequest) -> Unit,
    private val onFulfillClick: (BloodRequest) -> Unit
) : ListAdapter<BloodRequest, PatientRequestAdapter.RequestViewHolder>(DiffCallback) {

    inner class RequestViewHolder(private val binding: ItemPatientRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(request: BloodRequest) {
            val context = binding.root.context

            // Urgency Badge
            if (request.urgency == BloodRequest.URGENCY_EMERGENCY) {
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_badge_emergency)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.emergency_red))
                binding.badgeUrgency.text = context.getString(R.string.emergency_badge_text)
                binding.badgeUrgency.visibility = View.VISIBLE
            } else {
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                binding.badgeUrgency.text = request.urgency.uppercase()
                binding.badgeUrgency.visibility = View.VISIBLE
            }

            // Status Badge
            when (request.status) {
                BloodRequest.STATUS_OPEN -> {
                    binding.badgeStatus.setBackgroundResource(R.drawable.bg_badge_open)
                    binding.badgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_open_text))
                    binding.badgeStatus.text = context.getString(R.string.status_open)
                }
                BloodRequest.STATUS_ACCEPTED -> {
                    binding.badgeStatus.setBackgroundResource(R.drawable.bg_badge_accepted)
                    binding.badgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_accepted_text))
                    binding.badgeStatus.text = context.getString(R.string.status_accepted)
                }
                BloodRequest.STATUS_FULFILLED -> {
                    binding.badgeStatus.setBackgroundResource(R.drawable.bg_badge_fulfilled)
                    binding.badgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_fulfilled_text))
                    binding.badgeStatus.text = context.getString(R.string.status_fulfilled)
                }
                BloodRequest.STATUS_CANCELLED -> {
                    binding.badgeStatus.setBackgroundResource(R.drawable.bg_badge_cancelled)
                    binding.badgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_cancelled_text))
                    binding.badgeStatus.text = context.getString(R.string.status_cancelled)
                }
            }

            // Blood Group & Details
            binding.tvItemBloodGroup.text = request.bloodGroup
            binding.tvItemHospital.text = request.hospital
            binding.tvItemCityUnits.text = "${request.city} • ${request.unitsNeeded} unit(s)"
            val dateLabel = if (request.neededByDateFormatted.isNotBlank()) {
                request.neededByDateFormatted
            } else {
                "ASAP"
            }
            binding.tvItemNeededBy.text = "Needed by: $dateLabel"

            // 30-Day Privacy Rule & Donor Contact Logic
            when (request.status) {
                BloodRequest.STATUS_ACCEPTED -> {
                    val donorName = request.donorName ?: "A donor"
                    val phone = request.donorPhone.orEmpty()
                    binding.tvDonorAssignedInfo.text = "Accepted by donor: $donorName ($phone)"
                    binding.btnCallDonor.visibility = if (phone.isNotBlank()) View.VISIBLE else View.GONE
                    binding.btnCallDonor.setOnClickListener {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(dialIntent)
                    }
                    binding.tvPatientPrivacyNotice.visibility = View.GONE
                }
                BloodRequest.STATUS_OPEN -> {
                    binding.tvDonorAssignedInfo.text = "Waiting for a matching donor to accept..."
                    binding.btnCallDonor.visibility = View.GONE
                    binding.tvPatientPrivacyNotice.visibility = View.GONE
                }
                BloodRequest.STATUS_FULFILLED, BloodRequest.STATUS_CANCELLED -> {
                    if (request.donorUid != null) {
                        val isContactVisible = PrivacyRuleHelper.isContactVisible(request.completedAt)
                        if (isContactVisible) {
                            val donorName = request.donorName ?: "Donor"
                            val phone = request.donorPhone.orEmpty()
                            binding.tvDonorAssignedInfo.text = "Donor: $donorName ($phone)"
                            binding.btnCallDonor.visibility = if (phone.isNotBlank()) View.VISIBLE else View.GONE
                            binding.btnCallDonor.setOnClickListener {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(dialIntent)
                            }
                            val daysLeft = PrivacyRuleHelper.getDaysRemaining(request.completedAt)
                            binding.tvPatientPrivacyNotice.text = "🔒 Donor contact visible for $daysLeft more day(s) (30-day privacy rule)"
                            binding.tvPatientPrivacyNotice.visibility = View.VISIBLE
                        } else {
                            // After 30 days: only basic record stays, donor contact is masked
                            binding.tvDonorAssignedInfo.text = "Donor: [Hidden - Privacy Protected]"
                            binding.btnCallDonor.visibility = View.GONE
                            binding.tvPatientPrivacyNotice.text = "🔒 Donor contact details expired after 30 days"
                            binding.tvPatientPrivacyNotice.visibility = View.VISIBLE
                        }
                    } else {
                        val statusDesc = if (request.status == BloodRequest.STATUS_FULFILLED) "Fulfilled" else "Cancelled"
                        binding.tvDonorAssignedInfo.text = "Request was $statusDesc without an assigned donor."
                        binding.btnCallDonor.visibility = View.GONE
                        binding.tvPatientPrivacyNotice.visibility = View.GONE
                    }
                }
            }

            // Action Buttons (Only for active requests: Open or Accepted)
            if (request.status == BloodRequest.STATUS_OPEN || request.status == BloodRequest.STATUS_ACCEPTED) {
                binding.layoutActionButtons.visibility = View.VISIBLE
                binding.btnItemCancel.setOnClickListener { onCancelClick(request) }
                binding.btnItemFulfill.setOnClickListener { onFulfillClick(request) }
            } else {
                binding.layoutActionButtons.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RequestViewHolder {
        val binding = ItemPatientRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RequestViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RequestViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<BloodRequest>() {
        override fun areItemsTheSame(oldItem: BloodRequest, newItem: BloodRequest): Boolean {
            return oldItem.requestId == newItem.requestId
        }

        override fun areContentsTheSame(oldItem: BloodRequest, newItem: BloodRequest): Boolean {
            return oldItem == newItem
        }
    }
}
