package com.yuanyin.children.core.network

import com.yuanyin.children.auth.data.AuthResult
import com.yuanyin.children.auth.data.DefaultAuthRepository
import com.yuanyin.children.auth.model.UserMode
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class NetworkModuleTest {
    private lateinit var server: MockWebServer
    private val logs = mutableListOf<String>()

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun parsesHealthAndReturnsSessionCookieWithoutLoggingIt() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Set-Cookie", "JSESSIONID=session-value; Path=/")
                    .setBody("""{"status":"UP","unknown":"ignored"}"""),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"status":"UP"}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).backendHealthApi

            assertEquals("UP", api.health().status)
            assertEquals("UP", api.health().status)

            val firstRequest = server.takeRequest()
            val secondRequest = server.takeRequest()
            assertEquals("/lansys/actuator/health", firstRequest.path)
            assertTrue(secondRequest.getHeader("Cookie").orEmpty().contains("JSESSIONID=session-value"))
            assertFalse(logs.joinToString().contains("session-value"))
        }

    @Test
    fun logsNeverContainUrlHeadersOrBody() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"status":"UP"}"""),
            )
            val client =
                okhttp3.OkHttpClient
                    .Builder()
                    .addInterceptor(SafeNetworkLoggingInterceptor(logs::add) { 1_000_000L })
                    .build()
            val request =
                okhttp3.Request
                    .Builder()
                    .url(server.url("/health?phone=private-value&token=query-secret"))
                    .header("Authorization", "Bearer secret-token")
                    .header("Cookie", "JSESSIONID=session-value")
                    .post("body-secret".toRequestBody("text/plain".toMediaType()))
                    .build()

            client.newCall(request).execute().use { response ->
                assertEquals(200, response.code)
            }

            val combinedLogs = logs.joinToString()
            assertFalse(combinedLogs.contains("private-value"))
            assertFalse(combinedLogs.contains("query-secret"))
            assertFalse(combinedLogs.contains("secret-token"))
            assertFalse(combinedLogs.contains("session-value"))
            assertFalse(combinedLogs.contains("body-secret"))
            assertFalse(combinedLogs.contains("health"))
            assertTrue(combinedLogs.contains("POST -> 200"))
        }

    @Test
    fun passwordSignInUsesTheFrozenWidgetFormContract() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Set-Cookie", "JSESSIONID=auth-session; Path=/")
                    .setBody("""{"msg":"ok","userID":1001,"userType":"child","nickname":"ignored"}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).authApi

            val response = api.signIn("13800138000", "abc123")
            val request = server.takeRequest()

            assertEquals("ok", response.msg)
            assertEquals("1001", response.userId?.toString())
            assertEquals("child", response.userType)
            assertEquals("/lansys/user/passSignIn", request.path)
            assertEquals("uid=13800138000&password=abc123", request.body.readUtf8())
            assertFalse(logs.joinToString().contains("abc123"))
            assertFalse(logs.joinToString().contains("13800138000"))
        }

    @Test
    fun registrationUsesTheCurrentBackendDevelopmentCodeContracts() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"result":"success","msg":"ok"}"""),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"result":"success","msg":"ok","id":101}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).authApi

            val codeResponse = api.requestRegistrationCode("13800138000")
            val registrationResponse = api.register("13800138000", "123456", "abc123", "elder")
            val codeRequest = server.takeRequest()
            val registrationRequest = server.takeRequest()

            assertEquals("ok", codeResponse.body()?.msg)
            assertEquals(101, registrationResponse.body()?.id)
            assertEquals("/lansys/user/sendMobileCode", codeRequest.path)
            assertEquals("phoneNum=13800138000", codeRequest.body.readUtf8())
            assertEquals("/lansys/user/mobileSignUp", registrationRequest.path)
            assertEquals(
                "phoneNum=13800138000&code=123456&password=abc123&type=elder",
                registrationRequest.body.readUtf8(),
            )
            assertFalse(logs.joinToString().contains("123456"))
            assertFalse(logs.joinToString().contains("13800138000"))
        }

    @Test
    fun rehabRenderUsesTheFrozenAuthenticatedMultipartContract() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"success":true,"status":"success","output_format":"mp4","profile_trajectory_video_url":"https://emotionannotation.siat.ac.cn/ai-service/runtime/outputs/point/job/profile_trajectory.mp4"}""",
                    ),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).rehabApi

            val response =
                api.renderAudio(
                    file =
                        MultipartBody.Part.createFormData(
                            "file",
                            "a.wav",
                            byteArrayOf(1, 2, 3, 4).toRequestBody("audio/wav".toMediaType()),
                        ),
                    vowel = "a".toRequestBody("text/plain".toMediaType()),
                    outputFormat = "mp4".toRequestBody("text/plain".toMediaType()),
                )
            val request = server.takeRequest()
            val body = request.body.readUtf8()

            assertTrue(response.body()?.success == true)
            assertEquals("/lansys/ai/render/audio", request.path)
            assertTrue(body.contains("name=\"file\"; filename=\"a.wav\""))
            assertTrue(body.contains("Content-Type: audio/wav"))
            assertTrue(body.contains("name=\"vowel\""))
            assertTrue(body.contains("\r\n\r\na\r\n"))
            assertTrue(body.contains("name=\"outputFormat\""))
            assertTrue(body.contains("\r\n\r\nmp4\r\n"))
        }

    @Test
    fun rehabClientHasOneBoundedCallAndNoAutomaticRetry() {
        val client =
            NetworkModule(
                baseUrl = server.url("/lansys/").toString(),
                logSink = logs::add,
            ).rehabOkHttpClient

        assertEquals(180_000, client.callTimeoutMillis)
        assertEquals(180_000, client.readTimeoutMillis)
        assertEquals(180_000, client.writeTimeoutMillis)
        assertFalse(client.retryOnConnectionFailure)
    }

    @Test
    fun passwordSignInMapsRealUnauthorizedShapeAndRetriesOneServerFailure() =
        runBlocking {
            server.enqueue(
                MockResponse()
                    .setResponseCode(401)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"result":"fail","msg":"err_auth_failure"}"""),
            )
            val unauthorizedModule =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                )
            val unauthorizedRepository =
                DefaultAuthRepository(
                    authApi = unauthorizedModule.authApi,
                    sessionManager = unauthorizedModule.sessionManager,
                    retryDelayMillis = 0,
                )

            assertEquals(
                AuthResult.InvalidCredentials,
                unauthorizedRepository.signIn("13800138000", "abc123"),
            )
            assertEquals(1, server.requestCount)

            server.enqueue(MockResponse().setResponseCode(500))
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setHeader("Set-Cookie", "JSESSIONID=retried-session; Path=/lansys; HttpOnly")
                    .setBody("""{"msg":"ok","userID":1001,"userType":"elder"}"""),
            )
            val retryModule =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                )
            val retryRepository =
                DefaultAuthRepository(
                    authApi = retryModule.authApi,
                    sessionManager = retryModule.sessionManager,
                    retryDelayMillis = 0,
                )

            assertEquals(
                AuthResult.Success("1001", UserMode.Elder),
                retryRepository.signIn("13800138000", "abc123"),
            )
            assertEquals(3, server.requestCount)
            assertFalse(logs.joinToString().contains("retried-session"))
        }

    @Test
    fun courseListAndDetailUseTheCurrentBackendFormContracts() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","courses":[{"courseID":2001,"courseTitle":"课程一","coursePic":"https://emotionannotation.siat.ac.cn/course.png","price":0,"stageNums":3,"status":0}]}""",
                    ),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","courseID":2001,"courseTitle":"课程一","coursePic":"https://emotionannotation.siat.ac.cn/course.png","courseDes":"介绍","courseConten":"内容","price":0,"createTime":"2024"}""",
                    ),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).courseApi

            val list = api.getCourses(userId = "1001", roleType = "child")
            val detail = api.getCourseDetail(userId = "1001", courseId = 2001)
            val listRequest = server.takeRequest()
            val detailRequest = server.takeRequest()

            assertEquals("success", list.result)
            assertEquals(2001, list.courses?.single()?.id)
            assertEquals("介绍", detail.description)
            assertEquals("/lansys/course/getCourses", listRequest.path)
            assertEquals("userID=1001&roletype=child&type=0&curpage=1", listRequest.body.readUtf8())
            assertEquals("/lansys/course/getCoursesInfo", detailRequest.path)
            assertEquals("userID=1001&courseID=2001", detailRequest.body.readUtf8())
        }

    @Test
    fun trainingCatalogUsesTheFrozenWidgetFormContracts() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","courses":[{"courseID":2001,"tempateID":31,"courseTitle":"训练课程","coursePic":"https://emotionannotation.siat.ac.cn/course.png","stageLeared":1,"stageTotal":3}]}""",
                    ),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","turn":"f9499c90-038f-4ee3-8567-407393234006","courses":[{"stageID":7,"stageName":"呼吸训练","stageLearnedTimes":2,"stageStatus":1,"partsTotal":4,"stageEnName":"Breath_training","endTime":"2026-07-12"}]}""",
                    ),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","parts":[{"partsID":91,"data":"{\"text\":\"吹灭蜡烛\"}"}]}""",
                    ),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"result":"success"}"""),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).trainingApi

            val courses = api.getOwnedCourses(userId = "1001", roleType = "child")
            val stages = api.getStages(userId = "1001", courseId = 2001, templateId = 31)
            val question = api.getQuestion(userId = "1001", courseId = 2001, stageId = 7, page = 2)
            val completion =
                api.recordTraining(
                    userId = "1001",
                    courseId = 2001,
                    partId = 91,
                    voiceUrl = "",
                    turn = "f9499c90-038f-4ee3-8567-407393234006",
                    status = 2,
                )
            val coursesRequest = server.takeRequest()
            val stagesRequest = server.takeRequest()
            val questionRequest = server.takeRequest()
            val completionRequest = server.takeRequest()

            assertEquals(31, courses.courses?.single()?.templateId)
            assertEquals(1, courses.courses?.single()?.learnedStageCount)
            assertEquals("Breath_training", stages.courses?.single()?.backendTemplateName)
            assertEquals(91, question.parts?.single()?.id)
            assertEquals("success", completion.result)
            assertEquals("/lansys/user/getMycourses", coursesRequest.path)
            assertEquals("userID=1001&roletype=child", coursesRequest.body.readUtf8())
            assertEquals("/lansys/course/getCourseStage", stagesRequest.path)
            assertEquals("userID=1001&courseID=2001&templateID=31", stagesRequest.body.readUtf8())
            assertEquals("/lansys/resource/getPartInfo", questionRequest.path)
            assertEquals(
                "userID=1001&courseID=2001&stageID=7&curpage=2",
                questionRequest.body.readUtf8(),
            )
            assertEquals("/lansys/training/recordTraining", completionRequest.path)
            assertEquals(
                "userID=1001&courseID=2001&partID=91&voiceURL=&turn=f9499c90-038f-4ee3-8567-407393234006&status=2",
                completionRequest.body.readUtf8(),
            )
        }

    @Test
    fun newsListAndDetailUseTheCurrentBackendContracts() =
        runTest {
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","news":[{"newsID":7,"title":"资讯","content":"摘要","images":"{\"pictures\":[{\"picture_url\":\"https://emotionannotation.siat.ac.cn/news.png\"}]}","time":"2024"}]}""",
                    ),
            )
            server.enqueue(
                MockResponse()
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """{"result":"success","title":"资讯","content":"正文","images":"{\"pictures\":[]}","time":"2024"}""",
                    ),
            )
            val api =
                NetworkModule(
                    baseUrl = server.url("/lansys/").toString(),
                    logSink = logs::add,
                ).newsApi

            val list = api.getNews()
            val detail = api.getNewsDetail(7)
            val listRequest = server.takeRequest()
            val detailRequest = server.takeRequest()

            assertEquals(7, list.news?.single()?.id)
            assertEquals("正文", detail.content)
            assertEquals("/lansys/news/getNews", listRequest.path)
            assertEquals(0L, listRequest.bodySize)
            assertEquals("/lansys/news/getNewsInfo", detailRequest.path)
            assertEquals("newsID=7", detailRequest.body.readUtf8())
        }
}
