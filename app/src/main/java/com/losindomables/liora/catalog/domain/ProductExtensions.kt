package com.losindomables.liora.catalog.domain

import java.text.NumberFormat
import java.util.Currency

fun Product.formattedPrice(): String {
    return NumberFormat.getCurrencyInstance().apply {
        currency = Currency.getInstance(this@formattedPrice.currency)
    }.format(this.price)
}