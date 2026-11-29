package com.example.app_donation_blood.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_donation_blood.data.model.BloodBank
import com.example.app_donation_blood.databinding.ItemAdminBloodBankBinding

class AdminBloodBankAdapter(
    private val onEdit: (BloodBank) -> Unit,
    private val onDelete: (BloodBank) -> Unit
) : ListAdapter<BloodBank, AdminBloodBankAdapter.BankViewHolder>(DiffCallback) {

    inner class BankViewHolder(private val binding: ItemAdminBloodBankBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(bank: BloodBank) {
            binding.tvAdminBankName.text = bank.name
            binding.tvAdminBankCityAddress.text = "${bank.address} • ${bank.city}"
            binding.tvAdminBankHours.text = "🕒 ${bank.operatingHours}"
            binding.tvAdminBankPhone.text = "📞 ${bank.phone}"
            binding.tvAdminBankCoords.text = "Lat: ${bank.latitude}, Lon: ${bank.longitude}"

            binding.tvAdminBankVerifiedBadge.visibility = if (bank.isVerified) View.VISIBLE else View.GONE

            binding.btnAdminEditBank.setOnClickListener { onEdit(bank) }
            binding.btnAdminDeleteBank.setOnClickListener { onDelete(bank) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BankViewHolder {
        val binding = ItemAdminBloodBankBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return BankViewHolder(binding)
    }

    override fun onBindViewHolder(holder: BankViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<BloodBank>() {
            override fun areItemsTheSame(oldItem: BloodBank, newItem: BloodBank): Boolean {
                return oldItem.id == newItem.id
            }

            override fun areContentsTheSame(oldItem: BloodBank, newItem: BloodBank): Boolean {
                return oldItem == newItem
            }
        }
    }
}

