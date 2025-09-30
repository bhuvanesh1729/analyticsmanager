package com.bhuvanesh.task.data.repository


import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.bhuvanesh.task.data.local.AnalyticsEvent
import com.bhuvanesh.task.data.local.AnalyticsEventDao
import com.bhuvanesh.task.data.remote.worker.AnalyticsWorker
import javax.inject.Inject

class AnalyticsRepository @Inject constructor(
    private val dao: AnalyticsEventDao,
    private val workManager: WorkManager
) {

    /**
     * Call this for every single analytics event.
     * It just queues the event and ensures the worker is scheduled to run.
     */
    suspend fun sendAnalytics(event: String, payload: String) {
        // Step 1: Add the event to the database queue.
        val event = AnalyticsEvent(eventName = event, payload = payload)
        dao.insert(event)

        // Step 2: Schedule the worker to process the queue.
        triggerWorkerIfNotRunning()
    }

    private fun triggerWorkerIfNotRunning() {
        // This method starts the work chain ONLY if it's not already running or scheduled.
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<AnalyticsWorker>()
            .setConstraints(constraints)
            .build()

        // KEEP policy: If work is already scheduled or running, this does nothing.
        // This is perfect for preventing multiple chains from starting.
        workManager.enqueueUniqueWork(
            AnalyticsWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            uploadRequest
        )
    }
}