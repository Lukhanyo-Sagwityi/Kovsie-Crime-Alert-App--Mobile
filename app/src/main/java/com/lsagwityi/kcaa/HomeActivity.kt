package com.lsagwityi.kcaa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class HomeActivity : AppCompatActivity() {

    private lateinit var btnPanic: Button
    private lateinit var txtWelcome: TextView
    private lateinit var txtLogout: TextView
    private lateinit var txtSafetyStatus: TextView

    private lateinit var cardEmergencyServices: LinearLayout
    private lateinit var cardCampusSecurity: LinearLayout
    private lateinit var cardCrimeMap: LinearLayout
    private lateinit var navMap: LinearLayout
    private lateinit var navProfile: LinearLayout

    private val locationPermissionRequestCode = 5001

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

        setContentView(R.layout.xml_homepage)

        btnPanic = findViewById(R.id.btnPanic)
        txtWelcome = findViewById(R.id.txtWelcome)
        txtLogout = findViewById(R.id.txtLogout)
        txtSafetyStatus = findViewById(R.id.txtSafetyStatus)

        cardEmergencyServices = findViewById(R.id.cardEmergencyServices)
        cardCampusSecurity = findViewById(R.id.cardCampusSecurity)
        cardCrimeMap = findViewById(R.id.cardCrimeMap)
        navMap = findViewById(R.id.navMap)
        navProfile = findViewById(R.id.navProfile)

        val studentName = sharedPreferences.getString("studentName", "Student")
        txtWelcome.text = "Welcome back, $studentName"
        txtSafetyStatus.text = "Safety Monitoring Active"

        requestLocationPermissionThenStartService()

        btnPanic.setOnClickListener {
            val intent = Intent(this, PanicActivity::class.java)
            startActivity(intent)
        }

        cardCrimeMap.setOnClickListener {
            openCrimeMap()
        }

        navMap.setOnClickListener {
            openCrimeMap()
        }

        cardEmergencyServices.setOnClickListener {
            val intent = Intent(Intent.ACTION_DIAL)
            intent.data = Uri.parse("tel:10111")
            startActivity(intent)
        }

        cardCampusSecurity.setOnClickListener {
            Toast.makeText(
                this,
                "Campus security contact will be added here.",
                Toast.LENGTH_LONG
            ).show()
        }

        navProfile.setOnClickListener {
            val intent = Intent(this, ProfileActivity::class.java)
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

    private fun openCrimeMap() {
        val intent = Intent(this, CrimeMapActivity::class.java)
        startActivity(intent)
    }

    private fun requestLocationPermissionThenStartService() {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocationGranted || coarseLocationGranted) {
            startSafetyServiceSafely()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                locationPermissionRequestCode
            )
        }
    }

    private fun startSafetyServiceSafely() {
        try {
            val serviceIntent = Intent(this, SafetyService::class.java)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (exception: SecurityException) {
            Toast.makeText(
                this,
                "Location permission is needed for hotspot safety alerts.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == locationPermissionRequestCode) {
            val permissionGranted = grantResults.isNotEmpty() &&
                    grantResults.any { it == PackageManager.PERMISSION_GRANTED }

            if (permissionGranted) {
                startSafetyServiceSafely()
            } else {
                Toast.makeText(
                    this,
                    "Location permission is needed for hotspot safety alerts.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}