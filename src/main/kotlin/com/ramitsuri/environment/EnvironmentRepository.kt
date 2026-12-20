package com.ramitsuri.environment

import java.util.*

class EnvironmentRepository(
    private val envProvider: (String) -> String? = System::getenv,
    private val properties: Properties = loadDefaultProperties(),
) {

    fun getDbUrl() = envProvider("DB_URL") ?: properties.getProperty("DB_URL") ?: ""

    fun getDbDriver() = envProvider("DB_DRIVER") ?: properties.getProperty("DB_DRIVER") ?: ""

    fun getDbUsername() = envProvider("DB_USERNAME") ?: properties.getProperty("DB_USERNAME") ?: ""

    fun getDbPassword() = envProvider("DB_PASSWORD") ?: properties.getProperty("DB_PASSWORD") ?: ""

    fun getJwtSecret(): String {
        val value = envProvider("JWT_SECRET") ?: properties.getProperty("JWT_SECRET")
        if (value.isNullOrBlank()) {
            throw IllegalStateException("Missing required env var: JWT_SECRET")
        }
        return value
    }

    fun getJwtIssuer(): String {
        val value = envProvider("JWT_ISSUER") ?: properties.getProperty("JWT_ISSUER")
        if (value.isNullOrBlank()) {
            throw IllegalStateException("Missing required env var: JWT_ISSUER")
        }
        return value
    }

    // Defaults to enabled so production behavior doesn't change
    fun pushMessagesEnabled(): Boolean =
        envProvider("PUSH_MESSAGES_ENABLED")?.toBoolean()
            ?: properties.getProperty("PUSH_MESSAGES_ENABLED")?.toBoolean()
            ?: true

    fun addDummyData(): Boolean =
        envProvider("ADD_DUMMY_DATA")?.toBoolean() ?: properties.getProperty("ADD_DUMMY_DATA")?.toBoolean() ?: false

    companion object {
        private fun loadDefaultProperties(): Properties {
            val properties = Properties()
            val rootPath = EnvironmentRepository::class.java.getResourceAsStream("/env.properties")
            if (rootPath != null) {
                rootPath.use { properties.load(it) }
            }
            return properties
        }
    }
}
