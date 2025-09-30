package com.bhuvanesh.task.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.bhuvanesh.task.data.local.AnalyticsEvent
import com.bhuvanesh.task.data.local.AnalyticsEventDao


@Database(entities = [AnalyticsEvent::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun analyticsEventDao(): AnalyticsEventDao
}