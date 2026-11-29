package com.example.app_donation_blood.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.app_donation_blood.data.model.UserRole

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveActiveRole(role: UserRole) {
        prefs.edit().putString(KEY_ACTIVE_ROLE, role.name).apply()
    }

    fun getActiveRole(): UserRole {
        val roleStr = prefs.getString(KEY_ACTIVE_ROLE, null)
        return if (roleStr != null) {
            UserRole.fromString(roleStr)
        } else {
            UserRole.DONOR
        }
    }

    fun hasSavedRole(): Boolean {
        return prefs.contains(KEY_ACTIVE_ROLE)
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "blood_donation_session_prefs"
        private const val KEY_ACTIVE_ROLE = "key_active_role"
    }
}

