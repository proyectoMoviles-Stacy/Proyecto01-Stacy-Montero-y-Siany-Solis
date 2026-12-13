package com.gastroloop.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.CancellationSignal
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.CircleOptions
import java.util.Locale

class OffersMapActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private lateinit var mapView: MapView

    private var googleMap: GoogleMap? = null

    private var selectedRestaurantId = -1

    private var userLocation: LatLng? = null

    private var nearbyOnly = false

    private val searchRadius = 5000.0

    private var locationRequest: CancellationSignal? = null

    // Request location permissions
    private val permissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { permissions ->

            val fineLocation =
                permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

            val coarseLocation =
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (fineLocation || coarseLocation) {

                getCurrentLocation()

            } else {

                Toast.makeText(
                    this,
                    "Location permission denied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_offers_map)

        mapView = findViewById(R.id.restaurantsMap)

        mapView.onCreate(savedInstanceState)

        // Load the map
        mapView.getMapAsync { map ->

            googleMap = map

            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(9.9760, -84.8340),
                    14f
                )
            )

            showRestaurants(map)

            map.setOnMarkerClickListener { marker ->

                val restaurantId = marker.tag as? Int

                if (restaurantId != null) {

                    selectedRestaurantId = restaurantId

                    showInformation()
                }

                false
            }
        }

        setupButtons()
    }

    // Configure buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.mapBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<View>(
            R.id.mapViewOffersButton
        ).setOnClickListener {

            showOffers()
        }

        findViewById<View>(
            R.id.myLocationButton
        ).setOnClickListener {

            checkLocationPermission()
        }

        findViewById<View>(
            R.id.showAllButton
        ).setOnClickListener {

            showAllRestaurants()
        }
    }

    // Check location permissions
    private fun checkLocationPermission() {

        val fineLocation = checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = checkSelfPermission(
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineLocation || coarseLocation) {

            getCurrentLocation()

        } else {

            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Get the current device location
    @SuppressLint("MissingPermission")
    private fun getCurrentLocation() {

        val map = googleMap

        if (map == null) {

            Toast.makeText(
                this,
                "Map is loading",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val manager = getSystemService(
            LOCATION_SERVICE
        ) as LocationManager

        val fineLocation = checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation = checkSelfPermission(
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineLocation && !coarseLocation) {
            return
        }

        if (!manager.isLocationEnabled) {

            Toast.makeText(
                this,
                "Please enable device location",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val provider = when {

            fineLocation &&
                    manager.isProviderEnabled(
                        LocationManager.GPS_PROVIDER
                    ) -> LocationManager.GPS_PROVIDER

            manager.isProviderEnabled(
                LocationManager.NETWORK_PROVIDER
            ) -> LocationManager.NETWORK_PROVIDER

            else -> {

                Toast.makeText(
                    this,
                    "Location is unavailable",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }
        }

        findViewById<TextView>(
            R.id.mapStatusText
        ).text = "Finding your location..."

        locationRequest?.cancel()

        val request = CancellationSignal()

        locationRequest = request

        manager.getCurrentLocation(
            provider,
            request,
            mainExecutor
        ) { location ->

            if (locationRequest === request) {

                locationRequest = null

                if (location != null) {

                    userLocation = LatLng(
                        location.latitude,
                        location.longitude
                    )

                    nearbyOnly = true

                    selectedRestaurantId = -1

                    map.isMyLocationEnabled = true

                    showRestaurants(map)

                    showInformation()

                    map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            userLocation!!,
                            12f
                        )
                    )

                } else {

                    findViewById<TextView>(
                        R.id.mapStatusText
                    ).text = "Could not find your location"

                    Toast.makeText(
                        this,
                        "Please try again",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Get restaurant coordinates
    private fun getLocation(id: Int): LatLng? {

        if (id == 1) {
            return LatLng(9.9760, -84.8340)
        }

        if (id == 101) {
            return LatLng(9.9780, -84.8320)
        }

        if (id == 102) {
            return LatLng(9.9730, -84.8360)
        }

        return null
    }

    // Calculate distance in meters
    private fun calculateDistance(
        start: LatLng,
        end: LatLng
    ): Float {

        val result = FloatArray(1)

        Location.distanceBetween(
            start.latitude,
            start.longitude,
            end.latitude,
            end.longitude,
            result
        )

        return result[0]
    }

    // Show restaurants on the map
    private fun showRestaurants(map: GoogleMap) {

        map.clear()

        var restaurantCount = 0

        val currentLocation = userLocation

        // Draw the search area
        if (nearbyOnly && currentLocation != null) {

            map.addCircle(
                CircleOptions()
                    .center(currentLocation)
                    .radius(searchRadius)
                    .strokeColor(0xFFC45C42.toInt())
                    .strokeWidth(3f)
                    .fillColor(0x22C45C42)
            )
        }

        for (restaurant in repository.getRestaurants()) {

            val offers = repository.getFoodOffers().filter {

                it.restaurantId == restaurant.id &&
                        it.isAvailable &&
                        it.quantityAvailable > 0
            }

            val location = getLocation(restaurant.id)

            if (location == null ||
                !restaurant.isActive ||
                offers.isEmpty()
            ) {
                continue
            }

            // Filter nearby restaurants
            if (nearbyOnly && currentLocation != null) {

                val distance = calculateDistance(
                    currentLocation,
                    location
                )

                if (distance > searchRadius) {
                    continue
                }
            }

            val price = offers.minOf {

                it.discountedPrice
            }

            val marker = map.addMarker(
                MarkerOptions()
                    .position(location)
                    .title(restaurant.name)
                    .snippet("From ₡$price")
            )

            marker?.tag = restaurant.id

            restaurantCount++
        }

        val statusText = findViewById<TextView>(
            R.id.mapStatusText
        )

        if (nearbyOnly) {

            statusText.text =
                "$restaurantCount restaurants within 5 km"

        } else {

            statusText.text =
                "$restaurantCount available restaurants"
        }
    }

    // Show all available restaurants
    private fun showAllRestaurants() {

        locationRequest?.cancel()

        locationRequest = null

        nearbyOnly = false

        selectedRestaurantId = -1

        val map = googleMap ?: return

        showRestaurants(map)

        showInformation()

        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(9.9760, -84.8340),
                14f
            )
        )
    }

    // Show selected restaurant information
    private fun showInformation() {

        val restaurant = repository.getRestaurantById(
            selectedRestaurantId
        )

        val offers = repository.getFoodOffers().filter {

            it.restaurantId == selectedRestaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }

        val card = findViewById<View>(
            R.id.mapRestaurantCard
        )

        if (restaurant == null ||
            !restaurant.isActive ||
            offers.isEmpty()
        ) {

            card.visibility = View.GONE

            return
        }

        val price = offers.minOf {

            it.discountedPrice
        }

        val quantity = offers.sumOf {

            it.quantityAvailable
        }

        card.visibility = View.VISIBLE

        findViewById<TextView>(
            R.id.mapRestaurantName
        ).text = restaurant.name

        findViewById<TextView>(
            R.id.mapRestaurantAddress
        ).text = "Demo location"

        findViewById<TextView>(
            R.id.mapAvailableOffers
        ).text =
            "${offers.size} offers - $quantity available units"

        findViewById<TextView>(
            R.id.mapOfferPrice
        ).text = "From ₡$price"

        val distanceText = findViewById<TextView>(
            R.id.mapRestaurantDistance
        )

        val currentLocation = userLocation

        val restaurantLocation = getLocation(
            restaurant.id
        )

        // Display restaurant distance
        if (currentLocation != null &&
            restaurantLocation != null
        ) {

            val distance = calculateDistance(
                currentLocation,
                restaurantLocation
            )

            val kilometers = distance / 1000.0

            distanceText.visibility = View.VISIBLE

            distanceText.text = String.format(
                Locale.US,
                "%.2f km from your location",
                kilometers
            )

        } else {

            distanceText.visibility = View.GONE
        }
    }

    // Show available offers
    private fun showOffers() {

        val offers = repository.getFoodOffers().filter {

            it.restaurantId == selectedRestaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }

        if (offers.isEmpty()) {

            showInformation()

            return
        }

        val names = offers.map {

            "${it.name} - ₡${it.discountedPrice}"

        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Available offers")
            .setItems(names) { _, position ->

                val intent = Intent(
                    this,
                    FoodDetailActivity::class.java
                )

                intent.putExtra(
                    "offerId",
                    offers[position].id
                )

                startActivity(intent)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Map lifecycle
    override fun onStart() {

        super.onStart()

        mapView.onStart()
    }

    override fun onResume() {

        super.onResume()

        mapView.onResume()

        val map = googleMap

        if (map != null) {

            showRestaurants(map)

            showInformation()
        }
    }

    override fun onPause() {

        locationRequest?.cancel()

        locationRequest = null

        mapView.onPause()

        super.onPause()
    }

    override fun onStop() {

        mapView.onStop()

        super.onStop()
    }

    override fun onDestroy() {

        mapView.onDestroy()

        super.onDestroy()
    }

    override fun onLowMemory() {

        super.onLowMemory()

        mapView.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {

        super.onSaveInstanceState(outState)

        mapView.onSaveInstanceState(outState)
    }
}