package com.example.app_donation_blood.ui.admin

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.Announcement
import com.example.app_donation_blood.databinding.ItemAdminAnnouncementBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminAnnouncementAdapter(
    private val onToggleActive: (Announcement) -> Unit,
    private val onDelete: (Announcement) -> Unit
) : ListAdapter<Announcement, AdminAnnouncementAdapter.AnnouncementViewHolder>(DiffCallback) {

    inner class AnnouncementViewHolder(private val binding: ItemAdminAnnouncementBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        fun bind(announcement: Announcement) {
            val context = binding.root.context

            binding.tvAnnouncementTitle.text = announcement.title
            binding.tvAnnouncementMessage.text = announcement.message
            binding.chipAnnouncementCity.text = "City: ${announcement.targetCity}"
            binding.chipAnnouncementBloodGroup.text = "Target: ${announcement.targetBloodGroup}"

            // Urgency badge styling
            when (announcement.urgency) {
                Announcement.URGENCY_URGENT -> {
                    binding.tvAnnouncementUrgencyBadge.text = "URGENT"
                    binding.tvAnnouncementUrgencyBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.emergency_bg)
                    )
                    binding.tvAnnouncementUrgencyBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.emergency_red)
                    )
                }
                Announcement.URGENCY_INFO -> {
                    binding.tvAnnouncementUrgencyBadge.text = "INFO"
                    binding.tvAnnouncementUrgencyBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.patient_ambient_mid)
                    )
                    binding.tvAnnouncementUrgencyBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.patient_primary)
                    )
                }
                else -> {
                    binding.tvAnnouncementUrgencyBadge.text = "NORMAL"
                    binding.tvAnnouncementUrgencyBadge.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(context, R.color.admin_ambient_mid)
                    )
                    binding.tvAnnouncementUrgencyBadge.setTextColor(
                        ContextCompat.getColor(context, R.color.admin_primary)
                    )
                }
            }

            // Status indicator
            if (announcement.isActive) {
                binding.tvAnnouncementStatus.text = "Active"
                binding.tvAnnouncementStatus.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_fulfilled_bg)
                )
                binding.tvAnnouncementStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.status_fulfilled_text)
                )
                binding.btnToggleActiveAnnouncement.text = "Archive"
            } else {
                binding.tvAnnouncementStatus.text = "Archived"
                binding.tvAnnouncementStatus.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.admin_surface_card)
                )
                binding.tvAnnouncementStatus.setTextColor(
                    ContextCompat.getColor(context, R.color.admin_text_secondary)
                )
                binding.btnToggleActiveAnnouncement.text = "Reactivate"
            }

            val dateStr = if (announcement.createdAt > 0) dateFormat.format(Date(announcement.createdAt)) else "Recently"
            binding.tvAnnouncementDate.text = "By ${announcement.author} • $dateStr"

            binding.btnToggleActiveAnnouncement.setOnClickListener { onToggleActive(announcement) }
            binding.btnDeleteAnnouncement.setOnClickListener { onDelete(announcement) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnnouncementViewHolder {
        val binding = ItemAdminAnnouncementBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AnnouncementViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnnouncementViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Announcement>() {
            override fun areItemsTheSame(oldItem: Announcement, newItem: Announcement): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: Announcement, newItem: Announcement): Boolean {
                return oldItem == newItem
            }
        }
    }
}

