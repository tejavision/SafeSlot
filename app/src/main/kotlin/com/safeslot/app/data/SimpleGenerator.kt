package com.safeslot.app.data

import java.security.SecureRandom

object SimpleGenerator {
    private val random = SecureRandom()
    private const val LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
    private const val DIGITS = "23456789"
    private const val SYMBOLS = "!@#\$%&*_-"

    fun generate(length: Int = 14, includeSymbols: Boolean = true): String {
        val pool = LETTERS + DIGITS + if (includeSymbols) SYMBOLS else ""
        return (1..length.coerceIn(6, 40))
            .map { pool[random.nextInt(pool.length)] }
            .joinToString("")
    }

    fun generatePin(digits: Int = 6): String =
        (1..digits.coerceIn(4, 10)).map { random.nextInt(10) }.joinToString("")
}
