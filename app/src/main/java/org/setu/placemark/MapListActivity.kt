package org.setu.placemark

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isInvisible
import androidx.core.view.isVisible

import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.CopyrightOverlay
import org.setu.placemark.models.PlacemarkModel

import androidx.core.view.doOnLayout
import org.osmdroid.util.BoundingBox
import kotlin.math.roundToInt


class MapListActivity : AppCompatActivity() {
    private lateinit var mapView: MapView

    private lateinit var txtTitle: TextView
    private lateinit var txtDescription: TextView
    private lateinit var imgPlace: ImageView

    private lateinit var editButton: Button

    private var selectedPlacemarkId: Long? = null

    private val editPlacemark =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            loadMarkers()

            val selected = selectedPlacemarkId?.let { AppData.placedMarks.findOne(it) }
            if (selected != null) {
                displayPlace(selected)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map_list)

        val backButton = findViewById<Button>(R.id.mapBackButton)

        backButton.setOnClickListener {
            finish()
        }

        // Initialise views
        mapView = findViewById(R.id.mapList)
        txtTitle = findViewById(R.id.mapTitleText)
        txtDescription = findViewById(R.id.mapDescText)
        imgPlace = findViewById(R.id.mapImageView)

        // Configure OpenStreetMap
        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        // Show map attribution
        mapView.overlays.add(CopyrightOverlay(this))

        editButton = findViewById(R.id.editMapPlaceButton)

        editButton.setOnClickListener {
            val id = selectedPlacemarkId ?: return@setOnClickListener

            val intent = Intent(this, AddEditActivity::class.java)
            intent.putExtra("id", id)
            editPlacemark.launch(intent)
        }
        // Load placemarks
        loadMarkers()
    }

    private fun loadMarkers() {
        mapView.overlays.removeAll { it is Marker }
        val placemarks = AppData.placedMarks.findAll()
        val hasPlacemarks = placemarks.isNotEmpty()
        mapView.isInvisible = !hasPlacemarks
        findViewById<View>(R.id.mapDetails).isVisible = hasPlacemarks
        findViewById<TextView>(R.id.mapEmptyText).isVisible = !hasPlacemarks

        placemarks.forEach { placemark ->
            val marker = Marker(mapView).apply {
                position = GeoPoint(placemark.x, placemark.y)
                title = placemark.title
                snippet = placemark.desc
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ ->
                    displayPlace(placemark)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        if (placemarks.isNotEmpty()) {
            val points = placemarks.map { GeoPoint(it.x, it.y) }

            mapView.doOnLayout {
                mapView.zoomToBoundingBox(BoundingBox.fromGeoPoints(points), false, 40)
            }
        }

        mapView.invalidate()
    }

    private fun displayPlace(placemark: PlacemarkModel) {

        txtTitle.text = placemark.title

        txtDescription.text = placemark.desc

        selectedPlacemarkId = placemark.id

        editButton.isEnabled = true

        if (placemark.imageUri != null) {
            imgPlace.setImageURI(
                Uri.parse(placemark.imageUri)
            )
        } else {
            imgPlace.setImageDrawable(null)
        }
    }


    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onDestroy() {
        mapView.onDetach()
        super.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()

        mapView.tileProvider.clearTileCache()
        mapView.invalidate()
    }
}

