package com.example.app_donation_blood.ui.donor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import androidx.core.content.ContextCompat
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.databinding.BottomSheetRequestDetailBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class RequestDetailBottomSheetFragment(
    private val request: BloodRequest,
    private val distanceFormatted: String,
    private val isCompatible: Boolean = true,
    private val donorBloodGroup: String = "",
    private val onAccept: (BloodRequest) -> Unit,
    private val onReport: (BloodRequest) -> Unit
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetRequestDetailBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetRequestDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        bindData()
        setupListeners()
    }

    private fun bindData() {
        val context = requireContext()

        // Urgency
        if (request.urgency == BloodRequest.URGENCY_EMERGENCY) {
            binding.badgeDetailUrgency.setBackgroundResource(R.drawable.bg_badge_emergency)
            binding.badgeDetailUrgency.setTextColor(ContextCompat.getColor(context, R.color.emergency_red))
            binding.badgeDetailUrgency.text = context.getString(R.string.emergency_badge_text)
            val pulse = AnimationUtils.loadAnimation(context, R.anim.anim_pulse)
            binding.badgeDetailUrgency.startAnimation(pulse)
        } else {
            binding.badgeDetailUrgency.clearAnimation()
            binding.badgeDetailUrgency.setBackgroundResource(R.drawable.bg_urgency_chip_normal)
            binding.badgeDetailUrgency.setTextColor(ContextCompat.getColor(context, R.color.text_secondary))
            binding.badgeDetailUrgency.text = request.urgency.uppercase()
        }

        binding.tvDetailBloodGroup.text = request.bloodGroup
        binding.tvDetailUnits.text = "${request.unitsNeeded} Unit(s) Needed"
        binding.tvDetailPatientName.text = "Patient: ${request.patientName.ifBlank { "Patient in Need" }}"
        binding.tvDetailHospital.text = request.hospital

        val locationText = if (distanceFormatted.isNotBlank()) {
            "${request.city} • $distanceFormatted"
        } else {
            request.city
        }
        binding.tvDetailCityDistance.text = locationText

        val dateLabel = if (request.neededByDateFormatted.isNotBlank()) {
            request.neededByDateFormatted
        } else {
            "As soon as possible"
        }
        binding.tvDetailNeededBy.text = "Needed by: $dateLabel"

        if (request.additionalNotes.isNotBlank()) {
            binding.tvDetailNotes.text = "Notes: ${request.additionalNotes}"
            binding.tvDetailNotes.visibility = View.VISIBLE
        } else {
            binding.tvDetailNotes.visibility = View.GONE
        }
    }

    private fun setupListeners() {
        val currentUid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
        if (request.patientUid == currentUid) {
            binding.btnDetailAccept.isEnabled = false
            binding.btnDetailAccept.alpha = 0.5f
            binding.btnDetailAccept.text = "Your Own Request"
        } else if (!isCompatible && donorBloodGroup.isNotBlank()) {
            binding.btnDetailAccept.isEnabled = false
            binding.btnDetailAccept.alpha = 0.5f
            binding.btnDetailAccept.text = "Incompatible with $donorBloodGroup"
        }

        binding.btnDetailAccept.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Confirm Blood Donation")
                .setMessage("Are you sure you want to accept this request? Your contact name and phone number will be shared with the patient so they can coordinate with you.")
                .setPositiveButton("Yes, Accept") { _, _ ->
                    onAccept(request)
                    dismiss()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnDetailDecline.setOnClickListener {
            dismiss()
        }

        binding.btnDetailReport.setOnClickListener {
            dismiss()
            onReport(request)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "RequestDetailBottomSheet"
    }
}

