package com.github.kusl.wifiweakspot.core.util

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/** Wall-clock time in epoch milliseconds. */
fun nowMillis(): Long = System.currentTimeMillis()

fun randomId(): String = java.util.UUID.randomUUID().toString()

/** Locale-independent fixed-point formatting, e.g. 3.14159 to "3.1". */
fun Number.fixed(decimals: Int): String {
    val value = toDouble()
    if (!value.isFinite()) return value.toString()
    if (decimals <= 0) return value.roundToLong().toString()
    val factor = 10.0.pow(decimals)
    val scaled = (abs(value) * factor).roundToLong()
    val whole = scaled / factor.toLong()
    val fraction = (scaled % factor.toLong()).toString().padStart(decimals, '0')
    return (if (value < 0 && scaled != 0L) "-" else "") + "$whole.$fraction"
}
