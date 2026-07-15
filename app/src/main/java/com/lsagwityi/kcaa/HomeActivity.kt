package com.lsagwityi.kcaa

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
                .putBoolean("isLoggedIn", false)
                .commit()

            KcaaNotificationHelper.cancelSafetyNotification(this)

            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        }
    }
}