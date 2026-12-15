package com.gastroloop.app

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHelper {

    private const val ITERATIONS = 600000

    fun hashPassword(password: String): String {

        val salt = ByteArray(16)

        SecureRandom().nextBytes(salt)

        val hash = generateHash(password, salt)

        val saltText = Base64.encodeToString(
            salt,
            Base64.NO_WRAP
        )

        val hashText = Base64.encodeToString(
            hash,
            Base64.NO_WRAP
        )

        return "$saltText:$hashText"
    }

    fun verifyPassword(
        password: String,
        storedPassword: String
    ): Boolean {

        return try {

            val parts = storedPassword.split(":")

            if (parts.size != 2) {
                return false
            }

            val salt = Base64.decode(
                parts[0],
                Base64.NO_WRAP
            )

            val expectedHash = Base64.decode(
                parts[1],
                Base64.NO_WRAP
            )

            val actualHash = generateHash(password, salt)

            MessageDigest.isEqual(
                expectedHash,
                actualHash
            )

        } catch (e: Exception) {

            false
        }
    }

    private fun generateHash(
        password: String,
        salt: ByteArray
    ): ByteArray {

        val specification = PBEKeySpec(
            password.toCharArray(),
            salt,
            ITERATIONS,
            256
        )

        return try {

            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(specification)
                .encoded

        } finally {

            specification.clearPassword()
        }
    }
}