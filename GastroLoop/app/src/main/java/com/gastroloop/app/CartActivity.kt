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
import java.text.NumberFormat
import java.util.Locale

class CartActivity : ComponentActivity() {

    private val repository = RepositoryProvider.repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        RepositoryProvider.initialize(this)

        setContentView(R.layout.activity_cart)

        setupButtons()
        setupNavigation()
    }

    override fun onResume() {
        super.onResume()

        displayCart()
    }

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

            itemView.findViewById<View>(
                R.id.itemPlusButton
            ).setOnClickListener {

                increaseProduct(item)
            }

            itemView.findViewById<View>(
                R.id.itemMinusButton
            ).setOnClickListener {

                if (item.quantity == 1) {

                    showRemoveDialog(item)

                } else {

                    CartRepository.decreaseQuantity(
                        item.offerId
                    )

                    displayCart()
                }
            }

            itemView.findViewById<View>(
                R.id.itemRemoveButton
            ).setOnClickListener {

                showRemoveDialog(item)
            }

            container.addView(itemView)
        }

        updateSummary()
    }

    private fun increaseProduct(item: CartItem) {

        val offer = repository.getFoodOfferById(
            item.offerId
        )

        if (offer == null || !offer.isAvailable) {

            showMessage("This offer is no longer available")
            displayCart()
            return
        }

        if (item.quantity >= offer.quantityAvailable) {

            showMessage("No more units available")
            return
        }

        CartRepository.increaseQuantity(
            item.offerId
        )

        displayCart()
    }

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

    private fun showRemoveDialog(item: CartItem) {

        AlertDialog.Builder(this)
            .setTitle("Remove product")
            .setMessage(
                "Do you want to remove ${item.name} from your cart?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove") { _, _ ->

                CartRepository.removeItem(
                    item.offerId
                )

                displayCart()
            }
            .show()
    }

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

    private fun openPayment() {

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

    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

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