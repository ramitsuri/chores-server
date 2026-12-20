package com.ramitsuri.environment

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class EnvironmentRepositoryTest {

    @Test
    fun testGetJwtSecretReturnsNonBlankValue() {
        val repo = EnvironmentRepository()
        val secret = repo.getJwtSecret()
        assertNotNull(secret)
        assertTrue(secret.isNotBlank())
    }

    @Test
    fun testGetJwtIssuerReturnsNonBlankValue() {
        val repo = EnvironmentRepository()
        val issuer = repo.getJwtIssuer()
        assertNotNull(issuer)
        assertTrue(issuer.isNotBlank())
    }
}
