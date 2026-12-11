package com.github.kusl.wifiweakspot.core.util

import java.io.Closeable
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test

class CloseablesTest {
    @Test
    fun closesTheResource() {
        var closed = 0
        Closeable { closed++ }.closeQuietly()
        assertEquals(1, closed)
    }

    @Test
    fun swallowsIoExceptions() {
        Closeable { throw IOException("socket already gone") }.closeQuietly()
    }

    @Test(expected = IllegalStateException::class)
    fun rethrowsAnythingElse() {
        Closeable { throw IllegalStateException("bug") }.closeQuietly()
    }
}
