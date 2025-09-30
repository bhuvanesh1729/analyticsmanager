package com.bhuvanesh.task.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AnalyticsPayload(
    @Json(name = "event_name")
    val eventName: String,

    @Json(name = "timestamp")
    val timestamp: Long,

    @Json(name = "payload")
    val payload: String
)
