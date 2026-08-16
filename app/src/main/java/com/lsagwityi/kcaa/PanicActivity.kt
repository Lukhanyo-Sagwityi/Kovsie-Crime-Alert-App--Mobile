package com.lsagwityi.kcaa

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

class PanicActivity : AppCompatActivity() {

    private lateinit var txtBackHome: TextView
    private lateinit var btnSendPanic: Button
    private lateinit var txtPanicStatus: TextView
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private val holdDuration: Long = 3000
    private val handler = Handler(Looper.getMainLooper())

    private var isHoldingVolumeButton = false
    private var panicAlreadyTriggered = false
    private var isSendingPanicAlert = false

    private val locationPermissionRequestCode = 2001

    private val panicRunnable = Runnable {
        if (isHoldingVolumeButton && !panicAlreadyTriggered) {
            triggerPanicAlert("Volume button held for 3 seconds")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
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
        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_panic)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        txtBackHome = findViewById(R.id.txtBackHome)
        btnSendPanic = findViewById(R.id.btnSendPanic)
        txtPanicStatus = findViewById(R.id.txtPanicStatus)

        txtBackHome.setOnClickListener {
            finish()
        }

        btnSendPanic.setOnClickListener {
            triggerPanicAlert("In-app panic button pressed")
        }

        requestLocationPermissionIfNeeded()
    }

    private fun requestLocationPermissionIfNeeded() {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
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

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)

        if (requestCode == locationPermissionRequestCode) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Location permission granted", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Location permission is needed for panic alerts", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {

            if (!isHoldingVolumeButton) {
                isHoldingVolumeButton = true
                panicAlreadyTriggered = false

                txtPanicStatus.text = "Status: Hold volume button to trigger alert..."
                handler.postDelayed(panicRunnable, holdDuration)
            }

            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {

            isHoldingVolumeButton = false
            handler.removeCallbacks(panicRunnable)

            if (!panicAlreadyTriggered) {
                txtPanicStatus.text = "Status: Panic alert cancelled"
            }

            return true
        }

        return super.onKeyUp(keyCode, event)
    }

    private fun triggerPanicAlert(triggerMethod: String) {
        if (isSendingPanicAlert) {
            Toast.makeText(
                this,
                "Panic alert is already being sent.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        panicAlreadyTriggered = true
        isHoldingVolumeButton = false
        handler.removeCallbacks(panicRunnable)

        txtPanicStatus.text = "Status: Getting current GPS location..."

        getFreshLocation { currentLocation ->
            preparePanicAlert(triggerMethod, currentLocation)
        }
    }

    @SuppressLint("MissingPermission")
    private fun getFreshLocation(onLocationReady: (Location?) -> Unit) {
        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            requestLocationPermissionIfNeeded()
            onLocationReady(null)
            return
        }

        val cancellationTokenSource = CancellationTokenSource()

        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            onLocationReady(location)
        }.addOnFailureListener {
            onLocationReady(null)
        }
    }

    private fun preparePanicAlert(triggerMethod: String, currentLocation: Location?) {
        val sharedPreferences = getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)
        val token = sharedPreferences.getString("authToken", "")

        if (token.isNullOrEmpty()) {
            txtPanicStatus.text = "Status: You must log in before sending a panic alert"

            Toast.makeText(
                this,
                "Please log in again before sending a panic alert.",
                Toast.LENGTH_LONG
            ).show()

            return
        }
        isSendingPanicAlert = true
        btnSendPanic.isEnabled = false

        txtPanicStatus.text = "Status: Sending emergency alert..."

        val request = CreatePanicAlertRequest(
            latitude = currentLocation?.latitude,
            longitude = currentLocation?.longitude,
            triggerMethod = triggerMethod
        )

        ApiClient.apiService.createPanicAlert(
            authorizationHeader = "Bearer $token",
            request = request
        ).enqueue(object : retrofit2.Callback<Any> {
            override fun onResponse(
                call: retrofit2.Call<Any>,
                response: retrofit2.Response<Any>
            ) {
                isSendingPanicAlert = false
                btnSendPanic.isEnabled = true

                if (response.isSuccessful) {
                    txtPanicStatus.text = "Status: Emergency alert sent successfully"

                    Toast.makeText(
                        this@PanicActivity,
                        "Emergency alert sent to campus security.",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    txtPanicStatus.text = "Status: Failed to send alert"

                    Toast.makeText(
                        this@PanicActivity,
                        "Failed to send panic alert. Error: ${response.code()}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onFailure(
                call: retrofit2.Call<Any>,
                t: Throwable
            ) {
                isSendingPanicAlert = false
                btnSendPanic.isEnabled = true

                txtPanicStatus.text = "Status: Connection failed"

                Toast.makeText(
                    this@PanicActivity,
                    "Connection failed: ${t.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(panicRunnable)
    }
}