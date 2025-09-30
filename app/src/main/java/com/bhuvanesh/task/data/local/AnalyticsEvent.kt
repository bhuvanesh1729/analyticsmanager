package com.bhuvanesh.task.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AnalyticsStatus(val value: String) {
    PENDING("PENDING"),    // Waiting to be sent
    IN_FLIGHT("IN_FLIGHT"),  // Currently being sent
    SENT ("SENT")      // Successfully sent
}

@Entity(tableName = "analytics_events")
data class AnalyticsEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val payload: String, // The actual analytics data, likely as a JSON string
    val status: String = AnalyticsStatus.PENDING.value,
    val eventName: String,
    val attemptCount: Int = 0
)