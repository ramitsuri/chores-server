package com.ramitsuri.environment

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class EnvironmentRepositoryTest {

    @Test
    fun testGetJwtSecretReturnsEnvValue() {
        val env = mapOf("JWT_SECRET" to "test_secret")
        val repo = EnvironmentRepository(envProvider = env::get, properties = Properties())
        assertEquals("test_secret", repo.getJwtSecret())
    }

    @Test
    fun testGetJwtIssuerReturnsEnvValue() {
        val env = mapOf("JWT_ISSUER" to "test_issuer")
        val repo = EnvironmentRepository(envProvider = env::get, properties = Properties())
        assertEquals("test_issuer", repo.getJwtIssuer())
    }

    @Test
    fun testGetJwtSecretThrowsWhenMissingOrBlank() {
        val missingRepo = EnvironmentRepository(envProvider = { null }, properties = Properties())
        assertFailsWith<IllegalStateException> { missingRepo.getJwtSecret() }

        val blankRepo = EnvironmentRepository(envProvider = { "   " }, properties = Properties())
        assertFailsWith<IllegalStateException> { blankRepo.getJwtSecret() }
    }

    @Test
    fun testGetJwtIssuerThrowsWhenMissingOrBlank() {
        val missingRepo = EnvironmentRepository(envProvider = { null }, properties = Properties())
        assertFailsWith<IllegalStateException> { missingRepo.getJwtIssuer() }

        val blankRepo = EnvironmentRepository(envProvider = { "   " }, properties = Properties())
        assertFailsWith<IllegalStateException> { blankRepo.getJwtIssuer() }
    }
}
