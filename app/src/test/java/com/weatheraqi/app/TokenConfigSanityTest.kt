package com.weatheraqi.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenConfigSanityTest {
    @Test
    fun blankOrPlaceholderTokenIsNotConfigured() {
        assertFalse(isTokenConfigured(""))
        assertFalse(isTokenConfigured("   "))
        assertFalse(isTokenConfigured("replace_with_your_waqi_token"))
    }

    @Test
    fun nonEmptyRealLikeTokenIsConfigured() {
        assertTrue(isTokenConfigured("sample-non-secret-token-123"))
    }
}
