package com.lsagwityi.kcaa

import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class HomeActivity : AppCompatActivity() {

    private lateinit var btnCrimeMap: Button
    private lateinit var btnPanic: Button
    private lateinit var txtWelcome: TextView
    private lateinit var txtLogout: TextView



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val sharedPreference = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
        val isLoggedIn = sharedPreference.getBoolean("isLoggedIn", false)
        val token = sharedPreference.getString("authToken", "")

        if (!isLoggedIn || token.isNullOrEmpty()) {
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
            return
        }
        setContentView(R.layout.xml_homepage)

        btnCrimeMap = findViewById(R.id.btnCrimeMap)
        btnPanic = findViewById(R.id.btnPanic)
        txtLogout = findViewById(R.id.txtLogout)
        txtWelcome = findViewById(R.id.txtWelcome)

        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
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
            val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)

            sharedPreferences.edit()
                .clear()
                .commit()

            KcaaNotificationHelper.cancelSafetyNotification(this)

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}