package com.gastroloop.app

data class UserAccount(
    var fullName: String,
    val email: String,
    var phone: String,
    var password: String,
    val role: String
)

object UserRepository {

    private val users = mutableListOf(

        UserAccount(
            "Administrator",
            "admin@gastroloop.com",
            "88888888",
            "GastroAdmin2026!",
            "ADMIN"
        ),

        UserAccount(
            "Test Customer",
            "cliente@gastroloop.com",
            "88888888",
            "Cliente123!",
            "CUSTOMER"
        )
    )

    fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Boolean {

        if (findByEmail(email) != null) {
            return false
        }

        val newUser = UserAccount(
            fullName.trim(),
            email.trim().lowercase(),
            phone.trim(),
            password,
            "CUSTOMER"
        )

        users.add(newUser)

        return true
    }

    fun login(
        email: String,
        password: String
    ): UserAccount? {

        val user = findByEmail(email)

        if (user != null && user.password == password) {
            return user
        }

        return null
    }

    fun findByEmail(email: String): UserAccount? {

        return users.find {
            it.email.equals(email.trim(), ignoreCase = true)
        }
    }

    fun updateUser(
        fullName: String,
        phone: String
    ): Boolean {

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return false
        }

        val user = findByEmail(SessionManager.email)
            ?: return false

        user.fullName = fullName.trim()
        user.phone = phone.trim()

        return true
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String
    ): Boolean {

        if (!SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return false
        }

        val user = findByEmail(SessionManager.email)
            ?: return false

        if (user.password != currentPassword) {
            return false
        }

        if (newPassword.length < 8 ||
            newPassword.isBlank() ||
            newPassword == currentPassword
        ) {
            return false
        }

        user.password = newPassword

        return true
    }
}