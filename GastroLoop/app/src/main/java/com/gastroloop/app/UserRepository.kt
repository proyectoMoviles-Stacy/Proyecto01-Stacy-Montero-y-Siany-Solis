package com.gastroloop.app

import com.gastroloop.app.data.local.UserDao
import com.gastroloop.app.data.local.entities.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class UserAccount(
    var fullName: String,
    val email: String,
    var phone: String,
    var password: String,
    val role: String
)

object UserRepository {

    private lateinit var userDao: UserDao

    private val users = mutableListOf<UserAccount>()

    var isReady = false
        private set

    // Initialize users from Room
    suspend fun initialize(dao: UserDao) {

        if (isReady) return

        userDao = dao

        createDefaultUsers()

        val storedUsers = userDao.getAllUsers()

        users.clear()

        users.addAll(
            storedUsers.map { it.toAccount() }
        )

        isReady = true
    }

    // Create the default test accounts
    private suspend fun createDefaultUsers() {

        createDefaultUser(
            "Administrator",
            "admin@gastroloop.com",
            "88888888",
            "GastroAdmin2026!",
            "ADMIN"
        )

        createDefaultUser(
            "Test Customer",
            "cliente@gastroloop.com",
            "88888888",
            "Cliente123!",
            "CUSTOMER"
        )
    }

    private suspend fun createDefaultUser(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: String
    ) {

        if (userDao.findByEmail(email) != null) {
            return
        }

        val passwordHash = withContext(Dispatchers.Default) {
            PasswordHelper.hashPassword(password)
        }

        userDao.insertUser(
            UserEntity(
                email = email,
                fullName = fullName,
                phone = phone,
                passwordHash = passwordHash,
                role = role
            )
        )
    }

    // Register a customer
    suspend fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String
    ): Boolean {

        if (!isReady) return false

        val normalizedEmail = email.trim().lowercase()

        if (userDao.findByEmail(normalizedEmail) != null) {
            return false
        }

        val passwordHash = withContext(Dispatchers.Default) {
            PasswordHelper.hashPassword(password)
        }

        val newUser = UserEntity(
            email = normalizedEmail,
            fullName = fullName.trim(),
            phone = phone.trim(),
            passwordHash = passwordHash,
            role = "CUSTOMER"
        )

        val result = userDao.insertUser(newUser)

        if (result == -1L) {
            return false
        }

        users.add(newUser.toAccount())

        return true
    }


    suspend fun login(
        email: String,
        password: String
    ): UserAccount? {

        if (!isReady) {
            android.util.Log.e("LoginDebug", "Database not ready")
            return null
        }

        val user = userDao.findByEmail(
            email.trim().lowercase()
        )

        if (user == null) {
            android.util.Log.e("LoginDebug", "User not found")
            return null
        }

        val validPassword = withContext(Dispatchers.Default) {
            PasswordHelper.verifyPassword(
                password,
                user.passwordHash
            )
        }

        android.util.Log.d(
            "LoginDebug",
            "Password valid: $validPassword"
        )

        return if (validPassword) {
            user.toAccount()
        } else {
            null
        }
    }

    fun findByEmail(email: String): UserAccount? {

        return users.find {
            it.email.equals(
                email.trim(),
                ignoreCase = true
            )
        }?.copy()
    }

    // Update customer information
    suspend fun updateUser(
        fullName: String,
        phone: String
    ): Boolean {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return false
        }

        val user = userDao.findByEmail(
            SessionManager.email
        ) ?: return false

        val updatedUser = user.copy(
            fullName = fullName.trim(),
            phone = phone.trim()
        )

        val result = userDao.updateUser(updatedUser)

        if (result > 0) {

            updateCache(updatedUser)

            return true
        }

        return false
    }

    // Change customer password
    // Change customer password
    suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): Boolean {

        if (!isReady ||
            !SessionManager.isLoggedIn() ||
            SessionManager.isAdmin()
        ) {
            return false
        }

        if (newPassword.length < 8 ||
            newPassword.isBlank() ||
            newPassword == currentPassword
        ) {
            return false
        }

        val email = SessionManager.email.trim().lowercase()

        val user = userDao.findByEmail(email)
            ?: return false

        val validPassword = withContext(Dispatchers.Default) {
            PasswordHelper.verifyPassword(
                currentPassword,
                user.passwordHash
            )
        }

        if (!validPassword) {
            return false
        }

        val newHash = withContext(Dispatchers.Default) {
            PasswordHelper.hashPassword(newPassword)
        }

        val result = userDao.updatePassword(
            email,
            newHash
        )

        if (result <= 0) {
            return false
        }

        val savedUser = userDao.findByEmail(email)
            ?: return false

        val passwordSaved = withContext(Dispatchers.Default) {
            PasswordHelper.verifyPassword(
                newPassword,
                savedUser.passwordHash
            )
        }

        if (!passwordSaved) {
            return false
        }

        updateCache(savedUser)

        return true
    }

    // Update the local user cache
    private fun updateCache(user: UserEntity) {

        val index = users.indexOfFirst {
            it.email == user.email
        }

        if (index != -1) {

            users[index] = user.toAccount()

        } else {

            users.add(user.toAccount())
        }
    }

    // Convert database entity to user account
    private fun UserEntity.toAccount(): UserAccount {

        return UserAccount(
            fullName = fullName,
            email = email,
            phone = phone,
            password = "",
            role = role
        )
    }
}