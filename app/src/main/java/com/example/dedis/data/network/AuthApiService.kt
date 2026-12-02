package com.example.dedis.data.network

import com.example.dedis.data.model.ChildDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

data class LoginRequest(
    val phone: String,
    val password: String
)

data class LoginResponse(
    val message: String? = null,
    val user: UserDto? = null,
    val child: ChildDto? = null,
    val children: List<ChildDto>? = null,
    val token: String? = null,
    val token_type: String? = null
)

data class RegisterRequest(
    val name: String,
    val phone: String,
    val password: String,
    val email: String? = null,
    val child_name: String? = null,
    val dusun: String? = null,
    val role: String? = "orang_tua",
    val birth_date: String? = null,
    val is_mbg_recipient: Boolean? = true
)

data class RegisterResponse(
    val message: String? = null,
    val user: UserDto? = null,
    val child: ChildDto? = null,
    val children: List<ChildDto>? = null,
    val token: String? = null,
    val token_type: String? = null
)

data class UserDto(
    val id: Long? = null,
    val name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val role: String? = null
)

data class ResetPasswordRequest(
    val phone: String,
    val child_name: String,
    val new_password: String
)

data class ChangePasswordRequest(
    val phone: String? = null,
    val old_password: String,
    val new_password: String
)

data class AuthMessageResponse(
    val message: String? = null
)

data class OtpSendRequest(
    val phone: String
)

data class OtpSendResponse(
    val status: String? = null,
    val message: String? = null,
    val otp_code: String? = null
)

data class OtpVerifyRequest(
    val phone: String,
    val code: String
)

data class OtpVerifyResponse(
    val valid: Boolean? = null,
    val message: String? = null
)

data class AiChatRequest(
    val message: String,
    val user_name: String? = null,
    val child_name: String? = null,
    val child_age_months: Int? = null
)

data class AiChatResponse(
    val status: String? = null,
    val source: String? = null,
    val reply: String? = null
)

data class AiHistoryItem(
    val id: Long? = null,
    val user_name: String? = null,
    val child_name: String? = null,
    val user_message: String? = null,
    val ai_response: String? = null,
    val source: String? = null,
    val created_at: String? = null
)

interface AuthApiService {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @POST("reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): Response<AuthMessageResponse>

    @POST("change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<AuthMessageResponse>

    @POST("otp/send")
    suspend fun sendOtp(@Body request: OtpSendRequest): Response<OtpSendResponse>

    @POST("otp/verify")
    suspend fun verifyOtp(@Body request: OtpVerifyRequest): Response<OtpVerifyResponse>

    @POST("chat")
    suspend fun askAi(@Body request: AiChatRequest): Response<AiChatResponse>

    @GET("chat/history")
    suspend fun getAiHistory(@Query("user_name") userName: String): Response<List<AiHistoryItem>>

    @POST("profile/update")
    suspend fun updateProfile(@Body request: Map<String, @JvmSuppressWildcards Any?>): Response<Any>

    @POST("profile/delete")
    suspend fun deleteAccount(@Body request: Map<String, @JvmSuppressWildcards Any?>): Response<Any>
}
