package com.lsagwityi.kcaa

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

class ProfileActivity : AppCompatActivity() {
    private lateinit var toolbar: MaterialToolbar
    private lateinit var txtProfileInitials: TextView
    private lateinit var txtProfileName: TextView
    private lateinit var txtProfileEmail: TextView
    private lateinit var txtProfileRole: TextView
    private lateinit var txtProfileSafetyStatus: TextView
    private lateinit var btnProfileLogout: Button
    private lateinit var txtProfileStudentNumber: TextView
    private lateinit var txtProfileResidence: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
        val isLoggedIn = sharedPreferences.getBoolean("isLoggedIn", false)
        val token = sharedPreferences.getString("authToken", "")

        if (!isLoggedIn || token.isNullOrEmpty()) {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }

        setContentView(R.layout.xml_profile)

        txtProfileInitials = findViewById(R.id.txtProfileInitials)
        txtProfileName = findViewById(R.id.txtProfileName)
        txtProfileEmail = findViewById(R.id.txtProfileEmail)
        txtProfileRole = findViewById(R.id.txtProfileRole)
        txtProfileSafetyStatus = findViewById(R.id.txtProfileSafetyStatus)
        btnProfileLogout = findViewById(R.id.btnProfileLogout)
        txtProfileStudentNumber = findViewById(R.id.txtProfileStudentNumber)
        txtProfileResidence = findViewById(R.id.txtProfileResidence)

        val firstName = sharedPreferences.getString("firstName", "") ?: ""
        val surname = sharedPreferences.getString("surname", "") ?: ""
        val fullName = sharedPreferences.getString("studentName", "") ?: ""
        val email = sharedPreferences.getString("registeredEmail", "") ?: ""
        val role = sharedPreferences.getString("studentRole", "Student") ?: "Student"
        val studentNumber = sharedPreferences.getString("studentNumber", "") ?: ""
        val residenceLocation = sharedPreferences.getString("residenceLocation", "") ?: ""

        val displayName = if (fullName.isNotEmpty()) {
            fullName
        } else {
            "$firstName $surname".trim()
        }

        txtProfileName.text = if (displayName.isNotEmpty()) displayName else "Name not available"
        txtProfileEmail.text = if (email.isNotEmpty()) email else "Email not available"
        txtProfileRole.text = "Role: $role"
        txtProfileStudentNumber.text = "Student Number: ${if (studentNumber.isNotEmpty()) studentNumber else "Not available"}"
        txtProfileResidence.text = "Residence or Location: ${if (residenceLocation.isNotEmpty()) residenceLocation else "Not available"}"
        txtProfileSafetyStatus.text = "Safety Monitoring: Active"
        txtProfileInitials.text = getInitials(displayName)

        toolbar=findViewById<MaterialToolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener {
            navigateToDashboard()
        }

        btnProfileLogout.setOnClickListener {
            sharedPreferences.edit()
                .clear()
                .commit()

            KcaaNotificationHelper.cancelSafetyNotification(this)
            stopService(Intent(this, SafetyService::class.java))

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
    private fun navigateToDashboard(){
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags= Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }

    private fun getInitials(fullName: String): String {
        val parts = fullName.trim()
            .split(" ")
            .filter { it.isNotEmpty() }

        if (parts.isEmpty()) {
            return "ST"
        }

        if (parts.size == 1) {
            return parts[0].take(2).uppercase()
        }

        return "${parts[0].take(1)}${parts[1].take(1)}".uppercase()
    }
}