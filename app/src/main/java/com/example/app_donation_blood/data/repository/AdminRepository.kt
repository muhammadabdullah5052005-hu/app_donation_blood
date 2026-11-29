package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.Announcement
import com.example.app_donation_blood.data.model.BloodRequest
import com.example.app_donation_blood.data.model.Report
import com.example.app_donation_blood.data.model.UserAccount
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class AdminDashboardStats(
    val totalUsers: Int = 0,
    val activeDonors: Int = 0,
    val pendingRequests: Int = 0,
    val fulfilledRequests: Int = 0,
    val flaggedReports: Int = 0,
    val totalBloodBanks: Int = 0,
    val blockedUsers: Int = 0,
    val lastSyncTime: Long = System.currentTimeMillis()
)

class AdminRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    private val usersRef = database.reference.child("users")
    private val donorsRef = database.reference.child("donors")
    private val requestsRef = database.reference.child("requests")
    private val reportsRef = database.reference.child("reports")
    private val bloodBanksRef = database.reference.child("blood_banks")
    private val announcementsRef = database.reference.child("announcements")

    suspend fun verifyAdmin(uid: String): Boolean {
        return try {
            val snapshot = usersRef.child(uid).child("isAdmin").get().await()
            snapshot.getValue(Boolean::class.java) ?: false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Observes real-time metrics across all core database collections.
     */
    fun getDashboardStats(): Flow<AdminDashboardStats> = callbackFlow {
        var currentStats = AdminDashboardStats()

        val usersListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var total = 0
                var blocked = 0
                for (child in snapshot.children) {
                    total++
                    val isBlocked = child.child("isBlocked").getValue(Boolean::class.java) ?: false
                    if (isBlocked) blocked++
                }
                currentStats = currentStats.copy(
                    totalUsers = total,
                    blockedUsers = blocked,
                    lastSyncTime = System.currentTimeMillis()
                )
                trySend(currentStats)
            }
            override fun onCancelled(error: DatabaseError) {}
        }

        val donorsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var activeCount = 0
                for (child in snapshot.children) {
                    val isAvail = child.child("isAvailable").getValue(Boolean::class.java) ?: false
                    if (isAvail) activeCount++
                }
                currentStats = currentStats.copy(
                    activeDonors = activeCount,
                    lastSyncTime = System.currentTimeMillis()
                )
                trySend(currentStats)
            }
            override fun onCancelled(error: DatabaseError) {}
        }

        val requestsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var pendingCount = 0
                var fulfilledCount = 0
                for (child in snapshot.children) {
                    val status = child.child("status").getValue(String::class.java) ?: ""
                    when (status) {
                        BloodRequest.STATUS_OPEN -> pendingCount++
                        BloodRequest.STATUS_FULFILLED -> fulfilledCount++
                    }
                }
                currentStats = currentStats.copy(
                    pendingRequests = pendingCount,
                    fulfilledRequests = fulfilledCount,
                    lastSyncTime = System.currentTimeMillis()
                )
                trySend(currentStats)
            }
            override fun onCancelled(error: DatabaseError) {}
        }

        val reportsListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var pendingReports = 0
                for (child in snapshot.children) {
                    val status = child.child("status").getValue(String::class.java) ?: ""
                    if (status.isEmpty() || status == Report.STATUS_PENDING) {
                        pendingReports++
                    }
                }
                currentStats = currentStats.copy(
                    flaggedReports = pendingReports,
                    lastSyncTime = System.currentTimeMillis()
                )
                trySend(currentStats)
            }
            override fun onCancelled(error: DatabaseError) {}
        }

        val bloodBanksListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val count = snapshot.childrenCount.toInt()
                currentStats = currentStats.copy(
                    totalBloodBanks = count,
                    lastSyncTime = System.currentTimeMillis()
                )
                trySend(currentStats)
            }
            override fun onCancelled(error: DatabaseError) {}
        }

        usersRef.addValueEventListener(usersListener)
        donorsRef.addValueEventListener(donorsListener)
        requestsRef.addValueEventListener(requestsListener)
        reportsRef.addValueEventListener(reportsListener)
        bloodBanksRef.addValueEventListener(bloodBanksListener)

        awaitClose {
            usersRef.removeEventListener(usersListener)
            donorsRef.removeEventListener(donorsListener)
            requestsRef.removeEventListener(requestsListener)
            reportsRef.removeEventListener(reportsListener)
            bloodBanksRef.removeEventListener(bloodBanksListener)
        }
    }

    // ==========================================
    // 1. USER MANAGEMENT (Block/Unblock, Roles)
    // ==========================================

    fun getAllUsers(): Flow<List<UserAccount>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = mutableListOf<UserAccount>()
                for (child in snapshot.children) {
                    val user = child.getValue(UserAccount::class.java)
                    if (user != null) {
                        val finalUser = if (user.uid.isBlank()) user.copy(uid = child.key ?: "") else user
                        users.add(finalUser)
                    }
                }
                users.sortByDescending { it.createdAt }
                trySend(users)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        usersRef.addValueEventListener(listener)
        awaitClose { usersRef.removeEventListener(listener) }
    }

    suspend fun setUserBlocked(uid: String, isBlocked: Boolean): Result<Unit> {
        return try {
            usersRef.child(uid).child("isBlocked").setValue(isBlocked).await()
            // If user is a donor, also pause availability when blocked
            if (isBlocked) {
                donorsRef.child(uid).child("isAvailable").setValue(false).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setUserAdmin(uid: String, isAdmin: Boolean): Result<Unit> {
        return try {
            usersRef.child(uid).child("isAdmin").setValue(isAdmin).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // 2. REQUESTS MANAGEMENT (Oversight/Status/Delete)
    // ==========================================

    fun getAllRequests(): Flow<List<BloodRequest>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<BloodRequest>()
                for (child in snapshot.children) {
                    val req = child.getValue(BloodRequest::class.java)
                    if (req != null) {
                        val finalReq = if (req.requestId.isBlank()) req.copy(requestId = child.key ?: "") else req
                        list.add(finalReq)
                    }
                }
                list.sortByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        requestsRef.addValueEventListener(listener)
        awaitClose { requestsRef.removeEventListener(listener) }
    }

    suspend fun updateRequestStatus(requestId: String, status: String): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any>("status" to status)
            if (status == BloodRequest.STATUS_FULFILLED) {
                updates["completedAt"] = System.currentTimeMillis()
            }
            requestsRef.child(requestId).updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteRequest(requestId: String): Result<Unit> {
        return try {
            requestsRef.child(requestId).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // 3. REPORTS MODERATION
    // ==========================================

    fun getAllReports(): Flow<List<Report>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Report>()
                for (child in snapshot.children) {
                    val report = child.getValue(Report::class.java)
                    if (report != null) {
                        val finalReport = if (report.reportId.isBlank()) report.copy(reportId = child.key ?: "") else report
                        list.add(finalReport)
                    }
                }
                list.sortByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        reportsRef.addValueEventListener(listener)
        awaitClose { reportsRef.removeEventListener(listener) }
    }

    suspend fun resolveReport(reportId: String, status: String = Report.STATUS_RESOLVED): Result<Unit> {
        return try {
            val updates = mapOf<String, Any>(
                "status" to status,
                "resolvedAt" to System.currentTimeMillis()
            )
            reportsRef.child(reportId).updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dismissReport(reportId: String): Result<Unit> {
        return try {
            reportsRef.child(reportId).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ==========================================
    // 4. PUBLIC ANNOUNCEMENTS
    // ==========================================

    fun getAllAnnouncements(): Flow<List<Announcement>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Announcement>()
                for (child in snapshot.children) {
                    val announcement = child.getValue(Announcement::class.java)
                    if (announcement != null) {
                        val finalA = if (announcement.id.isBlank()) announcement.copy(id = child.key ?: "") else announcement
                        list.add(finalA)
                    }
                }
                list.sortByDescending { it.createdAt }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        announcementsRef.addValueEventListener(listener)
        awaitClose { announcementsRef.removeEventListener(listener) }
    }

    suspend fun createAnnouncement(announcement: Announcement): Result<String> {
        return try {
            val key = if (announcement.id.isNotBlank()) announcement.id else announcementsRef.push().key ?: System.currentTimeMillis().toString()
            val finalA = announcement.copy(id = key)
            announcementsRef.child(key).setValue(finalA.toMap()).await()
            Result.success(key)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleAnnouncementActive(id: String, isActive: Boolean): Result<Unit> {
        return try {
            announcementsRef.child(id).child("isActive").setValue(isActive).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAnnouncement(id: String): Result<Unit> {
        return try {
            announcementsRef.child(id).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
