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
import java.text.NumberFormat
import java.util.Locale

class ConfirmReservationActivity : ComponentActivity() {

    private var paymentMethod = "PICKUP"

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

    private fun displayProducts() {

        val container = findViewById<LinearLayout>(
            R.id.confirmationItemsContainer
        )

        container.removeAllViews()

        for (item in CartRepository.getItems()) {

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
            CartRepository.getTotal()
        )
    }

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

    private fun completeReservation() {

        val confirmButton = findViewById<Button>(
            R.id.confirmReservationButton
        )

        confirmButton.isEnabled = false

        val reservation =
            ReservationRepository.createReservation(
                paymentMethod
            )

        if (reservation == null) {

            confirmButton.isEnabled = true

            Toast.makeText(
                this,
                "Unable to create reservation",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val intent = Intent(
            this,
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
    }

    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

        return "₡${formatter.format(price)}"
    }
}