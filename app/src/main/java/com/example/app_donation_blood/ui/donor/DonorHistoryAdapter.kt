package com.example.app_donation_blood.ui.donor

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
import com.example.app_donation_blood.databinding.ItemDonorHistoryRequestBinding
import com.example.app_donation_blood.utils.PrivacyRuleHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DonorHistoryAdapter(
    private val onCancelCommitment: (BloodRequest) -> Unit,
    private val onCompleteCommitment: (BloodRequest) -> Unit
) : ListAdapter<BloodRequest, DonorHistoryAdapter.DonorHistoryViewHolder>(DiffCallback) {

    inner class DonorHistoryViewHolder(private val binding: ItemDonorHistoryRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(request: BloodRequest) {
            val context = binding.root.context

            // Urgency Badge
            if (request.urgency == BloodRequest.URGENCY_EMERGENCY) {
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_badge_emergency)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.emergency_red))
                binding.badgeUrgency.text = context.getString(R.string.emergency_badge_text)
            } else {
                binding.badgeUrgency.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
                binding.badgeUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
                binding.badgeUrgency.text = request.urgency.uppercase()
            }

            // Status Badge
            when (request.status) {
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
                else -> {
                    binding.badgeStatus.setBackgroundResource(R.drawable.bg_badge_open)
                    binding.badgeStatus.setTextColor(ContextCompat.getColor(context, R.color.status_open_text))
                    binding.badgeStatus.text = request.status
                }
            }

            // Blood Group & Details
            binding.tvItemBloodGroup.text = request.bloodGroup
            binding.tvItemHospital.text = request.hospital
            binding.tvItemCityUnits.text = "${request.city} • ${request.unitsNeeded} unit(s)"

            val dateText = if (request.completedAt != null && request.completedAt > 0L) {
                val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                "Completed: ${dateFormat.format(Date(request.completedAt))}"
            } else if (request.neededByDateFormatted.isNotBlank()) {
                "Needed by: ${request.neededByDateFormatted}"
            } else {
                "Active Request"
            }
            binding.tvItemDate.text = dateText

            // 30-Day Privacy Rule & Patient Contact Handling
            val isFinished = request.status == BloodRequest.STATUS_FULFILLED || request.status == BloodRequest.STATUS_CANCELLED

            if (isFinished) {
                binding.layoutActiveCommitmentActions.visibility = View.GONE
                val isVisible = PrivacyRuleHelper.isContactVisible(request.completedAt)

                if (isVisible) {
                    val patientName = request.patientName.ifBlank { "Patient" }
                    val phone = request.contactPhone
                    binding.tvPatientContactName.text = "Patient: $patientName"
                    binding.tvPatientContactPhone.text = "Phone: $phone"
                    binding.btnCallPatient.visibility = if (phone.isNotBlank()) View.VISIBLE else View.GONE
                    binding.btnCallPatient.setOnClickListener {
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                        context.startActivity(dialIntent)
                    }

                    val daysLeft = PrivacyRuleHelper.getDaysRemaining(request.completedAt)
                    binding.tvPrivacyNotice.text = "🔒 Patient contact visible for $daysLeft more day(s) (30-day privacy rule)"
                    binding.tvPrivacyNotice.visibility = View.VISIBLE
                } else {
                    // Contact expired after 30 days (Privacy Rule)
                    binding.tvPatientContactName.text = "Patient: [Hidden - Privacy Rule]"
                    binding.tvPatientContactPhone.text = "Phone: Expired after 30 days"
                    binding.btnCallPatient.visibility = View.GONE
                    binding.tvPrivacyNotice.text = "🔒 Contact expired after 30 days. Basic medical record retained."
                    binding.tvPrivacyNotice.visibility = View.VISIBLE
                }
            } else {
                // Active Commitment (Donor Accepted)
                val patientName = request.patientName.ifBlank { "Patient in Need" }
                val phone = request.contactPhone
                binding.tvPatientContactName.text = "Patient: $patientName"
                binding.tvPatientContactPhone.text = "Phone: $phone"
                binding.btnCallPatient.visibility = if (phone.isNotBlank()) View.VISIBLE else View.GONE
                binding.btnCallPatient.setOnClickListener {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                    context.startActivity(dialIntent)
                }
                binding.tvPrivacyNotice.visibility = View.GONE
                binding.layoutActiveCommitmentActions.visibility = View.VISIBLE
                binding.btnCancelCommitment.setOnClickListener {
                    onCancelCommitment(request)
                }
                binding.btnCompleteDonation.setOnClickListener {
                    onCompleteCommitment(request)
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonorHistoryViewHolder {
        val binding = ItemDonorHistoryRequestBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DonorHistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonorHistoryViewHolder, position: Int) {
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

