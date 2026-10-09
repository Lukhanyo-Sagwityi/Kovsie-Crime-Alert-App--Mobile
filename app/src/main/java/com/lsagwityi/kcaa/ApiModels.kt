package com.lsagwityi.kcaa

data class RegisterStudentRequest(
    val studentNumber: String,
    val firstName: String,
    val surname: String,
    val studentEmail: String,
    val idNumber: String,
    val residenceLocation: String,
    val password: String,
    val termsAccepted: Boolean,
    val termsVersion: String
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
    val residenceLocation: String,
    val mustChangePassword: Boolean = false
)
data class CreatePanicAlertRequest(
    val latitude: Double?,
    val longitude: Double?,
    val triggerMethod: String
)

data class CreatePanicAlertResponse(
    val message: String,
    val panicAlertId: Int,
    val studentId: Int,
    val latitude: Double?,
    val longitude: Double?,
    val triggerMethod: String,
    val alertStatus: String,
    val createdAt: String
)

data class UpdatePanicAlertLocationRequest(
    val latitude: Double,
    val longitude: Double
)

data class UpdatePanicAlertLocationResponse(
    val message: String,
    val panicAlertId: Int,
    val latitude: Double?,
    val longitude: Double?,
    val updatedAt: String
)

data class ApiHotspot(
    val hotspotId: Int,
    val title: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val riskLevel: String,
    val geofenceRadiusMeters: Double = 200.0
)
data class StudentNotification(
    val studentNotificationId: Int,
    val title: String,
    val message: String,
    val notificationType: String,
    val isRead: Boolean,
    val createdAt: String
)
data class MarkNotificationReadResponse(
    val message: String
)
data class ChangeStudentPasswordRequest(
    val newPassword: String
)

data class ChangeStudentPasswordResponse(
    val message: String
)