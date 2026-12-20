package com.ramitsuri.environment

import java.util.*

class EnvironmentRepository {
    private val properties = Properties()

    init {
        val rootPath = object {}.javaClass.getResourceAsStream("/env.properties")
        if (rootPath != null) {
            properties.load(rootPath)
        }
    }

    fun getDbUrl() = System.getenv("DB_URL") ?: properties.getProperty("DB_URL") ?: ""

    fun getDbDriver() = System.getenv("DB_DRIVER") ?: properties.getProperty("DB_DRIVER") ?: ""

    fun getDbUsername() = System.getenv("DB_USERNAME") ?: properties.getProperty("DB_USERNAME") ?: ""

    fun getDbPassword() = System.getenv("DB_PASSWORD") ?: properties.getProperty("DB_PASSWORD") ?: ""

    fun getJwtSecret(): String {
        val value = System.getenv("JWT_SECRET") ?: properties.getProperty("JWT_SECRET")
        if (value.isNullOrBlank()) {
            throw IllegalStateException("Missing required env var: JWT_SECRET")
        }
        return value
    }

    fun getJwtIssuer(): String {
        val value = System.getenv("JWT_ISSUER") ?: properties.getProperty("JWT_ISSUER")
        if (value.isNullOrBlank()) {
            throw IllegalStateException("Missing required env var: JWT_ISSUER")
        }
        return value
    }

    // Defaults to enabled so production behavior doesn't change
    fun pushMessagesEnabled(): Boolean =
        System.getenv("PUSH_MESSAGES_ENABLED")?.toBoolean()
            ?: properties.getProperty("PUSH_MESSAGES_ENABLED")?.toBoolean()
            ?: true

    fun addDummyData(): Boolean =
        System.getenv("ADD_DUMMY_DATA")?.toBoolean() ?: properties.getProperty("ADD_DUMMY_DATA")?.toBoolean() ?: false
}
