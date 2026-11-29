package com.example.app_donation_blood.ui.bloodbanks

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.R
import com.example.app_donation_blood.databinding.ItemBloodBankBinding

class BloodBankAdapter(
    private val onBankClicked: (BloodBankItem) -> Unit,
    private val onCallClicked: (BloodBankItem) -> Unit,
    private val onDirectionsClicked: (BloodBankItem) -> Unit
) : ListAdapter<BloodBankItem, BloodBankAdapter.BloodBankViewHolder>(DiffCallback) {

    private var selectedId: String? = null

    fun setSelectedId(id: String?) {
        selectedId = id
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BloodBankViewHolder {
        val binding = ItemBloodBankBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return BloodBankViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BloodBankViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class BloodBankViewHolder(
        private val binding: ItemBloodBankBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: BloodBankItem) {
            val bank = item.bank
            binding.tvBankName.text = bank.name
            binding.tvBankAddress.text = "${bank.address}, ${bank.city}"
            binding.tvBankHours.text = bank.operatingHours

            if (item.distanceFormatted.isNotBlank()) {
                binding.tvBankDistance.text = item.distanceFormatted
                binding.tvBankDistance.visibility = View.VISIBLE
            } else {
                binding.tvBankDistance.visibility = View.GONE
            }

            binding.ivVerifiedBadge.visibility = if (bank.isVerified) View.VISIBLE else View.GONE

            if (bank.availableBloodGroups.isNotEmpty()) {
                binding.tvAvailableGroups.text = "In Stock: ${bank.availableBloodGroups.joinToString(", ")}"
                binding.tvAvailableGroups.visibility = View.VISIBLE
            } else {
                binding.tvAvailableGroups.visibility = View.GONE
            }

            // Highlight selected item
            val isSelected = bank.id == selectedId
            binding.cardBloodBankItem.strokeWidth = if (isSelected) 4 else 1
            binding.cardBloodBankItem.strokeColor = if (isSelected) {
                binding.root.context.getColor(R.color.patient_primary)
            } else {
                binding.root.context.getColor(R.color.card_border)
            }

            binding.root.setOnClickListener {
                onBankClicked(item)
            }

            binding.btnCallBank.setOnClickListener {
                onCallClicked(item)
            }

            binding.btnDirections.setOnClickListener {
                onDirectionsClicked(item)
            }
        }
    }

    companion object DiffCallback : DiffUtil.ItemCallback<BloodBankItem>() {
        override fun areItemsTheSame(oldItem: BloodBankItem, newItem: BloodBankItem): Boolean {
            return oldItem.bank.id == newItem.bank.id
        }

        override fun areContentsTheSame(oldItem: BloodBankItem, newItem: BloodBankItem): Boolean {
            return oldItem == newItem
        }
    }
}

