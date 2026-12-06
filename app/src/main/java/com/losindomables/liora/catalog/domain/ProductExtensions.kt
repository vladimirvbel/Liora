package com.losindomables.liora.catalog.domain

import java.text.NumberFormat
import java.util.Currency

fun Product.formattedPrice(): String {
    return runCatching {
        NumberFormat.getCurrencyInstance().apply {
            currency = Currency.getInstance(this@formattedPrice.currency)
        }.format(this.price)
    }.getOrElse {
        "$currency ${price.toPlainString()}"
    }
}
