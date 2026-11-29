package com.example.app_donation_blood.ui.donor

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.app_donation_blood.R
import com.example.app_donation_blood.databinding.FragmentDonorContainerBinding

class DonorContainerFragment : Fragment() {

    private var _binding: FragmentDonorContainerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDonorContainerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Show Home tab by default
        if (savedInstanceState == null) {
            switchChildFragment(DonorHomeFragment())
        }

        binding.donorBottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_donor_home -> {
                    switchChildFragment(DonorHomeFragment())
                    true
                }
                R.id.nav_donor_requests -> {
                    switchChildFragment(DonorRequestsFragment())
                    true
                }
                R.id.nav_donor_history -> {
                    switchChildFragment(DonorHistoryFragment())
                    true
                }
                R.id.nav_donor_profile -> {
                    switchChildFragment(DonorProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    fun selectTab(tabId: Int) {
        binding.donorBottomNav.selectedItemId = tabId
    }

    private fun switchChildFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.anim_fade_in, 0)
            .replace(R.id.donorContentContainer, fragment)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

