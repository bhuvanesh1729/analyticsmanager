package com.bhuvanesh.task.data.remote.worker

import android.content.Context
import android.net.ConnectivityManager
import android.os.BatteryManager
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bhuvanesh.network.ApiResult
import com.bhuvanesh.network.awaitWithRetry
import com.bhuvanesh.task.data.local.AnalyticsEventDao
import com.bhuvanesh.task.data.remote.AnalyticsPayload
import com.bhuvanesh.task.data.remote.ApiService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@HiltWorker
class AnalyticsWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    val apiService: ApiService,
    val eventDao: AnalyticsEventDao,
    val workManager: WorkManager
) : CoroutineWorker(appContext, params) {

    companion object {
        const val UNIQUE_WORK_NAME = "analytics_upload_work"
    }

    override suspend fun doWork(): Result {
        val batchSize = determineAdaptiveBatchSize()

        val markedCount = eventDao.markBatchAsInFlight(batchSize)
        if (markedCount == 0) {
            return Result.success() // Nothing to send, stop the chain.
        }

        val eventsToSend = eventDao.getInFlightEvents()

        // Launch parallel network calls
        val deferredResults = eventsToSend.map { event ->
            withContext(Dispatchers.IO) {
                async {
                    try {
                        val response = apiService.sendAnalytics(
                            AnalyticsPayload(
                                eventName = event.eventName,
                                timestamp = System.currentTimeMillis(),
                                payload = event.payload
                            )
                        ).awaitWithRetry()
                        if (response is ApiResult.Success) {
                            Pair(event, true)
                        } else {
                            Pair(event, false)
                        }
                    } catch (e: Exception) {
                        Pair(event, false)
                    }
                }
            }
        }

        // Process results
        val results = deferredResults.awaitAll()
        results.forEach { (event, wasSuccessful) ->
            if (wasSuccessful) {
                eventDao.deleteEventById(event.id)
            } else {
                eventDao.markEventAsPending(event.id)
            }
        }

        // --- CORE LOGIC CHANGE ---
        // After finishing a batch, check if more events are pending.
        if (eventDao.getPendingEventsCount() > 0) {
            // If yes, schedule the next run in 10 seconds.
            scheduleNextWork()
        }

        return Result.success()
    }

    private fun scheduleNextWork() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // Create a new request for the next batch
        val nextUploadRequest = OneTimeWorkRequestBuilder<AnalyticsWorker>()
            .setInitialDelay(10, TimeUnit.SECONDS) // Delay for the next batch
            .setConstraints(constraints)
            .build()

        // Enqueue it uniquely. REPLACE ensures the 10-second timer is always fresh.
        workManager.enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE, // Ensures only one "next batch" is scheduled
            nextUploadRequest
        )
    }

    private fun determineAdaptiveBatchSize(): Int {
        val batteryManager =
            applicationContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val batteryPct = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val isBatteryLow = batteryPct < 20 // Let's define "low" as < 20%

        if (isBatteryLow) {
            return 5 // Decrease calls when battery is low
        }

        val connectivityManager =
            applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        val isWifi =
            capabilities?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) ?: false

        if (isWifi) {
            // Check device performance (e.g., by RAM)
            val memoryInfo = android.app.ActivityManager.MemoryInfo()
            val activityManager =
                applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            activityManager.getMemoryInfo(memoryInfo)
            val totalRamInGB = memoryInfo.totalMem / (1024 * 1024 * 1024)

            return if (totalRamInGB >= 6) {
                20 // High-performance device on WiFi
            } else {
                15 // Good-performance device on WiFi
            }
        }

        return 10 // Default batch size
    }
}

