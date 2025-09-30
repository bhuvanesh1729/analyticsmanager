package com.bhuvanesh.task.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface AnalyticsEventDao {

    @Insert
    suspend fun insert(event: AnalyticsEvent)

    // Get a batch of PENDING events and mark them as IN_FLIGHT atomically
    @Query("""
        UPDATE analytics_events 
        SET status = 'IN_FLIGHT' 
        WHERE id IN (
            SELECT id FROM analytics_events 
            WHERE status = 'PENDING' 
            ORDER BY id ASC 
            LIMIT :batchSize
        )
    """)
    suspend fun markBatchAsInFlight(batchSize: Int): Int // Returns number of rows affected

    // After marking them, retrieve the same IN_FLIGHT events to send them
    @Query("SELECT * FROM analytics_events WHERE status = 'IN_FLIGHT'")
    suspend fun getInFlightEvents(): List<AnalyticsEvent>

    @Query("DELETE FROM analytics_events WHERE id = :id")
    suspend fun deleteEventById(id: Long)

    // If an event fails, reset its status to PENDING
    @Query("UPDATE analytics_events SET status = 'PENDING', attemptCount = attemptCount + 1 WHERE id = :id")
    suspend fun markEventAsPending(id: Long)

    @Query("DELETE FROM analytics_events WHERE status = 'SENT'")
    suspend fun clearSentEvents()

    @Query("SELECT COUNT(id) FROM analytics_events WHERE status = 'PENDING'")
    suspend fun getPendingEventsCount(): Int
}