package com.example.regina_app

import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun regex_isCorrect() {
        val pattern = """https?://[^\s,;!?()\[\]'"]+"""
        val regex = pattern.toRegex()
        assertTrue(regex.containsMatchIn("https://google.com"))
        assertEquals("https://google.com", regex.find("some text https://google.com and more")?.value)
    }
}