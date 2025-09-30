package com.bhuvanesh.task.data

import com.bhuvanesh.task.data.repository.AnalyticsRepository
import javax.inject.Inject

class AnalyticsManager @Inject constructor(private val repository: AnalyticsRepository) {

    suspend fun logEvent(eventName: String, eventPayload: String) {
        repository.sendAnalytics(eventName, eventPayload)
    }
}