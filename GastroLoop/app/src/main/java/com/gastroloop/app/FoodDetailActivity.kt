package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.gastroloop.app.domain.model.FoodOffer
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class FoodDetailActivity : ComponentActivity() {

    private var currentOffer: FoodOffer? = null

    private var offersLoaded = false

    private var selectedOfferId = -1

    private var selectedQuantity = 1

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

        setupButtons()
        setupFavoriteButton()
        setOfferButtonsEnabled(false)
        observeOffer()
    }

    override fun onResume() {
        super.onResume()

        if (!isFinishing && offersLoaded) {

            loadOffer()

            updateFavoriteButton()
        }
    }

    // Observe the selected offer in Room
    private fun observeOffer() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .catalogOffers.collect { offers ->

                        if (offers != null) {

                            currentOffer = offers.find {
                                it.id == selectedOfferId
                            }

                            offersLoaded = true

                            if (!isFinishing) {

                                setOfferButtonsEnabled(
                                    currentOffer != null
                                )

                                loadOffer()
                            }
                        }
                    }
            }
        }
    }

    private fun setOfferButtonsEnabled(
        enabled: Boolean
    ) {

        findViewById<View>(
            R.id.detailIncreaseButton
        ).isEnabled = enabled

        findViewById<View>(
            R.id.detailDecreaseButton
        ).isEnabled = enabled

        findViewById<View>(
            R.id.addToCartButton
        ).isEnabled = enabled

        findViewById<View>(
            R.id.detailLocationCard
        ).isEnabled = enabled

        favoriteButton.isEnabled = enabled
    }

    // Configure screen buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.detailBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<View>(
            R.id.detailIncreaseButton
        ).setOnClickListener {

            increaseQuantity()
        }

        findViewById<View>(
            R.id.detailDecreaseButton
        ).setOnClickListener {

            decreaseQuantity()
        }

        findViewById<Button>(
            R.id.addToCartButton
        ).setOnClickListener {

            checkSession()
        }

        findViewById<View>(
            R.id.detailLocationCard
        ).setOnClickListener {

            val intent = Intent(
                this,
                LocationActivity::class.java
            )

            intent.putExtra(
                "offerId",
                selectedOfferId
            )

            startActivity(intent)
        }
    }

    // Get the maximum available quantity
    private fun getAvailableQuantity(): Int {

        val offer = currentOffer ?: return 0

        if (!offer.isAvailable) {

            return 0
        }

        val cartQuantity =
            CartRepository.getItems().find {

                it.offerId == selectedOfferId

            }?.quantity ?: 0

        return maxOf(
            0,
            offer.quantityAvailable - cartQuantity
        )
    }

    // Increase selected quantity
    private fun increaseQuantity() {

        val availableQuantity =
            getAvailableQuantity()

        if (selectedQuantity < availableQuantity) {

            selectedQuantity++

            updateQuantity()

        } else {

            showMessage("No more units available")
        }
    }

    // Decrease selected quantity
    private fun decreaseQuantity() {

        if (selectedQuantity > 1) {

            selectedQuantity--

            updateQuantity()
        }
    }

    // Update quantity and total price
    private fun updateQuantity() {

        val offer = currentOffer ?: return

        val availableQuantity =
            getAvailableQuantity()

        if (availableQuantity == 0) {

            selectedQuantity = 0

        } else {

            selectedQuantity = selectedQuantity.coerceIn(
                1,
                availableQuantity
            )
        }

        findViewById<TextView>(
            R.id.detailQuantity
        ).text = selectedQuantity.toString()

        val total =
            offer.discountedPrice.roundToInt() *
                    selectedQuantity

        findViewById<TextView>(
            R.id.detailBottomPrice
        ).text = formatPrice(
            total.toDouble()
        )

        findViewById<TextView>(
            R.id.detailStock
        ).text =
            "Available units: $availableQuantity"

        findViewById<View>(
            R.id.detailDecreaseButton
        ).isEnabled = selectedQuantity > 1

        findViewById<View>(
            R.id.detailIncreaseButton
        ).isEnabled =
            selectedQuantity < availableQuantity

        findViewById<Button>(
            R.id.addToCartButton
        ).isEnabled = selectedQuantity > 0
    }

    // Create favorite button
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

            if (currentOffer == null) {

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

    // Update favorite button text
    private fun updateFavoriteButton() {

        if (!::favoriteButton.isInitialized) {

            return
        }

        favoriteButton.text =
            if (
                FavoritesRepository.isFavorite(
                    selectedOfferId
                )
            ) {

                "♥ Saved to favorites"

            } else {

                "♡ Add to favorites"
            }
    }

    // Load selected offer
    private fun loadOffer() {

        val offer = currentOffer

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
            R.id.detailPickupTitle
        ).text = getString(
            R.string.pickup_at_restaurant,
            restaurant
        )

        findViewById<TextView>(
            R.id.detailPickupTime
        ).text =
            "Pickup: ${offer.pickupStartTime} - ${offer.pickupEndTime}"

        updateQuantity()

        updateFavoriteButton()
    }

    // Check customer session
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

    // Login required dialog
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

    // Add selected products to the cart
    private fun addProduct() {

        val offer = (application as GastroLoopApp)
            .catalogOffers.value?.find {

                it.id == selectedOfferId
            }

        currentOffer = offer

        if (
            offer == null ||
            !offer.isAvailable ||
            offer.quantityAvailable <= 0
        ) {

            showMessage(
                "This offer is no longer available"
            )

            return
        }

        val availableQuantity =
            getAvailableQuantity()

        if (
            selectedQuantity <= 0 ||
            selectedQuantity > availableQuantity
        ) {

            showMessage("Not enough units available")

            updateQuantity()

            return
        }

        val previousQuantity =
            CartRepository.getItems().find {

                it.offerId == selectedOfferId

            }?.quantity ?: 0

        // Add each selected unit
        for (i in 1..selectedQuantity) {

            CartRepository.addItem(
                offer.id,
                offer.name,
                RepositoryProvider.getRestaurantName(
                    offer.restaurantId
                ),
                offer.discountedPrice.roundToInt()
            )
        }

        val newQuantity =
            CartRepository.getItems().find {

                it.offerId == selectedOfferId

            }?.quantity ?: 0

        val addedQuantity =
            newQuantity - previousQuantity

        if (addedQuantity <= 0) {

            showMessage("Could not add units to cart")

            updateQuantity()

            return
        }

        showMessage(
            "$addedQuantity units added to cart"
        )

        selectedQuantity = 1

        startActivity(
            Intent(
                this,
                CartActivity::class.java
            )
        )
    }

    // Format prices
    private fun formatPrice(price: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(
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