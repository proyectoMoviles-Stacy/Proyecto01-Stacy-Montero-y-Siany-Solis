package com.gastroloop.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.activity.ComponentActivity

class ProfileActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        setupButtons()
        updateProfile()
    }

    override fun onResume() {
        super.onResume()
        updateProfile()
    }

    private fun setupButtons() {

        findViewById<View>(R.id.profileLoginButton)
            .setOnClickListener {
                startActivity(
                    Intent(this, LoginActivity::class.java)
                )
            }

        findViewById<View>(R.id.profileRegisterButton)
            .setOnClickListener {
                startActivity(
                    Intent(this, RegisterActivity::class.java)
                )
            }

        findViewById<View>(R.id.logoutButton)
            .setOnClickListener {
                AlertDialog.Builder(this)
                    .setTitle("Sign out")
                    .setMessage("Are you sure you want to sign out?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Sign out") { _, _ ->
                        SessionManager.logout()
                        updateProfile()
                    }
                    .show()
            }

        findViewById<View>(R.id.reservationsOption)
            .setOnClickListener {
                startActivity(
                    Intent(this, ReservationsActivity::class.java)
                )
            }

        findViewById<android.view.View>(
            R.id.favoritesOption
        ).setOnClickListener {

            if (SessionManager.isLoggedIn() &&
                !SessionManager.isAdmin()
            ) {

                startActivity(
                    android.content.Intent(
                        this,
                        FavoritesActivity::class.java
                    )
                )

            } else {

                startActivity(
                    android.content.Intent(
                        this,
                        LoginActivity::class.java
                    )
                )
            }
        }

        findViewById<View>(R.id.myDataOption).setOnClickListener {

            startActivity(
                Intent(this, MyDataActivity::class.java)
            )
        }
    }

    private fun updateProfile() {

        val initials = findViewById<TextView>(R.id.profileInitials)
        val name = findViewById<TextView>(R.id.profileName)
        val email = findViewById<TextView>(R.id.profileEmail)

        val loginButton = findViewById<View>(R.id.profileLoginButton)
        val registerButton = findViewById<View>(R.id.profileRegisterButton)
        val logoutButton = findViewById<View>(R.id.logoutButton)

        val accountOptions = listOf(
            findViewById<View>(R.id.myDataOption),
            findViewById<View>(R.id.reservationsOption),
            findViewById<View>(R.id.favoritesOption),
            findViewById<View>(R.id.addressesOption)
        )

        val user = UserRepository.findByEmail(SessionManager.email)

        if (SessionManager.isLoggedIn() && user != null) {

            name.text = user.fullName
            email.text = user.email

            initials.text = user.fullName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") {
                    it.first().uppercaseChar().toString()
                }

            loginButton.visibility = View.GONE
            registerButton.visibility = View.GONE
            logoutButton.visibility = View.VISIBLE

            accountOptions.forEach {
                it.visibility = View.VISIBLE
            }

        } else {

            initials.text = "G"
            name.text = "Welcome to GastroLoop"
            email.text = "Sign in to access your account"

            loginButton.visibility = View.VISIBLE
            registerButton.visibility = View.VISIBLE
            logoutButton.visibility = View.GONE

            accountOptions.forEach {
                it.visibility = View.GONE
            }
        }
    }
}
