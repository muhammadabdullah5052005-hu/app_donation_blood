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
import com.example.app_donation_blood.data.model.UserAccount
import com.example.app_donation_blood.databinding.ItemAdminUserBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminUserAdapter(
    private val currentAdminUid: String,
    private val onBlockToggle: (UserAccount) -> Unit,
    private val onAdminToggle: (UserAccount) -> Unit
) : ListAdapter<UserAccount, AdminUserAdapter.UserViewHolder>(DiffCallback) {

    inner class UserViewHolder(private val binding: ItemAdminUserBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        fun bind(user: UserAccount) {
            val context = binding.root.context

            // Initial letter
            val letter = if (user.email.isNotBlank()) user.email.first().uppercase() else "U"
            binding.tvUserAvatarLetter.text = letter

            // Email and UID info
            binding.tvUserEmail.text = user.email.ifBlank { "Anonymous / No Email" }
            val formattedDate = if (user.createdAt > 0) dateFormat.format(Date(user.createdAt)) else "Unknown"
            val shortUid = if (user.uid.length > 8) "${user.uid.take(4)}...${user.uid.takeLast(4)}" else user.uid
            binding.tvUserUid.text = "UID: $shortUid • Joined $formattedDate"

            // Status Badge
            if (user.isBlocked) {
                binding.tvUserStatusBadge.text = "Suspended"
                binding.tvUserStatusBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.emergency_bg)
                )
                binding.tvUserStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.emergency_red)
                )
            } else {
                binding.tvUserStatusBadge.text = "Active"
                binding.tvUserStatusBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_fulfilled_bg)
                )
                binding.tvUserStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.status_fulfilled_text)
                )
            }

            // Role chips
            binding.chipRoleDonor.visibility = if (user.hasDonorProfile) View.VISIBLE else View.GONE
            binding.chipRolePatient.visibility = if (user.hasPatientProfile) View.VISIBLE else View.GONE
            binding.chipRoleAdmin.visibility = if (user.isAdmin) View.VISIBLE else View.GONE

            // Block Button styling & state
            if (user.isBlocked) {
                binding.btnToggleBlockUser.text = "Unblock"
                binding.btnToggleBlockUser.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_fulfilled_text)
                )
            } else {
                binding.btnToggleBlockUser.text = "Block"
                binding.btnToggleBlockUser.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.emergency_red)
                )
            }

            // Admin Toggle Button styling & state
            if (user.isAdmin) {
                binding.btnToggleAdminRole.text = "Revoke Admin"
                binding.btnToggleAdminRole.setTextColor(ContextCompat.getColor(context, R.color.emergency_red))
                binding.btnToggleAdminRole.strokeColor = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.emergency_red)
                )
            } else {
                binding.btnToggleAdminRole.text = "Grant Admin"
                binding.btnToggleAdminRole.setTextColor(ContextCompat.getColor(context, R.color.admin_primary))
                binding.btnToggleAdminRole.strokeColor = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.admin_primary)
                )
            }

            // Safety rule: Cannot revoke or block self
            val isSelf = (user.uid == currentAdminUid)
            if (isSelf) {
                binding.btnToggleBlockUser.isEnabled = false
                binding.btnToggleBlockUser.alpha = 0.5f
                binding.btnToggleAdminRole.isEnabled = false
                binding.btnToggleAdminRole.alpha = 0.5f
            } else {
                binding.btnToggleBlockUser.isEnabled = true
                binding.btnToggleBlockUser.alpha = 1.0f
                binding.btnToggleAdminRole.isEnabled = true
                binding.btnToggleAdminRole.alpha = 1.0f

                binding.btnToggleBlockUser.setOnClickListener { onBlockToggle(user) }
                binding.btnToggleAdminRole.setOnClickListener { onAdminToggle(user) }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val binding = ItemAdminUserBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return UserViewHolder(binding)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<UserAccount>() {
            override fun areItemsTheSame(oldItem: UserAccount, newItem: UserAccount): Boolean {
                return oldItem.uid == newItem.uid
            }

            override fun areContentsTheSame(oldItem: UserAccount, newItem: UserAccount): Boolean {
                return oldItem == newItem
            }
        }
    }
}

