package com.example.app_donation_blood.ui.donor

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.data.model.DonationRecord
import com.example.app_donation_blood.databinding.ItemLoggedDonationBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LoggedDonationAdapter :
    ListAdapter<DonationRecord, LoggedDonationAdapter.DonationViewHolder>(DiffCallback) {

    inner class DonationViewHolder(private val binding: ItemLoggedDonationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(record: DonationRecord) {
            binding.tvLoggedUnitsBadge.text = "${record.unitsDonated} UNIT(S)"
            binding.tvLoggedHospital.text = record.hospital

            val dateStr = if (record.donationDateFormatted.isNotBlank()) {
                record.donationDateFormatted
            } else {
                val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                sdf.format(Date(record.donationDate))
            }
            binding.tvLoggedCityDate.text = "${record.city} • $dateStr"

            if (record.notes.isNotBlank()) {
                binding.tvLoggedNotes.text = record.notes
                binding.tvLoggedNotes.visibility = View.VISIBLE
            } else {
                binding.tvLoggedNotes.visibility = View.GONE
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DonationViewHolder {
        val binding = ItemLoggedDonationBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DonationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DonationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<DonationRecord>() {
        override fun areItemsTheSame(oldItem: DonationRecord, newItem: DonationRecord): Boolean {
            return oldItem.donationId == newItem.donationId
        }

        override fun areContentsTheSame(oldItem: DonationRecord, newItem: DonationRecord): Boolean {
            return oldItem == newItem
        }
    }
}

