package com.gastroloop.app

object SessionManager {

    var email: String = ""
        private set

    var role: String = ""
        private set

    fun login(email: String, role: String) {
        this.email = email
        this.role = role
    }

    fun isLoggedIn(): Boolean {
        return email.isNotEmpty()
    }

    fun isAdmin(): Boolean {
        return isLoggedIn() && role == "ADMIN"
    }

    fun logout() {
        email = ""
        role = ""
    }
}
