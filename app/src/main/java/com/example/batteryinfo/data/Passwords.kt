package com.example.batteryinfo.data

import java.security.MessageDigest

object Passwords {
    const val DEFAULT = "admin"
    private const val SALT = "masterio-v1"

    fun hash(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((SALT + value).toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    fun check(storedHash: String, input: String): Boolean =
        if (storedHash.isBlank()) {
            input == DEFAULT
        } else {
            // Сравнение с постоянным временем, чтобы не утекал префикс хэша.
            MessageDigest.isEqual(
                storedHash.toByteArray(Charsets.UTF_8),
                hash(input).toByteArray(Charsets.UTF_8)
            )
        }
}
