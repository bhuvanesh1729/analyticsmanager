package com.bhuvanesh.task

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.bhuvanesh.task.data.remote.worker.AnalyticsWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MyApplication: Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory


    override val workManagerConfiguration: Configuration by lazy {
        Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
    }


    override fun onCreate() {
        super.onCreate()
        triggerWorkerIfNotRunning()
    }

    private fun triggerWorkerIfNotRunning() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val uploadRequest = OneTimeWorkRequestBuilder<AnalyticsWorker>()
            .setConstraints(constraints)
            .build()

        // KEEP policy: If work is already scheduled or running, this does nothing.
        // This is perfect for preventing multiple chains from starting.
        WorkManager.getInstance(this).enqueueUniqueWork(
            AnalyticsWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            uploadRequest
        )
    }


}