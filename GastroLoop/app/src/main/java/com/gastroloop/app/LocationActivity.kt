package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.text.NumberFormat
import java.util.Locale

class LocationActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var restaurantId = -1
    private var categoryId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_location)

        val offerId = intent.getIntExtra("offerId", -1)

        val offer = repository.getFoodOfferById(offerId)

        if (offer == null) {
            Toast.makeText(
                this,
                "Offer not found",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        restaurantId = offer.restaurantId
        categoryId = offer.categoryId

        setupButtons()
        loadRestaurant()
    }

    override fun onResume() {
        super.onResume()

        if (!isFinishing && restaurantId != -1) {
            loadRestaurant()
        }
    }

    // Configure buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.locationBackButton
        ).setOnClickListener {
            finish()
        }

        findViewById<Button>(
            R.id.locationViewOffersButton
        ).setOnClickListener {
            showOffers()
        }
    }

    // Load restaurant information
    private fun loadRestaurant() {

        val restaurant = repository.getRestaurantById(
            restaurantId
        )

        if (restaurant == null || !restaurant.isActive) {

            Toast.makeText(
                this,
                "Restaurant unavailable",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        findViewById<TextView>(
            R.id.locationBannerName
        ).text = restaurant.name

        findViewById<TextView>(
            R.id.locationRestaurantName
        ).text = restaurant.name

        findViewById<TextView>(
            R.id.locationCategory
        ).text = RepositoryProvider.getCategoryName(
            categoryId
        )

        findViewById<TextView>(
            R.id.locationAddress
        ).text = if (restaurant.address.isNotBlank()) {
            restaurant.address
        } else {
            "Address not available"
        }

        val offers = repository.getFoodOffers().filter {
            it.restaurantId == restaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }

        findViewById<TextView>(
            R.id.locationOffersCount
        ).text = "Available offers: ${offers.size}"

        findViewById<Button>(
            R.id.locationViewOffersButton
        ).isEnabled = offers.isNotEmpty()
    }

    // Show restaurant offers
    private fun showOffers() {

        val offers = repository.getFoodOffers().filter {
            it.restaurantId == restaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }

        if (offers.isEmpty()) {

            Toast.makeText(
                this,
                "No offers available",
                Toast.LENGTH_SHORT
            ).show()

            loadRestaurant()
            return
        }

        val names = offers.map {
            "${it.name} - ${formatPrice(it.discountedPrice)}"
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
                finish()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // Format prices
    private fun formatPrice(price: Double): String {

        val formatter = NumberFormat.getNumberInstance(
            Locale.forLanguageTag("es-CR")
        )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }
}