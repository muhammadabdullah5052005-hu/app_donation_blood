package com.example.app_donation_blood.ui.notifications

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.app_donation_blood.data.model.NotificationItem
import com.example.app_donation_blood.data.repository.NotificationRepository
import com.example.app_donation_blood.databinding.FragmentNotificationsBottomSheetBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class NotificationsBottomSheetFragment : BottomSheetDialogFragment() {

    private var _binding: FragmentNotificationsBottomSheetBinding? = null
    private val binding get() = _binding!!

    private val repository = NotificationRepository()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var adapter: NotificationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNotificationsBottomSheetBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val currentUid = auth.currentUser?.uid ?: ""
        if (currentUid.isBlank()) {
            Toast.makeText(requireContext(), "Please sign in to view notifications", Toast.LENGTH_SHORT).show()
            dismiss()
            return
        }

        setupRecyclerView(currentUid)
        setupListeners(currentUid)
        observeNotifications(currentUid)
    }

    private fun setupRecyclerView(currentUid: String) {
        adapter = NotificationAdapter(
            onItemClick = { item ->
                if (!item.isRead) {
                    lifecycleScope.launch {
                        repository.markAsRead(currentUid, item.notificationId)
                    }
                }
            },
            onDeleteClick = { item ->
                lifecycleScope.launch {
                    repository.deleteNotification(currentUid, item.notificationId)
                }
            }
        )
        binding.rvNotifications.layoutManager = LinearLayoutManager(requireContext())
        binding.rvNotifications.adapter = adapter
    }

    private fun setupListeners(currentUid: String) {
        binding.btnMarkAllRead.setOnClickListener {
            lifecycleScope.launch {
                repository.markAllAsRead(currentUid)
            }
        }

        binding.btnClearAll.setOnClickListener {
            lifecycleScope.launch {
                repository.clearAllNotifications(currentUid)
            }
        }
    }

    private fun observeNotifications(currentUid: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                repository.getNotifications(currentUid).collect { notifications ->
                    binding.progressBarNotifications.visibility = View.GONE
                    adapter.submitList(notifications)

                    val unreadCount = notifications.count { !it.isRead }
                    if (unreadCount > 0) {
                        binding.tvUnreadBadge.visibility = View.VISIBLE
                        binding.tvUnreadBadge.text = "$unreadCount New"
                    } else {
                        binding.tvUnreadBadge.visibility = View.GONE
                    }

                    if (notifications.isEmpty()) {
                        binding.layoutEmptyNotifications.visibility = View.VISIBLE
                        binding.rvNotifications.visibility = View.GONE
                        binding.btnMarkAllRead.visibility = View.GONE
                        binding.btnClearAll.visibility = View.GONE
                    } else {
                        binding.layoutEmptyNotifications.visibility = View.GONE
                        binding.rvNotifications.visibility = View.VISIBLE
                        binding.btnMarkAllRead.visibility = View.VISIBLE
                        binding.btnClearAll.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "NotificationsBottomSheet"

        fun newInstance(): NotificationsBottomSheetFragment {
            return NotificationsBottomSheetFragment()
        }
    }
}

