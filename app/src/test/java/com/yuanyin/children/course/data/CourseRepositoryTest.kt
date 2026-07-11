package com.yuanyin.children.course.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class CourseRepositoryTest {
    @Test
    fun mapsCurrentBackendCourseListAndDetailFields() =
        runTest {
            val api = FakeCourseApi()
            api.listResponse =
                CourseListResponse(
                    result = "success",
                    courses =
                        listOf(
                            CourseDto(
                                id = 2001,
                                title = "发音训练基础课",
                                imageUrl = "http://10.10.16.135/course.png",
                                price = 99.0,
                                stageCount = 6,
                            ),
                        ),
                )
            api.detailResponse =
                CourseDetailResponse(
                    result = "success",
                    id = 2001,
                    title = "发音训练基础课",
                    imageUrl = "http://10.10.16.135/course.png",
                    description = "课程介绍",
                    content = "课程内容",
                    price = 99.0,
                    createdAt = "2024-01-01 10:00:00",
                )
            val repository = DefaultCourseRepository(api)

            assertEquals(
                CourseListResult.Success(
                    listOf(
                        CourseSummary(
                            id = 2001,
                            title = "发音训练基础课",
                            imageUrl = "http://10.10.16.135/course.png",
                            price = 99.0,
                            stageCount = 6,
                        ),
                    ),
                ),
                repository.getCourses("1001", UserMode.Child),
            )
            assertEquals(
                CourseDetailResult.Success(
                    CourseDetail(
                        id = 2001,
                        title = "发音训练基础课",
                        imageUrl = "http://10.10.16.135/course.png",
                        description = "课程介绍",
                        content = "课程内容",
                        price = 99.0,
                        createdAt = "2024-01-01 10:00:00",
                    ),
                ),
                repository.getCourseDetail("1001", 2001),
            )
            assertEquals("1001", api.userId)
            assertEquals("child", api.roleType)
            assertEquals("0", api.status)
            assertEquals(1, api.page)
            assertEquals(2001, api.courseId)
        }

    @Test
    fun mapsNotFoundToListEmptyAndMissingDetail() =
        runTest {
            val api = FakeCourseApi()
            api.listFailure = httpException(404)
            api.detailFailure = httpException(404)
            val repository = DefaultCourseRepository(api)

            assertEquals(CourseListResult.Empty, repository.getCourses("1001", UserMode.Elder))
            assertEquals(CourseDetailResult.NotFound, repository.getCourseDetail("1001", 2001))
        }

    @Test
    fun rejectsUnknownOrIncompleteSuccessfulResponses() =
        runTest {
            val api = FakeCourseApi()
            val repository = DefaultCourseRepository(api)

            api.listResponse = CourseListResponse(result = "fail")
            assertEquals(CourseListResult.InvalidResponse, repository.getCourses("1001", UserMode.Child))

            api.listResponse =
                CourseListResponse(
                    result = "success",
                    courses =
                        listOf(
                            CourseDto(
                                id = 2001,
                                title = "课程",
                                imageUrl = "https://public.example/course.png",
                                price = 0.0,
                                stageCount = 1,
                            ),
                        ),
                )
            assertEquals(CourseListResult.InvalidResponse, repository.getCourses("1001", UserMode.Child))

            api.detailResponse =
                CourseDetailResponse(
                    result = "success",
                    id = 2002,
                    title = "课程",
                    price = 0.0,
                )
            assertEquals(CourseDetailResult.InvalidResponse, repository.getCourseDetail("1001", 2001))
        }

    @Test
    fun exposesTimeoutAndOtherNetworkFailuresWithoutRetrying() =
        runTest {
            val api = FakeCourseApi()
            api.listFailure = httpException(500)
            val repository = DefaultCourseRepository(api, timeoutMillis = 10)

            assertEquals(
                CourseListResult.Failure(AppError.Http(500)),
                repository.getCourses("1001", UserMode.Child),
            )
            assertEquals(1, api.listCallCount)

            api.listFailure = null
            api.waitForever = true
            assertEquals(
                CourseListResult.Failure(AppError.Timeout),
                repository.getCourses("1001", UserMode.Child),
            )
            assertEquals(2, api.listCallCount)
        }
}

private class FakeCourseApi : CourseApi {
    var listResponse = CourseListResponse()
    var detailResponse = CourseDetailResponse()
    var listFailure: Throwable? = null
    var detailFailure: Throwable? = null
    var waitForever = false
    var listCallCount = 0
    var userId: String? = null
    var roleType: String? = null
    var status: String? = null
    var page: Int? = null
    var courseId: Int? = null

    override suspend fun getCourses(
        userId: String,
        roleType: String,
        status: String,
        page: Int,
    ): CourseListResponse {
        listCallCount += 1
        this.userId = userId
        this.roleType = roleType
        this.status = status
        this.page = page
        if (waitForever) awaitCancellation()
        listFailure?.let { throw it }
        return listResponse
    }

    override suspend fun getCourseDetail(
        userId: String,
        courseId: Int,
    ): CourseDetailResponse {
        this.userId = userId
        this.courseId = courseId
        detailFailure?.let { throw it }
        return detailResponse
    }
}

private fun httpException(statusCode: Int): HttpException =
    HttpException(Response.error<Unit>(statusCode, "error".toResponseBody()))
