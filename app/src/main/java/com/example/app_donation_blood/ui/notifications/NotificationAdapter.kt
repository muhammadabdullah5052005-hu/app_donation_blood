package com.example.app_donation_blood.ui.notifications

import android.content.res.ColorStateList
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.data.model.NotificationItem
import com.example.app_donation_blood.databinding.ItemNotificationBinding

class NotificationAdapter(
    private val onItemClick: (NotificationItem) -> Unit,
    private val onDeleteClick: (NotificationItem) -> Unit
) : ListAdapter<NotificationItem, NotificationAdapter.NotificationViewHolder>(DiffCallback) {

    inner class NotificationViewHolder(private val binding: ItemNotificationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: NotificationItem) {
            val context = binding.root.context

            binding.tvNotifTitle.text = item.title
            binding.tvNotifMessage.text = item.message

            // Relative timestamp
            val now = System.currentTimeMillis()
            val relativeTime = DateUtils.getRelativeTimeSpanString(
                item.timestamp,
                now,
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            )
            binding.tvNotifTime.text = relativeTime

            // Unread state
            if (item.isRead) {
                binding.viewUnreadDot.visibility = View.GONE
                binding.tvNotifTitle.alpha = 0.75f
                binding.tvNotifMessage.alpha = 0.75f
            } else {
                binding.viewUnreadDot.visibility = View.VISIBLE
                binding.tvNotifTitle.alpha = 1.0f
                binding.tvNotifMessage.alpha = 1.0f
            }

            // Icon & Background tint by notification type
            when (item.type) {
                NotificationItem.TYPE_DONOR_ACCEPTED -> {
                    binding.ivNotifIcon.setImageResource(R.drawable.ic_blood_drop)
                    binding.ivNotifIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.donor_primary))
                    binding.layoutNotifIconBg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.donor_ambient_mid))
                }
                NotificationItem.TYPE_REQUEST_FULFILLED -> {
                    binding.ivNotifIcon.setImageResource(R.drawable.ic_check_circle)
                    binding.ivNotifIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_fulfilled_text))
                    binding.layoutNotifIconBg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.status_fulfilled_bg))
                }
                NotificationItem.TYPE_ANNOUNCEMENT -> {
                    binding.ivNotifIcon.setImageResource(R.drawable.ic_announcement)
                    binding.ivNotifIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.admin_primary))
                    binding.layoutNotifIconBg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.admin_ambient_mid))
                }
                NotificationItem.TYPE_COMMITMENT_CANCELLED -> {
                    binding.ivNotifIcon.setImageResource(R.drawable.ic_close)
                    binding.ivNotifIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.emergency_red))
                    binding.layoutNotifIconBg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.emergency_bg))
                }
                else -> {
                    binding.ivNotifIcon.setImageResource(R.drawable.ic_info)
                    binding.ivNotifIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.patient_primary))
                    binding.layoutNotifIconBg.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.patient_ambient_mid))
                }
            }

            binding.root.setOnClickListener { onItemClick(item) }
            binding.btnDeleteNotif.setOnClickListener { onDeleteClick(item) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val binding = ItemNotificationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return NotificationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<NotificationItem>() {
            override fun areItemsTheSame(oldItem: NotificationItem, newItem: NotificationItem): Boolean {
                return oldItem.notificationId == newItem.notificationId
            }

            override fun areContentsTheSame(oldItem: NotificationItem, newItem: NotificationItem): Boolean {
                return oldItem == newItem
            }
        }
    }
}

