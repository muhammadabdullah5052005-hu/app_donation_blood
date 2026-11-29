package com.example.app_donation_blood.utils

/**
 * Real-world red blood cell compatibility rules for blood donation.
 * Defines which patient blood types a donor with a given blood group can safely donate to.
 */
object BloodCompatibility {

    private val compatibilityMap: Map<String, List<String>> = mapOf(
        "O-" to listOf("O-", "O+", "A-", "A+", "B-", "B+", "AB-", "AB+"),
        "O+" to listOf("O+", "A+", "B+", "AB+"),
        "A-" to listOf("A-", "A+", "AB-", "AB+"),
        "A+" to listOf("A+", "AB+"),
        "B-" to listOf("B-", "B+", "AB-", "AB+"),
        "B+" to listOf("B+", "AB+"),
        "AB-" to listOf("AB-", "AB+"),
        "AB+" to listOf("AB+")
    )

    fun canDonate(donorBlood: String, patientBlood: String): Boolean {
        val donorKey = donorBlood.trim().uppercase()
        val patientKey = patientBlood.trim().uppercase()
        val compatibleList = compatibilityMap[donorKey] ?: return false
        return compatibleList.contains(patientKey)
    }

    fun getCompatiblePatientTypes(donorBlood: String): List<String> {
        val donorKey = donorBlood.trim().uppercase()
        return compatibilityMap[donorKey] ?: emptyList()
    }

    fun getCompatibilityDescription(donorBlood: String): String {
        return when (donorBlood.trim().uppercase()) {
            "O-" -> "Universal Red Cell Donor (can donate to all blood types)"
            "O+" -> "Can donate to O+, A+, B+, AB+"
            "A-" -> "Can donate to A-, A+, AB-, AB+"
            "A+" -> "Can donate to A+, AB+"
            "B-" -> "Can donate to B-, B+, AB-, AB+"
            "B+" -> "Can donate to B+, AB+"
            "AB-" -> "Can donate to AB-, AB+"
            "AB+" -> "Can donate to AB+ (Universal Recipient)"
            else -> "Compatible matches"
        }
    }
}

