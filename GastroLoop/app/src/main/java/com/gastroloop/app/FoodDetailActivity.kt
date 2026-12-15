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
import kotlinx.coroutines.CancellationException
import com.gastroloop.app.domain.model.FoodOffer
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

class FoodDetailActivity : ComponentActivity() {

    private var currentOffer: FoodOffer? = null
    private var offersLoaded = false
    private var selectedOfferId = -1
    private var selectedQuantity = 1

    private var favoriteUpdating = false
    private var cartUpdating = false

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
        observeFavorites()
        observeCart()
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

    // Observe favorite initialization
    private fun observeFavorites() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .favoritesReady.collect {

                        updateFavoriteButton()
                    }
            }
        }
    }

    // Observe cart initialization
    private fun observeCart() {

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                (application as GastroLoopApp)
                    .cartReady.collect {

                        if (currentOffer != null) {

                            updateQuantity()
                        }
                    }
            }
        }
    }

    // Enable or disable offer buttons
    private fun setOfferButtonsEnabled(
        enabled: Boolean
    ) {

        findViewById<View>(
            R.id.detailIncreaseButton
        ).isEnabled = enabled && !cartUpdating

        findViewById<View>(
            R.id.detailDecreaseButton
        ).isEnabled = enabled && !cartUpdating

        findViewById<View>(
            R.id.addToCartButton
        ).isEnabled = enabled && !cartUpdating

        findViewById<View>(
            R.id.detailLocationCard
        ).isEnabled = enabled

        favoriteButton.isEnabled =
            enabled && !favoriteUpdating
    }

    // Configure screen buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.detailBackButton
        ).setOnClickListener {

            if (!cartUpdating) {
                finish()
            }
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

        if (cartUpdating) return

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

        if (cartUpdating) return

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
        ).isEnabled =
            selectedQuantity > 1 && !cartUpdating

        findViewById<View>(
            R.id.detailIncreaseButton
        ).isEnabled =
            selectedQuantity < availableQuantity &&
                    !cartUpdating

        findViewById<Button>(
            R.id.addToCartButton
        ).isEnabled =
            selectedQuantity > 0 && !cartUpdating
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

            if (!FavoritesRepository.isReady) {

                showMessage("Favorites are loading")

                return@setOnClickListener
            }

            if (favoriteUpdating) {

                return@setOnClickListener
            }

            favoriteUpdating = true

            favoriteButton.isEnabled = false

            lifecycleScope.launch {

                try {

                    val added =
                        FavoritesRepository.toggleFavorite(
                            selectedOfferId
                        )

                    if (added) {

                        showMessage(
                            "Added to favorites"
                        )

                    } else {

                        showMessage(
                            "Removed from favorites"
                        )
                    }

                    updateFavoriteButton()

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    showMessage(
                        "Could not update favorites"
                    )

                } finally {

                    favoriteUpdating = false

                    updateFavoriteButton()
                }
            }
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

                "\u2665 Saved to favorites"

            } else {

                "\u2661 Add to favorites"
            }

        favoriteButton.isEnabled =
            currentOffer != null &&
                    !favoriteUpdating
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
        ).text = "$restaurant \u00B7 $category"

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

        if (cartUpdating) return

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

        if (cartUpdating) return

        if (!CartRepository.isReady) {

            showMessage("Cart is loading")

            return
        }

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

            showMessage(
                "Not enough units available"
            )

            updateQuantity()

            return
        }

        val quantityToAdd = selectedQuantity

        cartUpdating = true

        updateQuantity()

        lifecycleScope.launch {

            var addedQuantity = 0

            try {

                for (i in 1..quantityToAdd) {

                    val added = CartRepository.addItem(
                        offer.id,
                        offer.name,
                        RepositoryProvider.getRestaurantName(
                            offer.restaurantId
                        ),
                        offer.discountedPrice.roundToInt()
                    )

                    if (added) {

                        addedQuantity++

                    } else {

                        break
                    }
                }

                if (addedQuantity <= 0) {

                    showMessage(
                        "Could not add units to cart"
                    )

                    return@launch
                }

                showMessage(
                    "$addedQuantity units added to cart"
                )

                selectedQuantity = 1

                startActivity(
                    Intent(
                        this@FoodDetailActivity,
                        CartActivity::class.java
                    )
                )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage(
                    "Could not finish adding products. Added: $addedQuantity"
                )

            } finally {

                cartUpdating = false

                updateQuantity()
            }
        }
    }

    // Format prices
    private fun formatPrice(price: Double): String {

        val formatter =
            NumberFormat.getNumberInstance(
                Locale.forLanguageTag("es-CR")
            )

        formatter.maximumFractionDigits = 2

        return "\u20A1${formatter.format(price)}"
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