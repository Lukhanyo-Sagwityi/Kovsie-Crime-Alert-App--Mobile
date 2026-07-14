package com.lsagwityi.kcaa

import android.Manifest
import android.annotation.SuppressLint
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

    private val locationPermissionRequestCode = 2001

    private val panicRunnable = Runnable {
        if (isHoldingVolumeButton && !panicAlreadyTriggered) {
            triggerPanicAlert("Volume button held for 3 seconds")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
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

        val studentName = sharedPreferences.getString("studentName", "Unknown")
        val studentSurname = sharedPreferences.getString("studentSurname", "Unknown")
        val studentNumber = sharedPreferences.getString("studentNumber", "Unknown")
        val studentEmail = sharedPreferences.getString("registeredEmail", "Unknown")
        val studentLocation = sharedPreferences.getString("studentLocation", "Unknown")

        txtPanicStatus.text = "Status: Emergency alert triggered"

        val alertMessage = if (currentLocation != null) {
            """
            Panic Alert Prepared
            
            Student: $studentName $studentSurname
            Student No: $studentNumber
            Email: $studentEmail
            Residence/Location: $studentLocation
            Trigger: $triggerMethod
            Latitude: ${currentLocation.latitude}
            Longitude: ${currentLocation.longitude}
            """.trimIndent()
        } else {
            """
            Panic Alert Prepared
            
            Student: $studentName $studentSurname
            Student No: $studentNumber
            Email: $studentEmail
            Residence/Location: $studentLocation
            Trigger: $triggerMethod
            GPS: Current location unavailable
            """.trimIndent()
        }

        Toast.makeText(this, alertMessage, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(panicRunnable)
    }
}