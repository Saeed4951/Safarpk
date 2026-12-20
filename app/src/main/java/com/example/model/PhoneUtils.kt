package com.example.model

/**
 * Strips any leading +92 / 0092 / 92 / 0 prefix and non-digits so Pakistan mobile numbers
 * never show duplicate "+92" prefixes in input fields or saved profiles.
 */
fun normalizePkPhoneLocal(raw: String): String {
    var digits = raw.filter { it.isDigit() }
    while (digits.startsWith("0092")) {
        digits = digits.removePrefix("0092")
    }
    while (digits.startsWith("92") && digits.length > 10) {
        digits = digits.removePrefix("92")
    }
    while (digits.startsWith("0") && digits.length > 10) {
        digits = digits.removePrefix("0")
    }
    if (digits.startsWith("0") && digits.length <= 10 && digits.length >= 2 && digits[1] == '3') {
        digits = digits.removePrefix("0")
    }
    val clipped = digits.take(10)
    return if (clipped.length > 3) {
        "${clipped.take(3)} ${clipped.drop(3)}"
    } else {
        clipped
    }
}

/**
 * Formats a raw phone string into a single normalized "+92 3XX XXXXXXX" string (or empty).
 */
fun formatPkPhone(raw: String): String {
    val local = normalizePkPhoneLocal(raw)
    return if (local.isBlank()) "" else "+92 $local"
}
