package com.example.app_donation_blood.ui.patient

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.app_donation_blood.R
import com.example.app_donation_blood.databinding.FragmentPatientContainerBinding

class PatientContainerFragment : Fragment() {

    private var _binding: FragmentPatientContainerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPatientContainerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Show My Requests / Home tab by default
        if (savedInstanceState == null) {
            switchChildFragment(PatientHomeFragment())
        }

        binding.patientBottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_patient_home -> {
                    switchChildFragment(PatientHomeFragment())
                    true
                }
                R.id.nav_patient_create -> {
                    switchChildFragment(PatientCreateRequestFragment())
                    true
                }
                R.id.nav_patient_profile -> {
                    switchChildFragment(PatientProfileFragment())
                    true
                }
                else -> false
            }
        }
    }

    fun selectTab(tabId: Int) {
        binding.patientBottomNav.selectedItemId = tabId
    }

    private fun switchChildFragment(fragment: Fragment) {
        childFragmentManager.beginTransaction()
            .setCustomAnimations(R.anim.anim_fade_in, 0)
            .replace(R.id.patientContentContainer, fragment)
            .commit()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

