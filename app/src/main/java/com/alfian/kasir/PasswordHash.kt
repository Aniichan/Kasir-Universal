package com.alfian.kasir

import java.security.MessageDigest
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHash {

    fun hash(password: String, salt: ByteArray, algorithm: String): ByteArray {
        val spec = PBEKeySpec(
            password.toCharArray(),
            salt,
            120000,
            256
        )

        return try {
            SecretKeyFactory.getInstance(algorithm)
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun cocok(
        password: String,
        salt: ByteArray,
        hashAsli: ByteArray,
        algorithm: String
    ): Boolean {
        val hashMasukan = hash(password, salt, algorithm)
        return MessageDigest.isEqual(hashAsli, hashMasukan)
    }
}
