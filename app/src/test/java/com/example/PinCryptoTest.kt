package com.example

import com.example.data.PinCrypto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PinCryptoTest {

    @Test
    fun `hash and verify matching 4-digit pin succeeds`() {
        val salt = PinCrypto.generateSaltBase64()
        val hash = PinCrypto.hashPin("2580", salt)
        assertTrue(PinCrypto.verifyPin("2580", salt, hash))
    }

    @Test
    fun `wrong pin or blank salt fails verification`() {
        val salt = PinCrypto.generateSaltBase64()
        val hash = PinCrypto.hashPin("1234", salt)
        assertFalse(PinCrypto.verifyPin("1235", salt, hash))
        assertFalse(PinCrypto.verifyPin("1234", "", hash))
        assertFalse(PinCrypto.verifyPin("1234", salt, ""))
    }

    @Test
    fun `different salts produce distinct hashes`() {
        val s1 = PinCrypto.generateSaltBase64()
        val s2 = PinCrypto.generateSaltBase64()
        assertNotEquals(PinCrypto.hashPin("9999", s1), PinCrypto.hashPin("9999", s2))
    }
}
