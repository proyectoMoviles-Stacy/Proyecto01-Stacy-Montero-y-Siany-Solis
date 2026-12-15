package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class ConfirmReservationActivity : ComponentActivity() {

    private var paymentMethod = "PICKUP"

    private var reviewedItems = emptyList<CartItem>()

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin() ||
            CartRepository.getItems().isEmpty()
        ) {
            finish()
            return
        }

        setContentView(R.layout.activity_confirm_reservation)

        paymentMethod = intent.getStringExtra(
            "paymentMethod"
        ) ?: "PICKUP"

        reviewedItems = CartRepository.getItems()

        displayCustomer()
        displayProducts()
        displayPayment()

        findViewById<Button>(
            R.id.confirmReservationButton
        ).setOnClickListener {

            showConfirmationDialog()
        }

        findViewById<Button>(
            R.id.confirmationBackButton
        ).setOnClickListener {

            finish()
        }
    }

    // Display customer information
    private fun displayCustomer() {

        val user = UserRepository.findByEmail(
            SessionManager.email
        )

        findViewById<TextView>(
            R.id.confirmationCustomerName
        ).text = user?.fullName ?: ""

        findViewById<TextView>(
            R.id.confirmationCustomerEmail
        ).text = SessionManager.email
    }

    // Display reviewed products
    private fun displayProducts() {

        val container = findViewById<LinearLayout>(
            R.id.confirmationItemsContainer
        )

        container.removeAllViews()

        for (item in reviewedItems) {

            val productText = TextView(this)

            productText.text =
                "${item.name} x${item.quantity}\n" +
                        "${item.restaurant}\n" +
                        formatPrice(item.price * item.quantity)

            productText.textSize = 15f

            productText.setTextColor(
                Color.parseColor("#45281F")
            )

            productText.setPadding(
                0,
                16,
                0,
                16
            )

            container.addView(productText)
        }
    }

    // Display payment information
    private fun displayPayment() {

        val methodName = when (paymentMethod) {

            "SINPE" -> "SINPE Mobile (simulation)"

            "CARD" -> "Card payment (simulation)"

            else -> "Pay on pickup"
        }

        findViewById<TextView>(
            R.id.confirmationPaymentMethod
        ).text = methodName

        findViewById<TextView>(
            R.id.confirmationTotal
        ).text = formatPrice(
            reviewedItems.sumOf {
                it.price * it.quantity
            }
        )
    }

    // Confirm reservation
    private fun showConfirmationDialog() {

        AlertDialog.Builder(this)
            .setTitle("Confirm reservation")
            .setMessage(
                "Are you sure you want to confirm your reservation?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Confirm") { _, _ ->

                completeReservation()
            }
            .show()
    }

    // Save reservation in Room
    private fun completeReservation() {

        val confirmButton = findViewById<Button>(
            R.id.confirmReservationButton
        )

        if (!confirmButton.isEnabled) return

        if (!ReservationRepository.isReady) {

            showMessage("Reservations are loading")

            return
        }

        confirmButton.isEnabled = false

        lifecycleScope.launch {

            try {

                val reservation =
                    ReservationRepository.createReservation(
                        paymentMethod,
                        reviewedItems
                    )

                if (reservation == null) {

                    showMessage(
                        "Cart changed or stock is unavailable. Please review your cart again."
                    )

                    finish()

                    return@launch
                }

                val intent = Intent(
                    this@ConfirmReservationActivity,
                    ReservationSuccessActivity::class.java
                )

                intent.putExtra(
                    "reservationId",
                    reservation.id
                )

                intent.flags =
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)

                finish()

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                showMessage(
                    "Unable to create reservation"
                )

            } finally {

                confirmButton.isEnabled = true
            }
        }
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