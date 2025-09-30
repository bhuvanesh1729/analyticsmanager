package com.bhuvanesh.task.data.remote

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
interface ApiService {

    @POST("/p16/analytics")
    suspend fun sendAnalytics(@Body payload: AnalyticsPayload): Call<Unit>
}
