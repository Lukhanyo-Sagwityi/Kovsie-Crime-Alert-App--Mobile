package com.lsagwityi.kcaa

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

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
    fun getActiveHotspots():
            Call<List<ApiHotspot>>

    @POST("PanicAlerts")
    fun createPanicAlert(
        @Header("Authorization")
        authorizationHeader: String,
        @Body
        request: CreatePanicAlertRequest
    ): Call<CreatePanicAlertResponse>

    @PATCH("PanicAlerts/{id}/location")
    fun updatePanicAlertLocation(
        @Header("Authorization")
        authorizationHeader: String,
        @Path("id")
        panicAlertId: Int,
        @Body
        request: UpdatePanicAlertLocationRequest
    ): Call<UpdatePanicAlertLocationResponse>

    @GET("StudentNotifications")
    fun getStudentNotifications(
        @Header("Authorization")
        authorizationHeader: String
    ): Call<List<StudentNotification>>

    @PATCH("StudentNotifications/{id}/read")
    fun markStudentNotificationAsRead(
        @Header("Authorization")
        authorizationHeader: String,
        @Path("id")
        notificationId: Int
    ): Call<MarkNotificationReadResponse>
    @POST("Students/change-temporary-password")
    fun changeTemporaryPassword(
        @Header("Authorization")
        authorizationHeader: String,
        @Body
        request: ChangeStudentPasswordRequest
    ): Call<ChangeStudentPasswordResponse>
}