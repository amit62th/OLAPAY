package com.example

import com.example.network.PaymentGatewayClient
import com.example.security.CryptoVault
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `password hashing and verification work with unique salts`() {
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashPassword("ApexOwnerPass#2026", salt)
        assertTrue(CryptoVault.verifyPassword("ApexOwnerPass#2026", salt, hash))
        assertFalse(CryptoVault.verifyPassword("WrongPass", salt, hash))

        val secret = "owner.finance@okicici"
        val encrypted = CryptoVault.encrypt(secret)
        assertFalse(encrypted == secret)
        assertEquals(secret, CryptoVault.decrypt(encrypted))
    }

    @Test
    fun `utr and upi masking hides sensitive prefix characters`() {
        assertEquals("****6789", CryptoVault.maskUtr("UTR123456789"))
        assertEquals("aa***v@okaxis", CryptoVault.maskUpiId("aarav@okaxis"))
    }

    @Test
    fun `gateway client rejects non-https and loopback SSRF targets`() {
        val client = PaymentGatewayClient()
        assertFalse(client.isValidPublicHttpsEndpoint("http://payments.example.com/verify"))
        assertFalse(client.isValidPublicHttpsEndpoint("https://localhost/verify"))
        assertFalse(client.isValidPublicHttpsEndpoint("https://127.0.0.1/verify"))
        assertFalse(client.isValidPublicHttpsEndpoint("https://169.254.169.254/latest"))
        assertFalse(client.isValidPublicHttpsEndpoint("https://192.168.1.10/verify"))
    }

    @Test
    fun `six character admin pin hashes and verifies securely`() {
        val salt = CryptoVault.generateSaltBase64()
        val hash = CryptoVault.hashPassword("482910", salt)
        assertTrue(CryptoVault.verifyPassword("482910", salt, hash))
        assertFalse(CryptoVault.verifyPassword("482911", salt, hash))
        assertFalse(CryptoVault.verifyPassword("", salt, hash))
    }
}
