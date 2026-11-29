package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.DonationRecord
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class DonationRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {
    private val donationsRef = database.getReference("donations")
    private val donorsRef = database.getReference("donors")
    private val requestsRef = database.getReference("requests")
    private val notificationsRef = database.getReference("notifications")

    suspend fun logDonation(donation: DonationRecord): Result<String> {
        return try {
            val userDonationsRef = donationsRef.child(donation.donorUid)
            val newRef = userDonationsRef.push()
            val donationId = newRef.key ?: return Result.failure(Exception("Failed to generate donation ID"))

            val finalRecord = donation.copy(donationId = donationId)
            newRef.setValue(finalRecord.toMap()).await()

            // Update donor's lastDonationTimestamp and lock availability for 90-day recovery
            val donorUpdates = mapOf<String, Any>(
                "lastDonationTimestamp" to donation.donationDate,
                "isAvailable" to false
            )
            donorsRef.child(donation.donorUid).updateChildren(donorUpdates).await()

            // If linked to an open/accepted patient request, mark that request as Fulfilled
            if (!donation.requestId.isNullOrBlank()) {
                val requestUpdates = mapOf<String, Any?>(
                    "status" to BloodRequest.STATUS_FULFILLED,
                    "completedAt" to donation.donationDate
                )
                requestsRef.child(donation.requestId).updateChildren(requestUpdates).await()

                // Send real-time notification to patient
                try {
                    val reqSnapshot = requestsRef.child(donation.requestId).get().await()
                    val patientUid = reqSnapshot.child("patientUid").getValue(String::class.java).orEmpty()
                    if (patientUid.isNotBlank()) {
                        val notifMap = mapOf(
                            "notificationId" to (notificationsRef.child(patientUid).push().key ?: ""),
                            "recipientUid" to patientUid,
                            "title" to "Donation Received! ❤️",
                            "message" to "A donor has completed a blood donation (${donation.bloodGroup}, ${donation.unitsDonated} unit(s)) for your request at ${donation.hospital}. Your request is now Fulfilled!",
                            "type" to "STATUS_UPDATE",
                            "requestId" to donation.requestId,
                            "timestamp" to System.currentTimeMillis(),
                            "isRead" to false
                        )
                        val notifId = notifMap["notificationId"] as String
                        if (notifId.isNotBlank()) {
                            notificationsRef.child(patientUid).child(notifId).setValue(notifMap).await()
                        }
                    }
                } catch (_: Exception) { }
            }

            Result.success(donationId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getDonations(donorUid: String): Flow<List<DonationRecord>> = callbackFlow {
        val userDonationsRef = donationsRef.child(donorUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val donationsList = mutableListOf<DonationRecord>()
                for (child in snapshot.children) {
                    val rec = child.getValue(DonationRecord::class.java)
                    if (rec != null) {
                        donationsList.add(rec)
                    }
                }
                donationsList.sortByDescending { it.donationDate }
                trySend(donationsList)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        userDonationsRef.addValueEventListener(listener)
        awaitClose { userDonationsRef.removeEventListener(listener) }
    }
}

