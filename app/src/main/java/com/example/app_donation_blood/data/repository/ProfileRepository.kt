package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.DonorProfile
import com.example.app_donation_blood.data.model.PatientProfile
import com.example.app_donation_blood.data.model.UserAccount
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class ProfileRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    suspend fun saveDonorProfile(profile: DonorProfile): Result<Unit> {
        return try {
            val donorRef = database.reference.child("donors").child(profile.uid)
            val userFlagRef = database.reference.child("users").child(profile.uid).child("hasDonorProfile")

            donorRef.setValue(profile.toMap()).await()
            userFlagRef.setValue(true).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun savePatientProfile(profile: PatientProfile): Result<Unit> {
        return try {
            val patientRef = database.reference.child("patients").child(profile.uid)
            val userFlagRef = database.reference.child("users").child(profile.uid).child("hasPatientProfile")

            patientRef.setValue(profile.toMap()).await()
            userFlagRef.setValue(true).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getDonorProfile(uid: String): Result<DonorProfile?> {
        return try {
            val snapshot = database.reference.child("donors").child(uid).get().await()
            val profile = snapshot.getValue(DonorProfile::class.java)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getPatientProfile(uid: String): Result<PatientProfile?> {
        return try {
            val snapshot = database.reference.child("patients").child(uid).get().await()
            val profile = snapshot.getValue(PatientProfile::class.java)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDonorAvailability(uid: String, isAvailable: Boolean): Result<Unit> {
        return try {
            database.reference.child("donors").child(uid).child("isAvailable").setValue(isAvailable).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserAccount(uid: String): Result<UserAccount?> {
        return try {
            val snapshot = database.reference.child("users").child(uid).get().await()
            val account = snapshot.getValue(UserAccount::class.java)
            Result.success(account)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

