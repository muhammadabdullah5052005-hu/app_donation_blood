package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.UserAccount
import com.example.app_donation_blood.data.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    suspend fun signUp(email: String, pass: String): Result<FirebaseUser> {
        return try {
            val authResult = auth.createUserWithEmailAndPassword(email.trim(), pass).await()
            val user = authResult.user ?: throw Exception("Failed to create account")

            // Initialize user profile record in database under users/{uid}
            val userAccount = UserAccount(
                uid = user.uid,
                email = email.trim(),
                createdAt = System.currentTimeMillis(),
                isBlocked = false,
                isAdmin = false,
                hasDonorProfile = false,
                hasPatientProfile = false
            )
            database.reference.child("users").child(user.uid).setValue(userAccount.toMap()).await()

            // Send initial email verification
            try {
                user.sendEmailVerification().await()
            } catch (_: Exception) {
                // Email verification sending can be retried if throttled
            }

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun signIn(email: String, pass: String): Result<FirebaseUser> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), pass).await()
            val user = authResult.user ?: throw Exception("Authentication failed")

            // Check if user is suspended in the database
            val snapshot = database.reference.child("users").child(user.uid).get().await()
            val isBlocked = snapshot.child("isBlocked").getValue(Boolean::class.java) ?: false

            if (isBlocked) {
                auth.signOut()
                return Result.failure(Exception("Your account has been suspended"))
            }

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        return try {
            val snapshot = database.reference.child("users").child(uid).child("isAdmin").get().await()
            snapshot.getValue(Boolean::class.java) ?: false
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkHasProfile(uid: String, role: UserRole): Boolean {
        return try {
            val path = when (role) {
                UserRole.DONOR -> "donors"
                UserRole.PATIENT -> "patients"
                UserRole.ADMIN -> "users"
            }
            val snapshot = database.reference.child(path).child(uid).get().await()
            snapshot.exists()
        } catch (_: Exception) {
            false
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendVerificationEmail(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: throw Exception("No user is currently signed in")
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reloadUserAndCheckEmailVerified(): Boolean {
        val user = auth.currentUser ?: return false
        user.reload().await()
        return user.isEmailVerified
    }

    fun signOut() {
        auth.signOut()
    }
}

