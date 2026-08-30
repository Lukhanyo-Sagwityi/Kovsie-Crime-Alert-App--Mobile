package com.lsagwityi.kcaa

data class RegisterStudentRequest(
    val studentNumber: String,
    val firstName: String,
    val surname: String,
    val studentEmail: String,
    val idNumber: String,
    val residenceLocation: String,
    val password: String
)

data class LoginStudentRequest(
    val studentEmail: String,
    val password: String
)

data class AuthResponse(
    val message: String,
    val token: String,
    val studentId: Int,
    val studentNumber: String,
    val firstName: String,
    val surname: String,
    val studentEmail: String,
    val residenceLocation: String
)

data class CreatePanicAlertRequest(
    val latitude: Double?,
    val longitude: Double?,
    val triggerMethod: String
)

data class ApiHotspot(
    val hotspotId: Int,
    val title: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val riskLevel: String,
    val isActive: Boolean,
    val createdAt: String?
)