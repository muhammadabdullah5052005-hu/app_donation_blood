package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.PatientProfile
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class RequestRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    private val requestsRef = database.getReference("requests")
    private val patientsRef = database.getReference("patients")
    private val notificationsRef = database.getReference("notifications")

    suspend fun getPatientProfile(uid: String): Result<PatientProfile?> {
        return try {
            val snapshot = patientsRef.child(uid).get().await()
            val profile = snapshot.getValue(PatientProfile::class.java)
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createRequest(request: BloodRequest): Result<String> {
        return try {
            val newRef = requestsRef.push()
            val requestId = newRef.key ?: return Result.failure(Exception("Failed to generate request ID"))
            val finalRequest = request.copy(requestId = requestId)
            newRef.setValue(finalRequest.toMap()).await()
            Result.success(requestId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getPatientRequests(patientUid: String): Flow<List<BloodRequest>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val requestsList = mutableListOf<BloodRequest>()
                for (child in snapshot.children) {
                    val req = parseBloodRequest(child)
                    if (req != null && req.patientUid == patientUid) {
                        requestsList.add(req)
                    }
                }
                requestsList.sortByDescending { it.createdAt }
                trySend(requestsList)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        requestsRef.addValueEventListener(listener)
        awaitClose { requestsRef.removeEventListener(listener) }
    }

    fun getAllOpenRequests(): Flow<List<BloodRequest>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val requestsList = mutableListOf<BloodRequest>()
                for (child in snapshot.children) {
                    val req = parseBloodRequest(child)
                    if (req != null) {
                        // Accept any active open request (case-insensitive and resilient to missing/default status)
                        val status = req.status.trim()
                        val isOpen = status.isBlank() ||
                                status.equals(BloodRequest.STATUS_OPEN, ignoreCase = true) ||
                                (!status.equals(BloodRequest.STATUS_FULFILLED, ignoreCase = true) &&
                                 !status.equals(BloodRequest.STATUS_CANCELLED, ignoreCase = true))
                        if (isOpen) {
                            requestsList.add(req)
                        }
                    }
                }
                requestsList.sortByDescending { it.createdAt }
                trySend(requestsList)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        requestsRef.addValueEventListener(listener)
        awaitClose { requestsRef.removeEventListener(listener) }
    }

    private fun parseBloodRequest(child: DataSnapshot): BloodRequest? {
        return try {
            child.getValue(BloodRequest::class.java)
        } catch (_: Exception) {
            try {
                val map = child.value as? Map<*, *> ?: return null
                val rawStatus = map["status"]?.toString()?.trim().orEmpty()
                BloodRequest(
                    requestId = map["requestId"]?.toString() ?: child.key.orEmpty(),
                    patientUid = map["patientUid"]?.toString().orEmpty(),
                    patientName = map["patientName"]?.toString().orEmpty(),
                    contactPhone = map["contactPhone"]?.toString().orEmpty(),
                    city = map["city"]?.toString().orEmpty(),
                    hospital = map["hospital"]?.toString().orEmpty(),
                    bloodGroup = map["bloodGroup"]?.toString().orEmpty(),
                    unitsNeeded = (map["unitsNeeded"] as? Number)?.toInt() ?: 1,
                    urgency = map["urgency"]?.toString() ?: BloodRequest.URGENCY_NORMAL,
                    neededByDate = (map["neededByDate"] as? Number)?.toLong() ?: 0L,
                    neededByDateFormatted = map["neededByDateFormatted"]?.toString().orEmpty(),
                    additionalNotes = map["additionalNotes"]?.toString().orEmpty(),
                    status = if (rawStatus.isBlank()) BloodRequest.STATUS_OPEN else rawStatus,
                    donorUid = map["donorUid"]?.toString(),
                    donorName = map["donorName"]?.toString(),
                    donorPhone = map["donorPhone"]?.toString(),
                    createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                    completedAt = (map["completedAt"] as? Number)?.toLong(),
                    latitude = (map["latitude"] as? Number)?.toDouble(),
                    longitude = (map["longitude"] as? Number)?.toDouble()
                )
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun acceptRequest(
        request: BloodRequest,
        donorUid: String,
        donorName: String,
        donorPhone: String
    ): Result<Unit> {
        return try {
            val updates = mapOf<String, Any?>(
                "status" to BloodRequest.STATUS_ACCEPTED,
                "donorUid" to donorUid,
                "donorName" to donorName,
                "donorPhone" to donorPhone
            )
            requestsRef.child(request.requestId).updateChildren(updates).await()

            // Create In-App Notification for Patient (Realtime Database: notifications/{patientUid}/{notificationId})
            if (request.patientUid.isNotBlank()) {
                val notifRef = notificationsRef.child(request.patientUid).push()
                val notificationData = mapOf(
                    "notificationId" to (notifRef.key ?: ""),
                    "recipientUid" to request.patientUid,
                    "title" to "Donor Accepted Your Request! 🎉",
                    "message" to "$donorName has accepted your blood request for ${request.bloodGroup} at ${request.hospital}. Phone: $donorPhone",
                    "type" to "DONOR_ACCEPTED",
                    "timestamp" to System.currentTimeMillis(),
                    "isRead" to false,
                    "relatedId" to request.requestId
                )
                notifRef.setValue(notificationData).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelRequest(requestId: String): Result<Unit> {
        return try {
            val reqSnap = requestsRef.child(requestId).get().await()
            val donorUid = reqSnap.child("donorUid").getValue(String::class.java)
            val hospital = reqSnap.child("hospital").getValue(String::class.java) ?: "the hospital"

            val updates = mapOf<String, Any?>(
                "status" to BloodRequest.STATUS_CANCELLED,
                "completedAt" to System.currentTimeMillis()
            )
            requestsRef.child(requestId).updateChildren(updates).await()

            // If a donor was committed, notify them
            if (!donorUid.isNullOrBlank()) {
                val notifRef = notificationsRef.child(donorUid).push()
                val notificationData = mapOf(
                    "notificationId" to (notifRef.key ?: ""),
                    "recipientUid" to donorUid,
                    "title" to "Request Cancelled",
                    "message" to "The blood request at $hospital has been closed by the requester.",
                    "type" to "INFO",
                    "timestamp" to System.currentTimeMillis(),
                    "isRead" to false,
                    "relatedId" to requestId
                )
                notifRef.setValue(notificationData).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fulfillRequest(requestId: String): Result<Unit> {
        return try {
            val reqSnap = requestsRef.child(requestId).get().await()
            val donorUid = reqSnap.child("donorUid").getValue(String::class.java)
            val patientName = reqSnap.child("patientName").getValue(String::class.java) ?: "Patient"
            val bloodGroup = reqSnap.child("bloodGroup").getValue(String::class.java) ?: ""

            val updates = mapOf<String, Any?>(
                "status" to BloodRequest.STATUS_FULFILLED,
                "completedAt" to System.currentTimeMillis()
            )
            requestsRef.child(requestId).updateChildren(updates).await()

            // If a donor was committed, send them a congratulatory notification!
            if (!donorUid.isNullOrBlank()) {
                val notifRef = notificationsRef.child(donorUid).push()
                val notificationData = mapOf(
                    "notificationId" to (notifRef.key ?: ""),
                    "recipientUid" to donorUid,
                    "title" to "Donation Completed! ❤️",
                    "message" to "Your blood donation ($bloodGroup) for $patientName has been marked fulfilled. You helped save a life!",
                    "type" to "REQUEST_FULFILLED",
                    "timestamp" to System.currentTimeMillis(),
                    "isRead" to false,
                    "relatedId" to requestId
                )
                notifRef.setValue(notificationData).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getDonorCommitmentRequests(donorUid: String): Flow<List<BloodRequest>> = callbackFlow {
        val query = requestsRef.orderByChild("donorUid").equalTo(donorUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val requestsList = mutableListOf<BloodRequest>()
                for (child in snapshot.children) {
                    val req = child.getValue(BloodRequest::class.java)
                    if (req != null) {
                        requestsList.add(req)
                    }
                }
                requestsList.sortByDescending { it.completedAt ?: it.createdAt }
                trySend(requestsList)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        query.addValueEventListener(listener)
        awaitClose { query.removeEventListener(listener) }
    }

    suspend fun cancelDonorCommitment(request: BloodRequest): Result<Unit> {
        return try {
            val updates = mapOf<String, Any?>(
                "status" to BloodRequest.STATUS_OPEN,
                "donorUid" to null,
                "donorName" to null,
                "donorPhone" to null
            )
            requestsRef.child(request.requestId).updateChildren(updates).await()

            // Notify patient that request is open again
            if (request.patientUid.isNotBlank()) {
                val notifRef = notificationsRef.child(request.patientUid).push()
                val notificationData = mapOf(
                    "notificationId" to (notifRef.key ?: ""),
                    "recipientUid" to request.patientUid,
                    "title" to "Request Returned to Open Status",
                    "message" to "The assigned donor can no longer fulfill your request for ${request.bloodGroup} at ${request.hospital}. Your request is open again for other donors.",
                    "type" to "COMMITMENT_CANCELLED",
                    "timestamp" to System.currentTimeMillis(),
                    "isRead" to false,
                    "relatedId" to request.requestId
                )
                notifRef.setValue(notificationData).await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
