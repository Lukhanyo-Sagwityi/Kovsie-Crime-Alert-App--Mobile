package com.lsagwityi.kcaa

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var btnCrimeMap: Button
    private lateinit var btnPanic: Button
    private lateinit var txtWelcome: TextView
    private lateinit var txtLogout: TextView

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

        startSafetyService()

        setContentView(R.layout.xml_homepage)

        btnCrimeMap = findViewById(R.id.btnCrimeMap)
        btnPanic = findViewById(R.id.btnPanic)
        txtLogout = findViewById(R.id.txtLogout)
        txtWelcome = findViewById(R.id.txtWelcome)

        val studentName = sharedPreferences.getString("studentName", "Student")

        txtWelcome.text = "Welcome back, $studentName"

        btnCrimeMap.setOnClickListener {
            val intent = Intent(this, CrimeMapActivity::class.java)
            startActivity(intent)
        }

        btnPanic.setOnClickListener {
            val intent = Intent(this, PanicActivity::class.java)
            startActivity(intent)
        }

        txtLogout.setOnClickListener {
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

    private fun startSafetyService() {
        val serviceIntent = Intent(this, SafetyService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }
}