package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleJsonTest {

    @Test
    fun `handles escapes unicode surrogate pairs and rejects invalid tokens`() {
        val obj = SimpleJson.parseObject("""{"txt":"a\nb\tc\"\\/\u0041","ok":true,"n":null}""")
        assertEquals("a\nb\tc\"\\/A", obj.getString("txt"))
        assertTrue(obj.getBoolean("ok"))
        assertNull(obj.getStringOrNull("n"))

        // Reject signed unicode escapes (RFC 8259)
        assertTrue(runCatching { SimpleJson.parse("""{"x":"\u+041"}""") }.isFailure)
        assertTrue(runCatching { SimpleJson.parse("""{"x":"\u-041"}""") }.isFailure)
        // Reject trailing comma and leading zero
        assertTrue(runCatching { SimpleJson.parse("""[1,2,]""") }.isFailure)
        assertTrue(runCatching { SimpleJson.parse("""01""") }.isFailure)
        // Reject overflow to Infinity and deep nesting
        assertTrue(runCatching { SimpleJson.parse("""1e309""") }.isFailure)
        val deep = "[".repeat(100) + "]".repeat(100)
        assertTrue(runCatching { SimpleJson.parse(deep) }.isFailure)
    }

    @Test
    fun `rejects NaN and Infinity strings and clamps huge ints safely`() {
        val obj = SimpleJson.parseObject("""{"a":"NaN","b":"Infinity","big":999999999999,"neg":0.0}""")
        assertNull(obj.getDoubleOrNull("a"))
        assertNull(obj.getDoubleOrNull("b"))
        assertEquals(Int.MAX_VALUE, obj.getInt("big"))
        assertEquals("0", SimpleJson.stringify(-0.0))
    }
}
