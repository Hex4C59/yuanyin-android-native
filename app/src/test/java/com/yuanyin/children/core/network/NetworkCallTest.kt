package com.yuanyin.children.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkCallTest {
    @Test
    fun mapsHttpStatusWithoutLeakingResponseBody() =
        runTest {
            val response = Response.error<Unit>(401, "sensitive".toResponseBody())

            assertEquals(
                NetworkResult.Failure(AppError.Http(401)),
                networkCall { throw HttpException(response) },
            )
        }

    @Test
    fun mapsTimeoutOfflineAndSerializationErrors() =
        runTest {
            assertEquals(
                NetworkResult.Failure(AppError.Timeout),
                networkCall<Unit> { throw SocketTimeoutException() },
            )
            assertEquals(
                NetworkResult.Failure(AppError.Offline),
                networkCall<Unit> { throw UnknownHostException() },
            )
            assertEquals(
                NetworkResult.Failure(AppError.InvalidResponse),
                networkCall<Unit> { throw SerializationException("invalid") },
            )
        }

    @Test
    fun cancellationIsNeverConvertedToFailure() {
        assertThrows(CancellationException::class.java) {
            runTest {
                networkCall<Unit> { throw CancellationException() }
            }
        }
    }
}
