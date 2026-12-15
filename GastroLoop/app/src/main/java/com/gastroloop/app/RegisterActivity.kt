package com.gastroloop.app

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class RegisterActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_register)

        val fullNameInput =
            findViewById<EditText>(R.id.fullNameInput)

        val emailInput =
            findViewById<EditText>(R.id.registerEmailInput)

        val phoneInput =
            findViewById<EditText>(R.id.phoneInput)

        val passwordInput =
            findViewById<EditText>(R.id.registerPasswordInput)

        val confirmInput =
            findViewById<EditText>(R.id.confirmPasswordInput)

        val termsCheckBox =
            findViewById<CheckBox>(R.id.termsCheckBox)

        val createButton =
            findViewById<Button>(R.id.createAccountButton)

        val loginLink =
            findViewById<TextView>(R.id.loginLink)

        val backButton =
            findViewById<TextView>(R.id.registerBackButton)

        createButton.setOnClickListener {

            val fullName = fullNameInput.text.toString().trim()

            val email = emailInput.text.toString().trim()

            val phone = phoneInput.text.toString().trim()

            val password = passwordInput.text.toString()

            val confirmation = confirmInput.text.toString()

            if (fullName.isEmpty()) {

                fullNameInput.error = "Enter your full name"

                return@setOnClickListener
            }

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

                emailInput.error = "Enter a valid email"

                return@setOnClickListener
            }

            if (phone.isEmpty()) {

                phoneInput.error = "Enter your phone number"

                return@setOnClickListener
            }

            if (password.length < 8 || password.isBlank()) {

                passwordInput.error = "Use at least 8 characters"

                return@setOnClickListener
            }

            if (password != confirmation) {

                confirmInput.error = "Passwords do not match"

                return@setOnClickListener
            }

            if (!termsCheckBox.isChecked) {

                termsCheckBox.error = "Accept the terms and conditions"

                return@setOnClickListener
            }

            if (!UserRepository.isReady) {

                showMessage("User database is not ready. Try again.")

                return@setOnClickListener
            }

            createButton.isEnabled = false

            lifecycleScope.launch {

                try {

                    val registered = UserRepository.register(
                        fullName,
                        email,
                        phone,
                        password
                    )

                    if (!registered) {

                        emailInput.error =
                            "This email is already registered"

                        return@launch
                    }

                    showMessage("Account created successfully")

                    openLogin()

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    showMessage("Could not create account")

                } finally {

                    createButton.isEnabled = true
                }
            }
        }

        loginLink.setOnClickListener {

            openLogin()
        }

        backButton.setOnClickListener {

            finish()
        }
    }

    private fun openLogin() {

        val intent = Intent(
            this,
            LoginActivity::class.java
        )

        intent.addFlags(
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        )

        startActivity(intent)

        finish()
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}