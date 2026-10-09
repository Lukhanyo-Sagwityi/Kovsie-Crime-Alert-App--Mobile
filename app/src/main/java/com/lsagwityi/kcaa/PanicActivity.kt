package com.lsagwityi.kcaa

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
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
import com.google.android.material.appbar.MaterialToolbar

class PanicActivity : AppCompatActivity() {

    private lateinit var btnSendPanic: Button
    private lateinit var txtPanicStatus: TextView
    private lateinit var toolbar: MaterialToolbar
    private lateinit var locationManager: LocationManager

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
        val sharedPreferences =
            getSharedPreferences("KCAA_PREFS", MODE_PRIVATE)

        val isLoggedIn =
            sharedPreferences.getBoolean("isLoggedIn", false)

        val token =
            sharedPreferences.getString("authToken", "")

        if (!isLoggedIn || token.isNullOrEmpty()) {
            val intent = Intent(
                this,
                LoginActivity::class.java
            )

            intent.flags =
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
            return
        }

        super.onCreate(savedInstanceState)
        setContentView(R.layout.xml_panic)

        locationManager =
            getSystemService(LOCATION_SERVICE) as LocationManager

        btnSendPanic = findViewById(R.id.btnSendPanic)
        txtPanicStatus = findViewById(R.id.txtPanicStatus)
        toolbar = findViewById(R.id.toolbar)

        toolbar.setNavigationOnClickListener {
            navigateToDashboard()
        }

        btnSendPanic.setOnClickListener {
            triggerPanicAlert("In-app panic button pressed")
        }

        requestLocationPermissionIfNeeded()
    }

    private fun navigateToDashboard() {
        val intent = Intent(
            this,
            HomeActivity::class.java
        )

        intent.flags =
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP

        startActivity(intent)
        finish()
    }

    private fun requestLocationPermissionIfNeeded() {
        val fineLocationGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted =
            ContextCompat.checkSelfPermission(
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
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == locationPermissionRequestCode) {
            val locationGranted =
                grantResults.any {
                    it == PackageManager.PERMISSION_GRANTED
                }

            if (locationGranted) {
                Toast.makeText(
                    this,
                    "Location permission granted",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Location permission is needed for panic alerts",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?
    ): Boolean {
        if (
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        ) {
            if (!isHoldingVolumeButton) {
                isHoldingVolumeButton = true
                panicAlreadyTriggered = false

                txtPanicStatus.text =
                    "Status: Hold volume button to trigger alert..."

                handler.postDelayed(
                    panicRunnable,
                    holdDuration
                )
            }

            return true
        }

        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent?
    ): Boolean {
        if (
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        ) {
            isHoldingVolumeButton = false
            handler.removeCallbacks(panicRunnable)

            if (!panicAlreadyTriggered) {
                txtPanicStatus.text =
                    "Status: Panic alert cancelled"
            }

            return true
        }

        return super.onKeyUp(keyCode, event)
    }

    private fun triggerPanicAlert(
        triggerMethod: String
    ) {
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

        txtPanicStatus.text =
            "Status: Getting current GPS location..."

        getFreshLocation { currentLocation ->
            preparePanicAlert(
                triggerMethod,
                currentLocation
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun getFreshLocation(
        onLocationReady: (Location?) -> Unit
    ) {
        val fineLocationGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted =
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocationGranted && !coarseLocationGranted) {
            requestLocationPermissionIfNeeded()
            onLocationReady(null)
            return
        }

        val provider =
            when {
                fineLocationGranted &&
                        locationManager.isProviderEnabled(
                            LocationManager.GPS_PROVIDER
                        ) -> {
                    LocationManager.GPS_PROVIDER
                }

                locationManager.isProviderEnabled(
                    LocationManager.NETWORK_PROVIDER
                ) -> {
                    LocationManager.NETWORK_PROVIDER
                }

                else -> null
            }

        if (provider == null) {
            onLocationReady(null)
            return
        }

        var completed = false

        lateinit var locationListener: LocationListener

        val timeoutRunnable = Runnable {
            if (!completed) {
                completed = true

                locationManager.removeUpdates(
                    locationListener
                )

                val lastKnownLocation =
                    try {
                        locationManager.getLastKnownLocation(
                            provider
                        )
                    } catch (_: SecurityException) {
                        null
                    }

                onLocationReady(lastKnownLocation)
            }
        }

        locationListener =
            LocationListener { location ->
                if (!completed) {
                    completed = true

                    handler.removeCallbacks(
                        timeoutRunnable
                    )

                    locationManager.removeUpdates(
                        locationListener
                    )

                    onLocationReady(location)
                }
            }

        try {
            locationManager.requestLocationUpdates(
                provider,
                0L,
                0f,
                locationListener,
                Looper.getMainLooper()
            )

            handler.postDelayed(
                timeoutRunnable,
                10000L
            )
        } catch (_: SecurityException) {
            handler.removeCallbacks(
                timeoutRunnable
            )

            onLocationReady(null)
        } catch (_: IllegalArgumentException) {
            handler.removeCallbacks(
                timeoutRunnable
            )

            onLocationReady(null)
        }
    }

    private fun preparePanicAlert(
        triggerMethod: String,
        currentLocation: Location?
    ) {
        val sharedPreferences =
            getSharedPreferences(
                "KCAA_PREFS",
                MODE_PRIVATE
            )

        val token =
            sharedPreferences.getString(
                "authToken",
                ""
            )

        if (token.isNullOrEmpty()) {
            txtPanicStatus.text =
                "Status: You must log in before sending a panic alert"

            Toast.makeText(
                this,
                "Please log in again before sending a panic alert.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        isSendingPanicAlert = true
        btnSendPanic.isEnabled = false

        txtPanicStatus.text =
            "Status: Sending emergency alert..."

        val request =
            CreatePanicAlertRequest(
                latitude = currentLocation?.latitude,
                longitude = currentLocation?.longitude,
                triggerMethod = triggerMethod
            )

        ApiClient.apiService.createPanicAlert(
            authorizationHeader = "Bearer $token",
            request = request
        ).enqueue(
            object :
                retrofit2.Callback<CreatePanicAlertResponse> {

                override fun onResponse(
                    call: retrofit2.Call<CreatePanicAlertResponse>,
                    response: retrofit2.Response<CreatePanicAlertResponse>
                ) {
                    isSendingPanicAlert = false
                    btnSendPanic.isEnabled = true

                    if (response.isSuccessful) {
                        val panicResponse =
                            response.body()

                        if (
                            panicResponse != null &&
                            panicResponse.panicAlertId > 0
                        ) {
                            val trackingIntent =
                                Intent(
                                    this@PanicActivity,
                                    PanicTrackingService::class.java
                                ).apply {
                                    putExtra(
                                        PanicTrackingService.EXTRA_PANIC_ALERT_ID,
                                        panicResponse.panicAlertId
                                    )
                                }

                            ContextCompat.startForegroundService(
                                this@PanicActivity,
                                trackingIntent
                            )

                            txtPanicStatus.text =
                                "Status: Emergency alert sent - live location sharing active"

                            Toast.makeText(
                                this@PanicActivity,
                                "Emergency alert sent. Live location sharing is active.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            txtPanicStatus.text =
                                "Status: Emergency alert sent, but live tracking could not start"

                            Toast.makeText(
                                this@PanicActivity,
                                "Emergency alert sent, but live location sharing could not start.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    } else {
                        txtPanicStatus.text =
                            "Status: Failed to send alert"

                        Toast.makeText(
                            this@PanicActivity,
                            "Failed to send panic alert. Error: ${response.code()}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(
                    call: retrofit2.Call<CreatePanicAlertResponse>,
                    t: Throwable
                ) {
                    isSendingPanicAlert = false
                    btnSendPanic.isEnabled = true

                    txtPanicStatus.text =
                        "Status: Unable to send alert"

                    Toast.makeText(
                        this@PanicActivity,
                        "Unable to send panic alert right now. Please call campus security directly if you are in danger.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        )
    }

    override fun onDestroy() {
        super.onDestroy()

        handler.removeCallbacks(
            panicRunnable
        )
    }
}