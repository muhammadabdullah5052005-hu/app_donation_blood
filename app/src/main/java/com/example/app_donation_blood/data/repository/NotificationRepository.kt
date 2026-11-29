package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.NotificationItem
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NotificationRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {

    private val notificationsRef = database.reference.child("notifications")

    fun getNotifications(recipientUid: String): Flow<List<NotificationItem>> = callbackFlow {
        if (recipientUid.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val userNotifRef = notificationsRef.child(recipientUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<NotificationItem>()
                for (child in snapshot.children) {
                    val notif = child.getValue(NotificationItem::class.java)
                    if (notif != null) {
                        val finalNotif = if (notif.notificationId.isBlank()) {
                            notif.copy(notificationId = child.key ?: "")
                        } else {
                            notif
                        }
                        list.add(finalNotif)
                    }
                }
                list.sortByDescending { it.timestamp }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }

        userNotifRef.addValueEventListener(listener)
        awaitClose { userNotifRef.removeEventListener(listener) }
    }

    fun getUnreadCount(recipientUid: String): Flow<Int> {
        return getNotifications(recipientUid).map { list ->
            list.count { !it.isRead }
        }
    }

    suspend fun markAsRead(recipientUid: String, notificationId: String): Result<Unit> {
        return try {
            notificationsRef.child(recipientUid).child(notificationId).child("isRead").setValue(true).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(recipientUid: String): Result<Unit> {
        return try {
            val snapshot = notificationsRef.child(recipientUid).get().await()
            val updates = mutableMapOf<String, Any>()
            for (child in snapshot.children) {
                val key = child.key ?: continue
                updates["$key/isRead"] = true
            }
            if (updates.isNotEmpty()) {
                notificationsRef.child(recipientUid).updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendNotification(notification: NotificationItem): Result<String> {
        return try {
            val userRef = notificationsRef.child(notification.recipientUid)
            val key = if (notification.notificationId.isNotBlank()) notification.notificationId else userRef.push().key ?: System.currentTimeMillis().toString()
            val finalItem = notification.copy(notificationId = key)
            userRef.child(key).setValue(finalItem.toMap()).await()
            Result.success(key)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(recipientUid: String, notificationId: String): Result<Unit> {
        return try {
            notificationsRef.child(recipientUid).child(notificationId).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllNotifications(recipientUid: String): Result<Unit> {
        return try {
            notificationsRef.child(recipientUid).removeValue().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

