package com.bhuvanesh.task.data.db

import androidx.room.TypeConverter
import com.bhuvanesh.task.data.local.AnalyticsStatus


class Converters {

    @TypeConverter
    fun fromAnalyticsStatus(status: AnalyticsStatus): String {
        return status.name
    }

    @TypeConverter
    fun toAnalyticsStatus(value: String): AnalyticsStatus {
        return AnalyticsStatus.valueOf(value)
    }
}