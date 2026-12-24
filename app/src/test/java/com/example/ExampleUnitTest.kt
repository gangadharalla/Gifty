package com.example

import com.example.data.buildRetailerLinks
import com.example.data.currencySymbol
import com.example.data.formatMoney
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun currencySymbols_matchExpectedCodes() {
        assertEquals("$", currencySymbol("USD"))
        assertEquals("€", currencySymbol("EUR"))
        assertEquals("£", currencySymbol("GBP"))
        assertEquals("₹", currencySymbol("INR"))
    }

    @Test
    fun formatMoney_handlesWholeAndFractionalValues() {
        assertEquals("$45", formatMoney(45.0, "USD"))
        assertEquals("€29.50", formatMoney(29.5, "EUR"))
    }

    @Test
    fun retailerLinks_generateValidShoppingUrls() {
        val links = buildRetailerLinks(
            title = "Ceramic Matcha Set",
            keywords = "ceramic matcha whisk set",
            priceLabel = "Est. $42",
            personalizable = true
        )
        assertTrue(links.size >= 4)
        assertTrue(links.all { it.url.startsWith("https://") })
        assertTrue(links.any { it.merchant == "Etsy" })
        assertTrue(links.any { it.merchant == "Amazon" })
    }
}
