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
import com.example.app_donation_blood.data.model.Report
import com.example.app_donation_blood.databinding.ItemAdminReportBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdminReportAdapter(
    private val onResolve: (Report) -> Unit,
    private val onActionModerate: (Report) -> Unit,
    private val onDismiss: (Report) -> Unit
) : ListAdapter<Report, AdminReportAdapter.ReportViewHolder>(DiffCallback) {

    inner class ReportViewHolder(private val binding: ItemAdminReportBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

        fun bind(report: Report) {
            val context = binding.root.context

            binding.tvReportReason.text = report.reason.ifBlank { "Suspicious Activity" }
            binding.tvReportTargetSummary.text = "Target ID: ${report.targetId} • ${report.targetSummary}"
            binding.tvReportReporter.text = "Filed by: ${report.reporterName.ifBlank { "Anonymous Reporter" }}"
            binding.tvReportDescription.text = report.description.ifBlank { "No detailed comments provided by reporter." }

            binding.chipReportTargetType.text = report.targetType.uppercase()

            val isPending = (report.status.isBlank() || report.status.equals(Report.STATUS_PENDING, ignoreCase = true))

            if (isPending) {
                binding.tvReportStatusBadge.text = "Pending"
                binding.tvReportStatusBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_open_bg)
                )
                binding.tvReportStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.status_open_text)
                )
                binding.btnReportResolve.visibility = View.VISIBLE
                binding.btnReportActionModerate.visibility = View.VISIBLE
            } else {
                binding.tvReportStatusBadge.text = "Resolved"
                binding.tvReportStatusBadge.backgroundTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(context, R.color.status_fulfilled_bg)
                )
                binding.tvReportStatusBadge.setTextColor(
                    ContextCompat.getColor(context, R.color.status_fulfilled_text)
                )
                binding.btnReportResolve.visibility = View.GONE
                binding.btnReportActionModerate.visibility = View.GONE
            }

            val dateStr = if (report.createdAt > 0) dateFormat.format(Date(report.createdAt)) else "Recently"
            binding.tvReportDate.text = "Reported: $dateStr"

            // Target action button text depending on target type
            if (report.targetType.equals(Report.TARGET_USER, ignoreCase = true)) {
                binding.btnReportActionModerate.text = "Suspend User"
            } else {
                binding.btnReportActionModerate.text = "Delete Request"
            }

            binding.btnReportResolve.setOnClickListener { onResolve(report) }
            binding.btnReportActionModerate.setOnClickListener { onActionModerate(report) }
            binding.btnReportDismiss.setOnClickListener { onDismiss(report) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportViewHolder {
        val binding = ItemAdminReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ReportViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReportViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<Report>() {
            override fun areItemsTheSame(oldItem: Report, newItem: Report): Boolean {
                return oldItem.reportId == newItem.reportId
            }

            override fun areContentsTheSame(oldItem: Report, newItem: Report): Boolean {
                return oldItem == newItem
            }
        }
    }
}

