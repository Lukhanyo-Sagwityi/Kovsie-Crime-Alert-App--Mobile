package com.lsagwityi.kcaa

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

interface KcaaApiService {

    @POST("Students/register")
    fun registerStudent(
        @Body request: RegisterStudentRequest
    ): Call<Any>

    @POST("Students/login")
    fun loginStudent(
        @Body request: LoginStudentRequest
    ): Call<AuthResponse>

    @GET("Hotspots/active")
    fun getActiveHotspots(): Call<List<ApiHotspot>>

    @POST("PanicAlerts")
    fun createPanicAlert(
        @Header("Authorization") authorizationHeader: String,
        @Body request: CreatePanicAlertRequest
    ): Call<Any>
}