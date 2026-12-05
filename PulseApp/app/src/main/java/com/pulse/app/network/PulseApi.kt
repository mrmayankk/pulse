package com.pulse.app.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class OtpRequest(val phone: String)
data class OtpVerifyRequest(val phone: String, val code: String)

data class OtpResponse(
    val message: String,
    val dev_otp: String? = null,
    val phone: String? = null
)

data class WalletResponse(
    val phone: String? = null,
    val balance: Double = 0.0
)

data class TopUpRequest(
    val phone: String,
    val amount: String
)

data class StartCallRequest(
    val phone: String
)

data class StartCallResponse(
    val callId: Long,
    val listener: String,
    val status: String,
    val balance: Double
)

data class HeartbeatResponse(
    val status: String,
    val elapsedSeconds: Long? = null,
    val billedMinutes: Int? = null,
    val balance: Double
)

data class EndCallResponse(
    val status: String,
    val message: String? = null
)

interface PulseApiService {

    @POST("api/auth/otp/request")
    suspend fun requestOtp(@Body request: OtpRequest): OtpResponse

    @POST("api/auth/otp/verify")
    suspend fun verifyOtp(@Body request: OtpVerifyRequest): OtpResponse

    @GET("api/wallet")
    suspend fun getWallet(@Query("phone") phone: String): WalletResponse

    @POST("api/wallet/topups")
    suspend fun topUp(@Body request: TopUpRequest): WalletResponse

    @POST("api/calls")
    suspend fun startCall(@Body request: StartCallRequest): StartCallResponse

    @POST("api/calls/{id}/heartbeat")
    suspend fun heartbeat(@Path("id") callId: Long): HeartbeatResponse

    @POST("api/calls/{id}/end")
    suspend fun endCall(@Path("id") callId: Long): EndCallResponse
}

object PulseApi {
    val service: PulseApiService by lazy {
        Retrofit.Builder()
            .baseUrl("http://127.0.0.1:8080/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PulseApiService::class.java)
    }
}