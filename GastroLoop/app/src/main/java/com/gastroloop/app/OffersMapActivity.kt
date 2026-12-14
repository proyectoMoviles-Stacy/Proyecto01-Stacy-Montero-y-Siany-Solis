package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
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

class OffersMapActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var allOffers = emptyList<FoodOffer>()

    private lateinit var restaurantsContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_offers_map)

        restaurantsContainer = findViewById(
            R.id.mapRestaurantsContainer
        )

        findViewById<View>(
            R.id.mapBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<TextView>(
            R.id.mapStatusText
        ).text = "Loading restaurants..."

        observeOffers()
    }

    // Observe offers stored in Room
    private fun observeOffers() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .catalogOffers.collect { offers ->

                        if (offers != null) {

                            allOffers = offers

                            displayRestaurants()
                        }
                    }
            }
        }
    }

    // Get available offers by restaurant
    private fun getRestaurantOffers(
        restaurantId: Int
    ): List<FoodOffer> {

        return allOffers.filter {

            it.restaurantId == restaurantId &&
                    it.isAvailable &&
                    it.quantityAvailable > 0
        }
    }

    // Display restaurants with available offers
    private fun displayRestaurants() {

        restaurantsContainer.removeAllViews()

        val restaurants = repository.getRestaurants()

        var restaurantCount = 0

        for (restaurant in restaurants) {

            val offers = getRestaurantOffers(
                restaurant.id
            )

            if (restaurant.isActive && offers.isNotEmpty()) {

                val restaurantView = layoutInflater.inflate(
                    R.layout.item_restaurant_location,
                    restaurantsContainer,
                    false
                )

                restaurantView.findViewById<TextView>(
                    R.id.pickupRestaurantName
                ).text = restaurant.name

                restaurantView.findViewById<TextView>(
                    R.id.pickupRestaurantAddress
                ).text = restaurant.address

                val totalUnits = offers.sumOf {

                    it.quantityAvailable
                }

                restaurantView.findViewById<TextView>(
                    R.id.pickupOffersCount
                ).text =
                    "${offers.size} offers - $totalUnits available units"

                val lowestPrice = offers.minOf {

                    it.discountedPrice
                }

                restaurantView.findViewById<TextView>(
                    R.id.pickupOfferPrice
                ).text =
                    "From ${formatPrice(lowestPrice)}"

                restaurantView.findViewById<Button>(
                    R.id.pickupViewOffersButton
                ).setOnClickListener {

                    showOffers(restaurant.id)
                }

                restaurantsContainer.addView(
                    restaurantView
                )

                restaurantCount++
            }
        }

        val statusText = findViewById<TextView>(
            R.id.mapStatusText
        )

        if (restaurantCount == 0) {

            statusText.text = "No restaurants available"

        } else {

            statusText.text =
                "Available restaurants ($restaurantCount)"
        }
    }

    // Show restaurant offers
    private fun showOffers(restaurantId: Int) {

        val offers = getRestaurantOffers(restaurantId)

        if (offers.isEmpty()) {

            Toast.makeText(
                this,
                "No offers available",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val names = offers.map {

            "${it.name} - ${formatPrice(it.discountedPrice)}"

        }.toTypedArray()

        AlertDialog.Builder(this)
            .setTitle("Available offers")
            .setItems(names) { _, position ->

                val offer = offers[position]

                val intent = Intent(
                    this,
                    FoodDetailActivity::class.java
                )

                intent.putExtra(
                    "offerId",
                    offer.id
                )

                startActivity(intent)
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