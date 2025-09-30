package com.bhuvanesh.task.data

import android.content.Context
import androidx.work.WorkManager
import com.bhuvanesh.task.data.db.AppDatabase
import com.bhuvanesh.task.data.local.AnalyticsEventDao
import com.bhuvanesh.task.data.remote.ApiService
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import javax.inject.Singleton

/**
 * The @Module annotation tells Hilt that this class contains dependency-providing methods.
 *
 * The @InstallIn(SingletonComponent::class) annotation scopes the dependencies provided
 * in this module to the application's lifecycle. This means they will be created only once
 * and shared as a single instance (singleton) across the entire app.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataProvider {

    /**
     * A companion object is used here to house the @Provides functions. This is a common
     * pattern when your module is an 'abstract class' (which is required if it contains
     * any @Binds methods).
     */
    companion object {

        /**
         * The @Provides annotation tells Hilt how to create an instance of a type that you
         * cannot constructor-inject. This is common for classes from external libraries
         * (like Retrofit, OkHttp) or classes that use a Builder pattern.
         *
         * The @Singleton annotation ensures that Hilt creates only one instance of ApiService
         * for the entire application.
         *
         * @param retrofit Hilt knows it needs to provide a Retrofit instance to call this function.
         * You would define how to provide Retrofit in another module (e.g., NetworkModule).
         * @return An instance of ApiService.
         */
        @Provides
        @Singleton
        fun provideApiService(retrofit: Retrofit): ApiService {
            return retrofit.create(ApiService::class.java)
        }

        /**
         * This function provides the Data Access Object (DAO) from your Room database.
         *
         * @param appDatabase Hilt will provide the AppDatabase instance, which should also be
         * defined as a singleton in another module (e.g., DatabaseModule).
         * @return An instance of AnalyticsEventDao.
         */
        @Provides
        @Singleton
        fun provideAnalyticsEventDao(appDatabase: AppDatabase): AnalyticsEventDao {
            return appDatabase.analyticsEventDao()
        }

        /**
         * Provides the system's WorkManager instance for scheduling background tasks.
         *
         * @param context By using the @ApplicationContext annotation, we ask Hilt to provide
         * the application context. This is the recommended approach over using
         * a custom static context holder.
         * @return The singleton instance of WorkManager.
         */
        @Provides
        @Singleton
        fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
            return WorkManager.getInstance(context)
        }
    }

    /**
     * The @Binds annotation is a more efficient way to tell Hilt which implementation to use
     * for a given interface. The function must be abstract.
     *
     * Here, we are telling Hilt that whenever some class asks for an 'AnalyticsManager',
     * it should provide an instance of 'AnalyticsManagerImpl'.
     *
     * @param analyticsManagerImpl The concrete implementation of the interface. Hilt must
     * know how to create this class (e.g., it should have an
     * @Inject constructor).
     * @return The interface that is being provided.
     */
    @Binds
    @Singleton
    abstract fun bindAnalyticsManager(
        analyticsManagerImpl: AnalyticsManager
    ): AnalyticsManager
}
