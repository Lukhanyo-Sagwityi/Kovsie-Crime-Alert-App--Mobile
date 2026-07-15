package com.lsagwityi.kcaa

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class CrimeMapActivity : AppCompatActivity() {

    private lateinit var txtBackHome: TextView
    private lateinit var osmMap: MapView
    private lateinit var myLocationOverlay: MyLocationNewOverlay

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Configuration.getInstance().load(
            applicationContext,
            PreferenceManager.getDefaultSharedPreferences(applicationContext)
        )

        setContentView(R.layout.xml_crime_map)

        txtBackHome = findViewById(R.id.txtBackHome)
        osmMap = findViewById(R.id.osmMap)

        txtBackHome.setOnClickListener {
            finish()
        }

        setupMap()
        addHotspotMarkers()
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

        myLocationOverlay.enableMyLocation()
        osmMap.overlays.add(myLocationOverlay)
    }
    private fun addHotspotMarkers() {
        val hotspots = listOf(
            Hotspot(
                title = "High Risk Area",
                description = "High number of reported incidents. Avoid travelling alone.",
                latitude = -28.5364,
                longitude = 28.8154,
                riskLevel = "HIGH"
            ),
            Hotspot(
                title = "Medium Risk Area",
                description = "Some incidents reported. Use caution.",
                latitude = -28.5400,
                longitude = 28.8200,
                riskLevel = "MEDIUM"
            ),
            Hotspot(
                title = "Low Risk Area",
                description = "Lower incident activity reported.",
                latitude = -28.5320,
                longitude = 28.8100,
                riskLevel = "LOW"
            )
        )

        hotspots.forEach { hotspot ->
            addMarker(
                title = hotspot.title,
                description = hotspot.description,
                latitude = hotspot.latitude,
                longitude = hotspot.longitude,
                riskLevel = hotspot.riskLevel
            )
        }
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

        val markerColor = when (riskLevel) {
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