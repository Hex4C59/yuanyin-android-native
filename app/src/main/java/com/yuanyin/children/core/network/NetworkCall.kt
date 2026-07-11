package com.yuanyin.children.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

suspend fun <T> networkCall(block: suspend () -> T): NetworkResult<T> = try {
    NetworkResult.Success(block())
} catch (error: CancellationException) {
    throw error
} catch (error: SocketTimeoutException) {
    NetworkResult.Failure(AppError.Timeout)
} catch (error: UnknownHostException) {
    NetworkResult.Failure(AppError.Offline)
} catch (error: ConnectException) {
    NetworkResult.Failure(AppError.Offline)
} catch (error: HttpException) {
    NetworkResult.Failure(AppError.Http(error.code()))
} catch (error: SerializationException) {
    NetworkResult.Failure(AppError.InvalidResponse)
} catch (error: IOException) {
    NetworkResult.Failure(AppError.Offline)
} catch (error: Exception) {
    NetworkResult.Failure(AppError.Unexpected)
}

sealed interface NetworkResult<out T> {
    data class Success<T>(val value: T) : NetworkResult<T>
    data class Failure(val error: AppError) : NetworkResult<Nothing>
}
