package com.yuanyin.children.course.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST

interface CourseApi {
    @FormUrlEncoded
    @POST("course/getCourses")
    suspend fun getCourses(
        @Field("userID") userId: String,
        @Field("roletype") roleType: String,
        @Field("type") status: String = "0",
        @Field("curpage") page: Int = 1,
    ): CourseListResponse

    @FormUrlEncoded
    @POST("course/getCoursesInfo")
    suspend fun getCourseDetail(
        @Field("userID") userId: String,
        @Field("courseID") courseId: Int,
    ): CourseDetailResponse

    @FormUrlEncoded
    @POST("order/buyHDCourseFree")
    suspend fun purchaseCourses(
        @Field("userID") userId: String,
        @Field("courseID") courseIds: String,
        @Field("spbill_create_ip") clientIp: String = "127.0.0.1",
        @Field("device_info") deviceInfo: String = "ANDROID",
        @Field("type") type: Int = 0,
    ): CoursePurchaseResponse
}

@Serializable
data class CourseListResponse(
    val result: String? = null,
    val courses: List<CourseDto>? = null,
)

@Serializable
data class CourseDto(
    @SerialName("courseID") val id: Int? = null,
    @SerialName("courseTitle") val title: String? = null,
    @SerialName("coursePic") val imageUrl: String? = null,
    val price: Double? = null,
    @SerialName("stageNums") val stageCount: Int? = null,
)

@Serializable
data class CourseDetailResponse(
    val result: String? = null,
    @SerialName("courseID") val id: Int? = null,
    @SerialName("courseTitle") val title: String? = null,
    @SerialName("coursePic") val imageUrl: String? = null,
    @SerialName("courseDes") val description: String? = null,
    @SerialName("courseConten") val content: String? = null,
    val price: Double? = null,
    @SerialName("createTime") val createdAt: String? = null,
)

@Serializable
data class CoursePurchaseResponse(
    val result: String? = null,
    @SerialName("msg") val message: String? = null,
)
