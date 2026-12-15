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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class CartActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    private var isUpdating = false

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_cart)

        setupButtons()
        setupNavigation()
        observeCart()
    }

    override fun onResume() {

        super.onResume()

        displayCart()
    }

    // Observe cart and food offers
    private fun observeCart() {

        val app = application as GastroLoopApp

        lifecycleScope.launch {

            repeatOnLifecycle(Lifecycle.State.STARTED) {

                combine(
                    app.cartReady,
                    app.catalogOffers
                ) { ready, offers ->

                    ready && offers != null

                }.collect {

                    displayCart()
                }
            }
        }
    }

    // Display customer cart
    private fun displayCart() {

        val container = findViewById<LinearLayout>(
            R.id.cartItemsContainer
        )

        val emptyContainer = findViewById<View>(
            R.id.emptyCartContainer
        )

        val summaryContainer = findViewById<View>(
            R.id.cartSummaryContainer
        )

        val paymentButton = findViewById<Button>(
            R.id.continuePaymentButton
        )

        container.removeAllViews()

        val app = application as GastroLoopApp

        if (!CartRepository.isReady ||
            app.catalogOffers.value == null
        ) {

            emptyContainer.visibility = View.GONE
            summaryContainer.visibility = View.GONE
            paymentButton.visibility = View.GONE

            val loadingText = TextView(this)

            loadingText.text = "Loading cart..."

            container.addView(loadingText)

            return
        }

        val items = CartRepository.getItems()

        if (items.isEmpty()) {

            emptyContainer.visibility = View.VISIBLE
            summaryContainer.visibility = View.GONE
            paymentButton.visibility = View.GONE

            return
        }

        emptyContainer.visibility = View.GONE
        summaryContainer.visibility = View.VISIBLE
        paymentButton.visibility = View.VISIBLE

        paymentButton.isEnabled = !isUpdating

        for (item in items) {

            val itemView = layoutInflater.inflate(
                R.layout.item_cart,
                container,
                false
            )

            itemView.findViewById<TextView>(
                R.id.itemCartName
            ).text = item.name

            itemView.findViewById<TextView>(
                R.id.itemCartRestaurant
            ).text = item.restaurant

            itemView.findViewById<TextView>(
                R.id.itemCartUnitPrice
            ).text = "${formatPrice(item.price)} / unit"

            itemView.findViewById<TextView>(
                R.id.itemCartQuantity
            ).text = item.quantity.toString()

            itemView.findViewById<TextView>(
                R.id.itemCartTotal
            ).text = formatPrice(
                item.price * item.quantity
            )

            val plusButton = itemView.findViewById<View>(
                R.id.itemPlusButton
            )

            val minusButton = itemView.findViewById<View>(
                R.id.itemMinusButton
            )

            val removeButton = itemView.findViewById<View>(
                R.id.itemRemoveButton
            )

            plusButton.isEnabled = !isUpdating
            minusButton.isEnabled = !isUpdating
            removeButton.isEnabled = !isUpdating

            plusButton.setOnClickListener {

                increaseProduct(item)
            }

            minusButton.setOnClickListener {

                if (item.quantity == 1) {

                    showRemoveDialog(item)

                } else {

                    updateCart {

                        CartRepository.decreaseQuantity(
                            item.offerId
                        )
                    }
                }
            }

            removeButton.setOnClickListener {

                showRemoveDialog(item)
            }

            container.addView(itemView)
        }

        updateSummary()
    }

    // Increase product quantity
    private fun increaseProduct(item: CartItem) {

        val offer = repository.getFoodOfferById(
            item.offerId
        )

        if (offer == null || !offer.isAvailable) {

            showMessage(
                "This offer is no longer available"
            )

            displayCart()

            return
        }

        if (item.quantity >= offer.quantityAvailable) {

            showMessage("No more units available")

            return
        }

        updateCart {

            CartRepository.increaseQuantity(
                item.offerId
            )
        }
    }

    // Execute cart operations in Room
    private fun updateCart(
        operation: suspend () -> Boolean
    ) {

        if (isUpdating) return

        isUpdating = true

        displayCart()

        lifecycleScope.launch {

            try {

                val updated = operation()

                if (!updated) {

                    showMessage("Could not update cart")
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage("Could not update cart")

            } finally {

                isUpdating = false

                displayCart()
            }
        }
    }

    // Update cart totals
    private fun updateSummary() {

        val subtotal = CartRepository.getTotal()

        val productCount = CartRepository.getItemCount()

        val serviceFee = 0

        val total = subtotal + serviceFee

        findViewById<TextView>(
            R.id.cartSubtotal
        ).text = getString(
            R.string.cart_subtotal_dynamic,
            productCount,
            formatPrice(subtotal)
        )

        findViewById<TextView>(
            R.id.cartServiceFee
        ).text = getString(
            R.string.cart_service_fee_dynamic,
            formatPrice(serviceFee)
        )

        findViewById<TextView>(
            R.id.cartTotalAmount
        ).text = getString(
            R.string.cart_total_dynamic,
            formatPrice(total)
        )
    }

    // Confirm product removal
    private fun showRemoveDialog(item: CartItem) {

        if (isUpdating) return

        AlertDialog.Builder(this)
            .setTitle("Remove product")
            .setMessage(
                "Do you want to remove ${item.name} from your cart?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->

                updateCart {

                    CartRepository.removeItem(
                        item.offerId
                    )
                }
            }
            .show()
    }

    // Configure buttons
    private fun setupButtons() {

        findViewById<View>(
            R.id.cartBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<Button>(
            R.id.exploreOffersButton
        ).setOnClickListener {

            openHome()
        }

        findViewById<Button>(
            R.id.continuePaymentButton
        ).setOnClickListener {

            openPayment()
        }
    }

    // Open payment screen
    private fun openPayment() {

        if (isUpdating) return

        if (!SessionManager.isLoggedIn()) {

            startActivity(
                Intent(this, LoginActivity::class.java)
            )

            return
        }

        if (SessionManager.isAdmin()) {

            showMessage("Please use a customer account")

            return
        }

        if (CartRepository.getItems().isEmpty()) {

            showMessage("Your cart is empty")

            displayCart()

            return
        }

        val intent = Intent(
            this,
            PaymentActivity::class.java
        )

        intent.putExtra(
            "orderTotal",
            CartRepository.getTotal()
        )

        startActivity(intent)
    }

    // Configure navigation
    private fun setupNavigation() {

        findViewById<View>(
            R.id.cartNavHome
        ).setOnClickListener {

            openHome()
        }

        findViewById<View>(
            R.id.cartNavRestaurants
        ).setOnClickListener {

            startActivity(
                Intent(this, OffersActivity::class.java)
            )
        }

        findViewById<View>(
            R.id.cartNavProfile
        ).setOnClickListener {

            startActivity(
                Intent(this, ProfileActivity::class.java)
            )
        }

        findViewById<View>(
            R.id.cartNavCart
        ).setOnClickListener {

            displayCart()
        }
    }

    // Return to home
    private fun openHome() {

        val intent = Intent(
            this,
            MainActivity::class.java
        )

        intent.addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        )

        startActivity(intent)

        finish()
    }

    // Format prices
    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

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