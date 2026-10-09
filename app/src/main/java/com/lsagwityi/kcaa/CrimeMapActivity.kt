package com.lsagwityi.kcaa

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.appbar.MaterialToolbar
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class CrimeMapActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar
    private lateinit var osmMap: MapView
    private lateinit var myLocationOverlay: MyLocationNewOverlay

    private var activeHotspots: List<ApiHotspot> = emptyList()
    private var hasShownNearbyHotspotAlert = false

    private val locationPermissionRequestCode = 4001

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

        Configuration.getInstance().load(
            applicationContext,
            PreferenceManager.getDefaultSharedPreferences(applicationContext)
        )

        setContentView(R.layout.xml_crime_map)

        osmMap = findViewById(R.id.osmMap)

        toolbar=findViewById<MaterialToolbar>(R.id.toolbar)

        toolbar.setNavigationOnClickListener {
            navigateToDashboard()
        }

        setupMap()
        loadHotspotsFromApi()
    }
    private fun navigateToDashboard(){
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags= Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        startActivity(intent)
        finish()
    }

    private fun setupMap() {
        osmMap.setTileSource(TileSourceFactory.MAPNIK)
        osmMap.setMultiTouchControls(true)

        val qwaqwaCampus = GeoPoint(-28.5364, 28.8154)

        osmMap.controller.setZoom(14.0)
        osmMap.controller.setCenter(qwaqwaCampus)

        myLocationOverlay = MyLocationNewOverlay(
            GpsMyLocationProvider(this),
            osmMap
        )

        osmMap.overlays.add(myLocationOverlay)

        val fineLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocationGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocationGranted || coarseLocationGranted) {
            enableMapLocation()
        } else {
            requestPermissions(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                locationPermissionRequestCode
            )
        }
    }

    private fun loadHotspotsFromApi() {
        ApiClient.apiService.getActiveHotspots().enqueue(object : retrofit2.Callback<List<ApiHotspot>> {
            override fun onResponse(
                call: retrofit2.Call<List<ApiHotspot>>,
                response: retrofit2.Response<List<ApiHotspot>>
            ) {
                if (response.isSuccessful) {
                    val hotspots = response.body() ?: emptyList()

                    activeHotspots = hotspots

                    hotspots.forEach { hotspot ->
                        addMarker(
                            title = hotspot.title,
                            description = hotspot.description,
                            latitude = hotspot.latitude,
                            longitude = hotspot.longitude,
                            riskLevel = hotspot.riskLevel
                        )
                    }

                    Toast.makeText(
                        this@CrimeMapActivity,
                        "Loaded ${hotspots.size} active hotspots.",
                        Toast.LENGTH_SHORT
                    ).show()

                    checkCurrentLocationAgainstHotspots()
                } else {
                    Toast.makeText(
                        this@CrimeMapActivity,
                        "Failed to load hotspots. Error: ${response.code()}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

            override fun onFailure(
                call: retrofit2.Call<List<ApiHotspot>>,
                t: Throwable
            ) {
                Toast.makeText(
                    this@CrimeMapActivity,
                    "Unable to load crime hotspots right now. Please check your internet connection and try again.",
                    Toast.LENGTH_LONG
                ).show()
            }
        })
    }

    private fun checkCurrentLocationAgainstHotspots() {
        if (!::myLocationOverlay.isInitialized) {
            return
        }

        if (activeHotspots.isEmpty()) {
            return
        }

        val currentLocation = myLocationOverlay.myLocation ?: return

        checkNearbyHotspots(
            userLatitude = currentLocation.latitude,
            userLongitude = currentLocation.longitude,
            hotspots = activeHotspots
        )
    }

    private fun addMarker(
        title: String,
        description: String,
        latitude: Double,
        longitude: Double,
        riskLevel: String
    ) {
        val marker = Marker(osmMap)
        marker.position = GeoPoint(latitude, longitude)
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        marker.title = title
        marker.snippet = description

        val markerColor = when (riskLevel.uppercase()) {
            "HIGH" -> Color.rgb(142, 28, 46)
            "MEDIUM" -> Color.rgb(245, 158, 11)
            "LOW" -> Color.rgb(34, 197, 94)
            else -> Color.GRAY
        }

        val markerDrawable = GradientDrawable()
        markerDrawable.shape = GradientDrawable.OVAL
        markerDrawable.setColor(markerColor)
        markerDrawable.setSize(40, 40)
        markerDrawable.setStroke(4, Color.WHITE)

        marker.icon = markerDrawable

        osmMap.overlays.add(marker)
        osmMap.invalidate()
    }

    private fun calculateDistanceInMeters(
        userLatitude: Double,
        userLongitude: Double,
        hotspotLatitude: Double,
        hotspotLongitude: Double
    ): Float {
        val results = FloatArray(1)

        Location.distanceBetween(
            userLatitude,
            userLongitude,
            hotspotLatitude,
            hotspotLongitude,
            results
        )

        return results[0]
    }
    private fun checkNearbyHotspots(
        userLatitude: Double,
        userLongitude: Double,
        hotspots: List<ApiHotspot>
    ) {
        val nearbyHotspot = hotspots.firstOrNull { hotspot ->
            val distance = calculateDistanceInMeters(
                userLatitude = userLatitude,
                userLongitude = userLongitude,
                hotspotLatitude = hotspot.latitude,
                hotspotLongitude = hotspot.longitude
            )

            distance <= hotspot.geofenceRadiusMeters
        }

        if (nearbyHotspot != null && !hasShownNearbyHotspotAlert) {
            hasShownNearbyHotspotAlert = true

            Toast.makeText(
                this,
                "Safety alert: You are near ${nearbyHotspot.title}. Please stay alert.",
                Toast.LENGTH_LONG
            ).show()

            KcaaNotificationHelper.showHotspotWarningNotification(
                context = this,
                hotspotTitle = nearbyHotspot.title
            )
        }
    }
    private fun enableMapLocation() {
        myLocationOverlay.enableMyLocation()

        myLocationOverlay.runOnFirstFix {
            runOnUiThread {
                Toast.makeText(
                    this,
                    "Location found. Checking nearby hotspots...",
                    Toast.LENGTH_SHORT
                ).show()

                checkCurrentLocationAgainstHotspots()
            }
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
                enableMapLocation()
            } else {
                Toast.makeText(
                    this,
                    "Location permission is needed for nearby hotspot alerts.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    override fun onResume() {
        super.onResume()
        osmMap.onResume()

        if (::myLocationOverlay.isInitialized) {
            myLocationOverlay.enableMyLocation()
        }
    }

    override fun onPause() {
        super.onPause()
        osmMap.onPause()

        if (::myLocationOverlay.isInitialized) {
            myLocationOverlay.disableMyLocation()
        }
    }
}