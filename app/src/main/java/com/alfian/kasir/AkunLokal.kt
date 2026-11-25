package com.alfian.kasir

import android.content.Context
import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class AkunLokal(context: Context) {

    private val prefs = context.getSharedPreferences(
        "akun_lokal",
        Context.MODE_PRIVATE
    )

    private val random = SecureRandom()

    fun sudahTerdaftar(): Boolean {
        return prefs.getBoolean("terdaftar", false)
    }

    fun ambilUsername(): String {
        return prefs.getString("username", "") ?: ""
    }

    private fun buatHash(
        password: String,
        salt: ByteArray
    ): ByteArray {
        val algoritma = if (Build.VERSION.SDK_INT >= 26) {
            "PBKDF2WithHmacSHA256"
        } else {
            "PBKDF2WithHmacSHA1"
        }

        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            120000,
            256
        )

        return try {
            SecretKeyFactory.getInstance(algoritma)
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun daftar(username: String, password: String): Boolean {
        if (sudahTerdaftar()) return false
        if (username.isBlank() || password.isEmpty()) return false

        val salt = ByteArray(16)
        random.nextBytes(salt)

        val hash = buatHash(password, salt)

        prefs.edit()
            .putBoolean("terdaftar", true)
            .putString("username", username.trim())
            .putString(
                "salt",
                Base64.encodeToString(salt, Base64.NO_WRAP)
            )
            .putString(
                "hash",
                Base64.encodeToString(hash, Base64.NO_WRAP)
            )
            .apply()

        return true
    }

    fun verifikasi(username: String, password: String): Boolean {
        if (!sudahTerdaftar()) return false
        if (username != ambilUsername()) return false

        return cocokPassword(password)
    }

    private fun cocokPassword(password: String): Boolean {
        val saltTersimpan = prefs.getString("salt", null) ?: return false
        val hashTersimpan = prefs.getString("hash", null) ?: return false

        return try {
            val salt = Base64.decode(saltTersimpan, Base64.NO_WRAP)
            val hashAsli = Base64.decode(hashTersimpan, Base64.NO_WRAP)
            val hashMasukan = buatHash(password, salt)

            MessageDigest.isEqual(hashAsli, hashMasukan)
        } catch (_: Exception) {
            false
        }
    }

    fun gantiUsername(
        usernameBaru: String,
        passwordSaatIni: String
    ): Boolean {
        if (!sudahTerdaftar()) return false
        if (usernameBaru.isBlank()) return false
        if (!cocokPassword(passwordSaatIni)) return false

        prefs.edit()
            .putString("username", usernameBaru.trim())
            .apply()

        return true
    }

    fun gantiPassword(
        passwordLama: String,
        passwordBaru: String
    ): Boolean {
        if (!sudahTerdaftar()) return false
        if (passwordBaru.isEmpty()) return false
        if (!cocokPassword(passwordLama)) return false

        val saltBaru = ByteArray(16)
        random.nextBytes(saltBaru)

        val hashBaru = buatHash(passwordBaru, saltBaru)

        prefs.edit()
            .putString(
                "salt",
                Base64.encodeToString(saltBaru, Base64.NO_WRAP)
            )
            .putString(
                "hash",
                Base64.encodeToString(hashBaru, Base64.NO_WRAP)
            )
            .apply()

        return true
    }
}
