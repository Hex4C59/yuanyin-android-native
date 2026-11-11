package com.yuanyin.children.rehab.data

import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.yuanyin.children.core.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.InterruptedIOException
import java.net.InetAddress
import java.net.Proxy
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyStore
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.PKCS8EncodedKeySpec
import java.util.Base64
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

@RunWith(AndroidJUnit4::class)
class RehabTimeoutInstrumentedTest {
    @Test
    fun realAndroidCallTimesOutOnceAtTheConfigured180SecondBoundary() =
        runBlocking {
            val arguments = InstrumentationRegistry.getArguments()
            assumeTrue(
                "Set runRehabTimeout=true to execute the three-minute timeout verification",
                arguments.getString("runRehabTimeout") == "true",
            )

            val tls = createLoopbackTls()
            val releaseConnection = CountDownLatch(1)
            val connectionAccepted = CountDownLatch(1)
            val requestPrefix = AtomicReference("")
            val serverFailure = AtomicReference<Throwable?>()
            val server =
                tls.serverContext.serverSocketFactory
                    .createServerSocket(0, 1, InetAddress.getByName("127.0.0.1")) as SSLServerSocket
            val executor = Executors.newSingleThreadExecutor()
            executor.submit {
                try {
                    (server.accept() as SSLSocket).use { socket ->
                        socket.startHandshake()
                        val bytes = ByteArray(8_192)
                        val count = socket.inputStream.read(bytes)
                        requestPrefix.set(String(bytes, 0, count, StandardCharsets.US_ASCII))
                        connectionAccepted.countDown()
                        releaseConnection.await()
                    }
                } catch (failure: Throwable) {
                    serverFailure.set(failure)
                }
            }

            try {
                val baseUrl = "https://127.0.0.1:${server.localPort}/lansys/"
                val module = NetworkModule(baseUrl)
                val client =
                    module.rehabOkHttpClient
                        .newBuilder()
                        .proxy(Proxy.NO_PROXY)
                        .sslSocketFactory(tls.clientContext.socketFactory, tls.trustManager)
                        .build()
                val body =
                    MultipartBody
                        .Builder()
                        .setType(MultipartBody.FORM)
                        .addFormDataPart(
                            "file",
                            "a.wav",
                            byteArrayOf(1, 2, 3, 4).toRequestBody("audio/wav".toMediaType()),
                        ).addFormDataPart("vowel", "a")
                        .addFormDataPart("outputFormat", "motion-json")
                        .build()
                val request =
                    Request
                        .Builder()
                        .url("${baseUrl}ai/tongue-motion/audio")
                        .post(body)
                        .build()
                val startedAt = SystemClock.elapsedRealtime()
                val failure =
                    runCatching {
                        withContext(Dispatchers.IO) {
                            client.newCall(request).execute().use { }
                        }
                    }.exceptionOrNull()
                val elapsedMillis = SystemClock.elapsedRealtime() - startedAt

                assertTrue(
                    "TLS request was not accepted; client=$failure server=${serverFailure.get()}",
                    connectionAccepted.await(1, TimeUnit.SECONDS),
                )
                assertTrue(requestPrefix.get().startsWith("POST /lansys/ai/tongue-motion/audio HTTP/1.1"))
                assertTrue(requestPrefix.get().contains("filename=\"a.wav\""))
                assertTrue("Expected an OkHttp timeout, got $failure", failure is InterruptedIOException)
                assertTrue(
                    "Expected a real 180 second timeout, elapsed=${elapsedMillis}ms",
                    elapsedMillis in MINIMUM_TIMEOUT_MILLIS..MAXIMUM_TIMEOUT_MILLIS,
                )
                assertEquals(0, client.dispatcher.runningCallsCount())
                assertEquals(0, client.dispatcher.queuedCallsCount())
                client.connectionPool.evictAll()
            } finally {
                releaseConnection.countDown()
                server.close()
                executor.shutdownNow()
            }
        }

    private fun createLoopbackTls(): LoopbackTls {
        val certificate =
            CertificateFactory
                .getInstance("X.509")
                .generateCertificate(
                    ByteArrayInputStream(
                        Base64.getMimeDecoder().decode(TEST_CERTIFICATE),
                    ),
                ) as X509Certificate
        val privateKey =
            KeyFactory
                .getInstance("RSA")
                .generatePrivate(PKCS8EncodedKeySpec(Base64.getMimeDecoder().decode(TEST_TLS_PKCS8)))
        val serverKeyStore =
            KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null)
                setKeyEntry("loopback", privateKey, KEY_PASSWORD, arrayOf(certificate))
            }
        val keyManagerFactory =
            KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm()).apply {
                init(serverKeyStore, KEY_PASSWORD)
            }
        val trustStore =
            KeyStore.getInstance(KeyStore.getDefaultType()).apply {
                load(null)
                setCertificateEntry("loopback", certificate)
            }
        val trustManagerFactory =
            TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm()).apply {
                init(trustStore)
            }
        val trustManager = trustManagerFactory.trustManagers.single() as X509TrustManager
        val serverContext =
            SSLContext.getInstance("TLS").apply {
                init(keyManagerFactory.keyManagers, null, null)
            }
        val clientContext =
            SSLContext.getInstance("TLS").apply {
                init(null, arrayOf(trustManager), null)
            }
        return LoopbackTls(serverContext, clientContext, trustManager)
    }

    private data class LoopbackTls(
        val serverContext: SSLContext,
        val clientContext: SSLContext,
        val trustManager: X509TrustManager,
    )

    private companion object {
        const val MINIMUM_TIMEOUT_MILLIS = 175_000L
        const val MAXIMUM_TIMEOUT_MILLIS = 195_000L
        val KEY_PASSWORD = charArrayOf('r', '0', '1', '8')

        // Public test-only loopback material; production trust and network security are unchanged.
        val TEST_CERTIFICATE =
            """
            MIIDGjCCAgKgAwIBAgIUfDra4ojf1yrRMw/WbmfUpWxNrTEwDQYJKoZIhvcNAQELBQAwFDESMBAGA1UEAwwJ
            MTI3LjAuMC4xMB4XDTI2MDkxNTEwMzkwNloXDTM2MDkxMjEwMzkwNlowFDESMBAGA1UEAwwJMTI3LjAuMC4x
            MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAtVeogErxp7Jdx2C18gxwCl5ANjIlistTr7PNpPZd
            yyFCUkjuG0kKQ40fKV4fhzvOFkpZnN7j6x4vO1zJwb2p7iw+fBpfZVjvWaIeSsO+OUNHCpbqqaUyC61pTwRs
            mNYXuPjSNtmvwvEij4x2OeB7JFKmF2dv9udDqfOEVa4IxsSyqEWsa/+GJuiErQ3PFQzTMtA51JvJI3Z7cpv
            n6HfqdRnJkegwgzLhF+IfP30oa1oMFDPpJT+ToIZC5NSNDA7QaA/39wYtq+qx/mrOsiowtRLVEiZQCS2/JC
            wXInWHzBY1HqMtDCF0FaSmX8h8OfRnct0ACITqfP82+x3q4uMPswIDAQABo2QwYjAdBgNVHQ4EFgQUCHbDD9
            A+ZmkYiqXnuZY1aQ+lLrgwHwYDVR0jBBgwFoAUCHbDD9A+ZmkYiqXnuZY1aQ+lLrgwDwYDVR0TAQH/BAUwAw
            EB/zAPBgNVHREECDAGhwR/AAABMA0GCSqGSIb3DQEBCwUAA4IBAQBawhRigaIX0HFdemsN0dw0z648MLC7w0
            cHCqeh+eBjQfk+9hksnslc2fmA1QDGh/BPSyrPYqRN/RoGV6I0VGoA2V0fAw52MLvmwD6cugmoqIDp7QehV
            G6UKY107Khmwlzc1pWcQ2JIUjJZ+KtRtqsSQoGrUKIBJg0WykLv/DmMxyUv0q4T0+ZC2oADO0zOKin+9JNAe
            cvNmefSqje2l6Q3L2/aSqwS1Swksfhq9Es2Vufur7uRdU1fwVXmNvaWIDO/rN3iR9C4oyRwfVP42s6f/2a/Q
            b2nEk0I9KZz8dtT5wtyY6HixEj/bpGb1n68fD/gG2vYIajyzLxIiCBVgu4v
            """.trimIndent()
        val TEST_TLS_PKCS8 =
            """
            MIIEvAIBADANBgkqhkiG9w0BAQEFAASCBKYwggSiAgEAAoIBAQC1V6iASvGnsl3HYLXyDHAKXkA2MiWKy1Ov
            s82k9l3LIUJSSO4bSQpDjR8pXh+HO84WSlmc3uPrHi87XMnBvanuLD58Gl9lWO9Zoh5Kw745Q0cKluqppTIL
            rWlPBGyY1he4+NI22a/C8SKPjHY54HskUqYXZ2/250Op84RVrgjGxLKoRaxr/4Ym6IStDc8VDNMy0DnUm8kj
            dntym+fod+p1GcmR6DCDMuEX4h8/fShrWgwUM+klP5OghkLk1I0MDtBoD/f3Bi2r6rH+as6yKjC1EtUSJlA
            JLb8kLBcidYfMFjUeoy0MIXQVpKZfyHw59Gdy3QAIhOp8/zb7Heri4w+zAgMBAAECgf9R10ilRFu8HVMQgbi
            MI6f+CP12aLMNZ3JYuT2idLXcvezShj+ij0M/TvRvmblKkWRsfKlXjUysDBbSx7vdmf28Hq3KjBxyI+008RX
            4bXF6JazcSms30asM5CJXQZ0atnVOi88GbYuEGoEN7o+LqxW9ErfyRAT4W2odPpn0q2Cazu5/7OSy7J3TIbB
            JHe2nsWrEw9p07/FiA1wEzzB/GKcVCYJ98L5mzPf5G4AzLJl+zSEG0iMzjVdRKl7kZYX/UnqZpXFibV5tvX
            E9fwN+/LWmSHlHM9hgzZRfFdDmVSJyD+wJ6TShDPF8WZzJ5oulBIMSx+HztoSSFB90AfZCt+UCgYEA9Uh/p
            1wuGxqkpI7+TVZIGkJ5ohrbfvd6WmbvQm0h6PdbiXF/f7OFr0Dhh1CAb0DSviYgZ3ODD4h/Rjysyjcdg3Jq
            NEVOZ0CTAZdzCTO4QUif3ywrByIRAzGJscIishaAZrdW00Bm2xU058vZkzJSSqOLZHQsUFocH7F3C51g8w8C
            gYEAvUP6x+SkH7HAFqPq3B9COFYc92R+oGkwbF0wovZRatn1Db2LZMIA1xFq97s//MIWR2kOFYNwfEt+46Y
            DydxmLKEeNtGZpecXGpoliiO+e9/sx+mb1zaXS48G/3HamcnI/s5yiCT+MPsdXs5a4BtUFKBMnqQSXYW3Coz
            WIAPkCR0CgYEAhK10r5jDL9IXoRPgJwE2+01d8fvJI0LGokPvw+S4ZQX4M757Ex6Of5/+3m0DLCrKVCTXfl4
            TVMGm5t1HMhLiGgo3vJKIuH1Lh57ekOmzD00zfUqs86zPuwR+0PKMRfy589XUV20MthEgjwnLZT3hGZKhgf
            L9TXGQqOwb0uKMYK0CgYBQuR3NBAe8POPgxCj3mZ10ycWw/nvDjxnIHjcQSl6PZEbQhXdekiApmpQ09Phlpa
            I68uO+6UCgwtJr5fLXtdkeT9nDJ8KQr+96uSQptvUXgHpNCaYeNHpzD528daL21MmVZBgVWTHRUklEll7MFt
            vVsEj9oJz0poNbTJZHMWGhQQKBgQDN0cAq60KCPwQSfGumTbdS1MMlIL7U3FL1Da/DuXE0wm2mWyW/llBH
            18qpt1mMEVsQA/3BKXNK0wVdVAgFuZf0HFuF7KgJAIyoANq4/Ks+K7BsQ9FpnkxvRWJhEhbfAarnmvNsybk7
            zptlJeWHprNrSpVOM2g35AYtfBXT4ZtyNA==
            """.trimIndent()
    }
}
