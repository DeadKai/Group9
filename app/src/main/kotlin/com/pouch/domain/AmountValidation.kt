package com.pouch.domain

import java.math.BigDecimal

const val MAX_AMOUNT_CENTS = 1_000_000L

const val MAX_AMOUNT_ERROR = "Maximum amount is €10,000.00"

fun amountValidationError(
    value: String,
    allowZero: Boolean = false
): String? {
    val normalized = value.trim().replace(',', '.')

    if (normalized.isBlank()) {
        return "Enter an amount"
    }

    val amount = normalized.toBigDecimalOrNull()
        ?: return "Enter a valid amount, e.g. 12.50"

    if (amount.signum() < 0) {
        return "Amount cannot be negative"
    }

    if (amount > BigDecimal.valueOf(MAX_AMOUNT_CENTS, 2)) {
        return MAX_AMOUNT_ERROR
    }

    if (!Regex("""\d+(\.\d{1,2})?""").matches(normalized)) {
        return "Enter a valid amount, e.g. 12.50"
    }

    if (!allowZero && amount.signum() == 0) {
        return "Amount must be greater than 0"
    }

    return null
}

fun parseValidatedAmount(
    value: String,
    allowZero: Boolean = false
): Long? {
    if (amountValidationError(value, allowZero) != null) {
        return null
    }

    return value.trim()
        .replace(',', '.')
        .toBigDecimal()
        .movePointRight(2)
        .longValueExact()
}

fun amountCentsValidationError(
    cents: Long,
    allowZero: Boolean = false
): String? {
    return when {
        cents < 0L ->
            "Amount cannot be negative"

        cents > MAX_AMOUNT_CENTS ->
            MAX_AMOUNT_ERROR

        !allowZero && cents == 0L ->
            "Amount must be greater than 0"

        else -> null
    }
}