package com.example.app_donation_blood.data.model

data class UserAccount(
    val uid: String = "",
    val email: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isBlocked: Boolean = false,
    val isAdmin: Boolean = false,
    val hasDonorProfile: Boolean = false,
    val hasPatientProfile: Boolean = false
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "email" to email,
            "createdAt" to createdAt,
            "isBlocked" to isBlocked,
            "isAdmin" to isAdmin,
            "hasDonorProfile" to hasDonorProfile,
            "hasPatientProfile" to hasPatientProfile
        )
    }
}

