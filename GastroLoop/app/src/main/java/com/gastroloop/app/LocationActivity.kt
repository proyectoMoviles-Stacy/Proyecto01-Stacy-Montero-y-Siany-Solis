package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.gastroloop.app.domain.model.FoodOffer
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class LocationActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var allOffers = emptyList<FoodOffer>()

    private var selectedOfferId = -1
    private var restaurantId = -1
    private var categoryId = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_location)

        selectedOfferId = intent.getIntExtra("offerId", -1)

        if (selectedOfferId == -1) {

            showMessage("Invalid offer ID")

            finish()
            return
        }

        setupButtons()

        findViewById<Button>(
            R.id.locationViewOffersButton
        ).isEnabled = false

        observeOffers()
    }

    // Observe offers stored in Room
    private fun observeOffers() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .catalogOffers.collect { offers ->

                        if (offers != null && !isFinishing) {

                            allOffers = offers

                            val selectedOffer = offers.find {
                                it.id == selectedOfferId
                            }

                            if (selectedOffer == null) {

                                showMessage("Offer not found")

                                finish()

                            } else {

                                restaurantId =
                                    selectedOffer.restaurantId

                                categoryId =
                                    selectedOffer.categoryId

                                loadRestaurant()
                            }
                        }
                    }
            }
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

    // Get available restaurant offers
    private fun getAvailableOffers(): List<FoodOffer> {

        return allOffers.filter {

            it.restaurantId == restaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }
    }

    // Load restaurant information
    private fun loadRestaurant() {

        val restaurant = repository.getRestaurantById(
            restaurantId
        )

        if (restaurant == null || !restaurant.isActive) {

            showMessage("Restaurant unavailable")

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

        val offers = getAvailableOffers()

        findViewById<TextView>(
            R.id.locationOffersCount
        ).text = "Available offers: ${offers.size}"

        findViewById<Button>(
            R.id.locationViewOffersButton
        ).isEnabled = offers.isNotEmpty()
    }

    // Show restaurant offers
    private fun showOffers() {

        val offers = getAvailableOffers()

        if (offers.isEmpty()) {

            showMessage("No offers available")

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

    // Display messages
    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}