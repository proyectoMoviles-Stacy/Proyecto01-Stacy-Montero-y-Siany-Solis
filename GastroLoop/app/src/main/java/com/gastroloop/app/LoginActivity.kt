package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LoginActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_login)

        val emailInput =
            findViewById<EditText>(R.id.emailInput)

        val passwordInput =
            findViewById<EditText>(R.id.passwordInput)

        val loginButton =
            findViewById<Button>(R.id.loginButton)

        val registerButton =
            findViewById<Button>(R.id.registerButton)

        val forgotPasswordLink =
            findViewById<View>(R.id.forgotPasswordLink)

        // Sign in
        loginButton.setOnClickListener {

            val email = emailInput.text.toString().trim()

            val password = passwordInput.text.toString()

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {

                emailInput.error = "Enter a valid email"

                return@setOnClickListener
            }

            if (password.isEmpty()) {

                passwordInput.error = "Enter your password"

                return@setOnClickListener
            }

            if (!UserRepository.isReady) {

                showMessage("User database is not ready. Try again.")

                return@setOnClickListener
            }

            loginButton.isEnabled = false

            lifecycleScope.launch {

                try {

                    val user = UserRepository.login(
                        email,
                        password
                    )

                    if (user == null) {

                        showMessage("Invalid email or password")

                        return@launch
                    }

                    SessionManager.login(
                        user.email,
                        user.role
                    )

                    showMessage("Welcome, ${user.fullName}")

                    if (SessionManager.isAdmin()) {

                        val intent = Intent(
                            this@LoginActivity,
                            AdminDashboardActivity::class.java
                        )

                        intent.flags =
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK

                        startActivity(intent)

                        finish()

                    } else {

                        setResult(RESULT_OK)

                        finish()
                    }

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    showMessage("Could not sign in")

                } finally {

                    loginButton.isEnabled = true
                }
            }
        }

        // Create account
        registerButton.setOnClickListener {

            startActivity(
                Intent(
                    this,
                    RegisterActivity::class.java
                )
            )
        }

        // Forgot password
        forgotPasswordLink.setOnClickListener {

            showPasswordRecoveryDialog()
        }
    }

    private fun showPasswordRecoveryDialog() {

        val dialog = AlertDialog.Builder(this)
            .setTitle("Password recovery")
            .setMessage(
                "Password recovery by email will be available " +
                        "in a future version of GastroLoop.\n\n" +
                        "If you know your current password, you can " +
                        "change it from your profile."
            )
            .setPositiveButton("OK", null)
            .create()

        dialog.show()

        dialog.getButton(
            AlertDialog.BUTTON_POSITIVE
        ).setTextColor(
            android.graphics.Color.parseColor("#C45C42")
        )
    }

    private fun showMessage(message: String) {

        Toast.makeText(
            this,
            message,
            Toast.LENGTH_SHORT
        ).show()
    }
}