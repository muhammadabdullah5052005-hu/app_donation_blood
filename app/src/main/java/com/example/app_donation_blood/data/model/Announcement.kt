package com.example.app_donation_blood.data.model

data class Announcement(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val urgency: String = URGENCY_NORMAL, // "URGENT", "NORMAL", "INFO"
    val targetCity: String = "All Cities",
    val targetBloodGroup: String = "All",
    val author: String = "Administrator",
    val createdAt: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
) {
    companion object {
        const val URGENCY_URGENT = "URGENT"
        const val URGENCY_NORMAL = "NORMAL"
        const val URGENCY_INFO = "INFO"
    }

    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "title" to title,
            "message" to message,
            "urgency" to urgency,
            "targetCity" to targetCity,
            "targetBloodGroup" to targetBloodGroup,
            "author" to author,
            "createdAt" to createdAt,
            "isActive" to isActive
        )
    }
}

