package com.alfian.kasir

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHashTest {

    @Test
    fun correctPasswordMatchesHash() {
        val salt = ByteArray(16) { it.toByte() }
        val hash = PasswordHash.hash(
            password = "rahasia-123",
            salt = salt,
            algorithm = "PBKDF2WithHmacSHA256"
        )

        assertTrue(
            PasswordHash.cocok(
                password = "rahasia-123",
                salt = salt,
                hashAsli = hash,
                algorithm = "PBKDF2WithHmacSHA256"
            )
        )
    }

    @Test
    fun wrongPasswordDoesNotMatchHash() {
        val salt = ByteArray(16) { (it + 1).toByte() }
        val hash = PasswordHash.hash(
            password = "rahasia-123",
            salt = salt,
            algorithm = "PBKDF2WithHmacSHA256"
        )

        assertFalse(
            PasswordHash.cocok(
                password = "salah-123",
                salt = salt,
                hashAsli = hash,
                algorithm = "PBKDF2WithHmacSHA256"
            )
        )
    }
}
