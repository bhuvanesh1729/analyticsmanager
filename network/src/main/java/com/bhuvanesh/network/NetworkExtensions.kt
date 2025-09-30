package com.bhuvanesh.network

import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import retrofit2.Call
import retrofit2.Callback
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.math.pow

sealed class ApiResult<T : Any> {
    class Success<T: Any>(val data: T) : ApiResult<T>()
    class Error<T: Any>(val code: Int, val message: String?) : ApiResult<T>()
    class Exception<T: Any>(val e: Throwable) : ApiResult<T>()

    object Loading: ApiResult<Unit>()
}

/**
 * An improved extension function on Retrofit's Call<T> that properly
 * integrates with coroutine cancellation.
 *
 * It uses suspendCancellableCoroutine to bridge the callback-based 'enqueue'
 * method with the suspend/resume mechanism of coroutines.
 */
private suspend fun <T : Any> Call<T>.awaitResult(): ApiResult<T> {
    // This is the core of the solution.
    return suspendCancellableCoroutine { continuation ->

        // This block is key. If the coroutine is cancelled,
        // it triggers Retrofit's own cancel method on the Call object.
        continuation.invokeOnCancellation {
            // 'this' refers to the Call<T> object.
            cancel()
        }

        // We use enqueue for its asynchronous nature, which fits perfectly
        // with the suspend/resume model of coroutines.
        enqueue(object : Callback<T> {

            // This is called when the HTTP response is received.
            override fun onResponse(call: Call<T>, response: Response<T>) {

                if (response.isSuccessful) {
                    val body = response.body()
                    if (body != null) {
                        continuation.resume(ApiResult.Success(body))
                    } else {
                        val e = NullPointerException("Response body is null")
                        continuation.resume(ApiResult.Exception(e))
                    }
                } else {
                    val errorBody = response.errorBody()?.string()
                    continuation.resume(ApiResult.Error(code = response.code(), message = errorBody))
                }
            }

            // This is called when a network exception occurs or the request is cancelled.
            override fun onFailure(call: Call<T>, t: Throwable) {
                // Don't resume if the coroutine was already cancelled.
                if (continuation.isCancelled) return

                continuation.resume(ApiResult.Exception(t))
            }
        })
    }
}



suspend fun <T : Any> Call<T>.awaitWithRetry(
    retries: Int = Int.MAX_VALUE,
    initialDelayMillis: Long = 100
): ApiResult<T> {
    for (attempt in 0 until retries) {
        try {
            // This is a self-contained suspend function that awaits the call's result.
            return awaitResult()
        } catch (e: Exception) {
            // We only retry on network errors (IOException) or server errors (HttpException).
            // Other exceptions like parsing errors should not be retried.
            if (e is IOException || e is HttpException) {
                if (attempt == retries - 1) {
                    // If this was the last attempt, rethrow the exception.
                    throw e
                }

                // Calculate the exponential backoff delay.
                val delayTime = initialDelayMillis * (2.0.pow(attempt)).toLong()
                println("Request failed, attempt #${attempt + 1}. Retrying in ${delayTime}ms...")
                delay(delayTime)

            } else {
                // For any other exception, throw it immediately.
                throw e
            }
        }
    }

    // This line should not be reachable, but as a fallback.
    throw IllegalStateException("Exhausted retries without throwing an exception.")
}
