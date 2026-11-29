package com.example.app_donation_blood.data.model

enum class UserRole {
    DONOR,
    PATIENT,
    ADMIN;

    companion object {
        fun fromString(value: String?): UserRole {
            return when (value?.uppercase()) {
                "DONOR" -> DONOR
                "PATIENT" -> PATIENT
                "ADMIN" -> ADMIN
                else -> DONOR
            }
        }
    }
}

