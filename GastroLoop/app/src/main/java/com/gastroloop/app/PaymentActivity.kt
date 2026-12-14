package com.gastroloop.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.text.NumberFormat
import java.util.Locale

class PaymentActivity : ComponentActivity() {

    private var selectedPaymentMethod = "PICKUP"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            finish()
            return
        }

        if (CartRepository.getItems().isEmpty()) {

            Toast.makeText(
                this,
                "Your cart is empty",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        setContentView(R.layout.activity_payment)

        setupPaymentMethods()
        setupButtons()
        updateTotal()
    }

    private fun setupPaymentMethods() {

        val paymentGroup =
            findViewById<RadioGroup>(
                R.id.paymentMethodGroup
            )

        paymentGroup.setOnCheckedChangeListener {
                _, checkedId ->

            when (checkedId) {

                R.id.radioPickup -> {
                    selectedPaymentMethod = "PICKUP"
                }

                R.id.radioSinpe -> {
                    selectedPaymentMethod = "SINPE"
                }

                R.id.radioCard -> {
                    selectedPaymentMethod = "CARD"
                }
            }

            updatePaymentInformation()
        }

        paymentGroup.check(R.id.radioPickup)

        updatePaymentInformation()
    }

    private fun updatePaymentInformation() {

        val information = findViewById<TextView>(
            R.id.paymentMethodInfo
        )

        when (selectedPaymentMethod) {

            "PICKUP" -> {

                information.text =
                    "Pay directly at the restaurant when collecting your order."
            }

            "SINPE" -> {

                information.text =
                    "SINPE Mobile payment simulation. No real money will be transferred."
            }

            "CARD" -> {

                information.text =
                    "Card payment simulation. No bank details are required."
            }
        }
    }

    private fun updateTotal() {

        val total = CartRepository.getTotal()

        findViewById<TextView>(
            R.id.paymentTotal
        ).text = formatPrice(total)
    }

    private fun setupButtons() {

        findViewById<Button>(
            R.id.paymentBackButton
        ).setOnClickListener {

            finish()
        }

        findViewById<Button>(
            R.id.reviewReservationButton
        ).setOnClickListener {

            openConfirmation()
        }
    }

    private fun openConfirmation() {

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            finish()
            return
        }

        if (CartRepository.getItems().isEmpty()) {

            Toast.makeText(
                this,
                "Your cart is empty",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val intent = Intent(
            this,
            ConfirmReservationActivity::class.java
        )

        intent.putExtra(
            "paymentMethod",
            selectedPaymentMethod
        )

        intent.putExtra(
            "orderTotal",
            CartRepository.getTotal()
        )

        intent.putExtra(
            "productCount",
            CartRepository.getItemCount()
        )

        startActivity(intent)
    }

    override fun onResume() {
        super.onResume()

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin() ||
            CartRepository.getItems().isEmpty()
        ) {
            finish()
            return
        }

        updateTotal()
    }

    private fun formatPrice(price: Int): String {

        val formatter = NumberFormat.getIntegerInstance(
            Locale.forLanguageTag("es-CR")
        )

        return "₡${formatter.format(price)}"
    }
}
