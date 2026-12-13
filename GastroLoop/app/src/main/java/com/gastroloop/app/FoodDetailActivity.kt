package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class FoodDetailActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var selectedOfferId = -1

    private lateinit var favoriteButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_food_detail)

        selectedOfferId = intent.getIntExtra(
            "offerId",
            -1
        )

        if (selectedOfferId == -1) {

            showMessage("Invalid offer ID")
            finish()
            return
        }

        findViewById<Button>(
            R.id.addToCartButton
        ).setOnClickListener {

            checkSession()
        }

        setupFavoriteButton()
        loadOffer()
    }

    override fun onResume() {
        super.onResume()

        if (!isFinishing) {

            loadOffer()

            updateFavoriteButton()
        }
    }

    private fun setupFavoriteButton() {

        val nameText = findViewById<TextView>(
            R.id.detailName
        )

        val parent = nameText.parent as ViewGroup

        favoriteButton = Button(this)

        favoriteButton.textSize = 13f
        favoriteButton.isAllCaps = false

        favoriteButton.setTextColor(
            Color.parseColor("#C45C42")
        )

        favoriteButton.setBackgroundColor(
            Color.TRANSPARENT
        )

        val position = parent.indexOfChild(
            nameText
        ) + 1

        parent.addView(
            favoriteButton,
            position,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        favoriteButton.setOnClickListener {

            if (!SessionManager.isLoggedIn()) {

                showLoginDialog()
                return@setOnClickListener
            }

            if (SessionManager.isAdmin()) {

                showMessage(
                    "Please use a customer account"
                )

                return@setOnClickListener
            }

            if (repository.getFoodOfferById(
                    selectedOfferId
                ) == null
            ) {

                showMessage(
                    "This offer is no longer available"
                )

                return@setOnClickListener
            }

            val added =
                FavoritesRepository.toggleFavorite(
                    selectedOfferId
                )

            if (added) {

                showMessage("Added to favorites")

            } else {

                showMessage("Removed from favorites")
            }

            updateFavoriteButton()
        }

        updateFavoriteButton()
    }

    private fun updateFavoriteButton() {

        if (!::favoriteButton.isInitialized) {
            return
        }

        favoriteButton.text =
            if (FavoritesRepository.isFavorite(
                    selectedOfferId
                )
            ) {

                "♥ Saved to favorites"

            } else {

                "♡ Add to favorites"
            }
    }

    private fun loadOffer() {

        val offer = repository.getFoodOfferById(
            selectedOfferId
        )

        if (offer == null) {

            showMessage(
                "This offer is no longer available"
            )

            finish()
            return
        }

        val restaurant =
            RepositoryProvider.getRestaurantName(
                offer.restaurantId
            )

        val category =
            RepositoryProvider.getCategoryName(
                offer.categoryId
            )

        val discount = if (offer.originalPrice > 0) {

            (
                    (offer.originalPrice -
                            offer.discountedPrice) /
                            offer.originalPrice * 100
                    ).roundToInt()

        } else {
            0
        }

        findViewById<TextView>(
            R.id.detailName
        ).text = offer.name

        findViewById<TextView>(
            R.id.detailRestaurant
        ).text = "$restaurant · $category"

        findViewById<TextView>(
            R.id.detailDescription
        ).text = offer.description

        findViewById<TextView>(
            R.id.detailDiscount
        ).text = getString(
            R.string.discount_savings,
            discount
        )

        findViewById<TextView>(
            R.id.detailOriginalPrice
        ).text = formatPrice(
            offer.originalPrice
        )

        findViewById<TextView>(
            R.id.detailPrice
        ).text = formatPrice(
            offer.discountedPrice
        )

        findViewById<TextView>(
            R.id.detailBottomPrice
        ).text = formatPrice(
            offer.discountedPrice
        )

        findViewById<TextView>(
            R.id.detailPickupTitle
        ).text = getString(
            R.string.pickup_at_restaurant,
            restaurant
        )

        findViewById<TextView>(
            R.id.detailPickupTime
        ).text =
            "Pickup: ${offer.pickupStartTime} - ${offer.pickupEndTime}"

        val addButton = findViewById<Button>(
            R.id.addToCartButton
        )

        addButton.isEnabled =
            offer.isAvailable &&
                    offer.quantityAvailable > 0

        updateFavoriteButton()
    }

    private fun checkSession() {

        if (!SessionManager.isLoggedIn()) {

            showLoginDialog()
            return
        }

        if (SessionManager.isAdmin()) {

            showMessage(
                "Please use a customer account"
            )

            return
        }

        addProduct()
    }

    private fun showLoginDialog() {

        AlertDialog.Builder(this)
            .setTitle("Sign in required")
            .setMessage(
                "You need an account to use this feature."
            )
            .setPositiveButton("Sign in") { _, _ ->

                startActivity(
                    Intent(
                        this,
                        LoginActivity::class.java
                    )
                )
            }
            .setNeutralButton("Create account") { _, _ ->

                startActivity(
                    Intent(
                        this,
                        RegisterActivity::class.java
                    )
                )
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun addProduct() {

        val offer = repository.getFoodOfferById(
            selectedOfferId
        )

        if (offer == null ||
            !offer.isAvailable ||
            offer.quantityAvailable <= 0
        ) {

            showMessage(
                "This offer is no longer available"
            )

            return
        }

        val currentQuantity =
            CartRepository.getItems().find {

                it.offerId == selectedOfferId

            }?.quantity ?: 0

        if (currentQuantity >= offer.quantityAvailable) {

            showMessage("No more units available")
            return
        }

        CartRepository.addItem(
            offer.id,
            offer.name,
            RepositoryProvider.getRestaurantName(
                offer.restaurantId
            ),
            offer.discountedPrice.roundToInt()
        )

        showMessage(
            "${offer.name} added to cart"
        )

        startActivity(
            Intent(
                this,
                CartActivity::class.java
            )
        )
    }

    private fun formatPrice(price: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale.forLanguageTag("es-CR")
            )

        formatter.maximumFractionDigits = 2

        return "₡${formatter.format(price)}"
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}