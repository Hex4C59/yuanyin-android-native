package com.yuanyin.children.course.data

import com.yuanyin.children.auth.model.UserMode
import com.yuanyin.children.core.network.AppError
import com.yuanyin.children.core.network.NetworkResult
import com.yuanyin.children.core.network.approvedInternalMediaUrlOrNull
import com.yuanyin.children.core.network.networkCall
import com.yuanyin.children.course.model.CourseDetail
import com.yuanyin.children.course.model.CourseSummary
import kotlinx.coroutines.withTimeoutOrNull

interface CourseRepository {
    suspend fun getCourses(
        userId: String,
        userMode: UserMode,
    ): CourseListResult

    suspend fun getCourseDetail(
        userId: String,
        courseId: Int,
    ): CourseDetailResult

    suspend fun purchaseCourses(
        userId: String,
        courseIds: List<Int>,
    ): CoursePurchaseResult
}

sealed interface CourseListResult {
    data class Success(
        val courses: List<CourseSummary>,
    ) : CourseListResult

    data object Empty : CourseListResult

    data object InvalidResponse : CourseListResult

    data class Failure(
        val error: AppError,
    ) : CourseListResult
}

sealed interface CourseDetailResult {
    data class Success(
        val course: CourseDetail,
    ) : CourseDetailResult

    data object NotFound : CourseDetailResult

    data object InvalidResponse : CourseDetailResult

    data class Failure(
        val error: AppError,
    ) : CourseDetailResult
}

sealed interface CoursePurchaseResult {
    data object Success : CoursePurchaseResult

    data object InvalidRequest : CoursePurchaseResult

    data object Rejected : CoursePurchaseResult

    data object InvalidResponse : CoursePurchaseResult

    data class Failure(
        val error: AppError,
    ) : CoursePurchaseResult
}

class DefaultCourseRepository(
    private val courseApi: CourseApi,
    private val timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
) : CourseRepository {
    override suspend fun getCourses(
        userId: String,
        userMode: UserMode,
    ): CourseListResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall {
                    courseApi.getCourses(
                        userId = userId,
                        roleType = userMode.apiValue,
                    )
                }
            } ?: return CourseListResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> {
                if (result.error == AppError.Http(404)) {
                    CourseListResult.Empty
                } else {
                    CourseListResult.Failure(result.error)
                }
            }
            is NetworkResult.Success -> result.value.toCourseListResult()
        }
    }

    override suspend fun getCourseDetail(
        userId: String,
        courseId: Int,
    ): CourseDetailResult {
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall { courseApi.getCourseDetail(userId = userId, courseId = courseId) }
            } ?: return CourseDetailResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> {
                if (result.error == AppError.Http(404)) {
                    CourseDetailResult.NotFound
                } else {
                    CourseDetailResult.Failure(result.error)
                }
            }
            is NetworkResult.Success -> result.value.toCourseDetailResult(courseId)
        }
    }

    override suspend fun purchaseCourses(
        userId: String,
        courseIds: List<Int>,
    ): CoursePurchaseResult {
        val distinctCourseIds = courseIds.distinct()
        if (distinctCourseIds.isEmpty() || distinctCourseIds.any { it <= 0 }) {
            return CoursePurchaseResult.InvalidRequest
        }
        val result =
            withTimeoutOrNull(timeoutMillis) {
                networkCall {
                    courseApi.purchaseCourses(
                        userId = userId,
                        courseIds = distinctCourseIds.joinToString(","),
                    )
                }
            } ?: return CoursePurchaseResult.Failure(AppError.Timeout)

        return when (result) {
            is NetworkResult.Failure -> CoursePurchaseResult.Failure(result.error)
            is NetworkResult.Success -> result.value.toCoursePurchaseResult()
        }
    }

    private fun CourseListResponse.toCourseListResult(): CourseListResult {
        if (result != "success" || courses == null) return CourseListResult.InvalidResponse
        if (courses.isEmpty()) return CourseListResult.Empty
        val mappedCourses = courses.map { it.toCourseSummary() ?: return CourseListResult.InvalidResponse }
        if (mappedCourses.distinctBy(CourseSummary::id).size != mappedCourses.size) {
            return CourseListResult.InvalidResponse
        }
        return CourseListResult.Success(mappedCourses)
    }

    private fun CourseDto.toCourseSummary(): CourseSummary? {
        val courseId = id ?: return null
        val courseTitle = title?.takeIf(String::isNotBlank) ?: return null
        val coursePrice = price ?: return null
        val stages = stageCount ?: return null
        if (courseId <= 0 || coursePrice < 0.0 || stages < 0) return null
        val approvedImageUrl = imageUrl.orEmpty().approvedInternalMediaUrlOrNull() ?: return null
        return CourseSummary(
            id = courseId,
            title = courseTitle,
            imageUrl = approvedImageUrl,
            price = coursePrice,
            stageCount = stages,
        )
    }

    private fun CourseDetailResponse.toCourseDetailResult(expectedCourseId: Int): CourseDetailResult {
        if (result != "success") return CourseDetailResult.InvalidResponse
        val courseId = id ?: return CourseDetailResult.InvalidResponse
        val courseTitle = title?.takeIf(String::isNotBlank) ?: return CourseDetailResult.InvalidResponse
        val coursePrice = price ?: return CourseDetailResult.InvalidResponse
        if (courseId != expectedCourseId || coursePrice < 0.0) return CourseDetailResult.InvalidResponse
        val approvedImageUrl =
            imageUrl.orEmpty().approvedInternalMediaUrlOrNull()
                ?: return CourseDetailResult.InvalidResponse
        return CourseDetailResult.Success(
            CourseDetail(
                id = courseId,
                title = courseTitle,
                imageUrl = approvedImageUrl,
                description = description.orEmpty(),
                content = content.orEmpty(),
                price = coursePrice,
                createdAt = createdAt.orEmpty(),
            ),
        )
    }

    private fun CoursePurchaseResponse.toCoursePurchaseResult(): CoursePurchaseResult =
        when {
            result == "success" && message == "free" -> CoursePurchaseResult.Success
            result == "fail" && !message.isNullOrBlank() -> CoursePurchaseResult.Rejected
            else -> CoursePurchaseResult.InvalidResponse
        }

    private companion object {
        const val DEFAULT_TIMEOUT_MILLIS = 5_000L
    }
}
