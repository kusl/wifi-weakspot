package com.github.kusl.wifiweakspot.core.util

import java.io.Closeable
import java.io.IOException

/**
 * Closes this and ignores an [IOException]. Only for cleanup of a resource that is being
 * abandoned anyway (a cancelled scan, a `finally` block), where a failed close changes nothing.
 * Anything other than an [IOException] is still thrown: that is a bug, not a cleanup hiccup.
 */
fun Closeable.closeQuietly() {
    try {
        close()
    } catch (_: IOException) {
    }
}
