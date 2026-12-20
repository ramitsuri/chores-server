package com.ramitsuri.plugins

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.testApplication
import kotlinx.serialization.SerializationException
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class StatusPagesTest {

    @Test
    fun testIllegalArgumentExceptionReturnsBadRequest() = testApplication {
        application {
            configureStatusPages()
            configureSerialization()
            routing {
                get("/illegal-argument") {
                    throw IllegalArgumentException("Invalid argument")
                }
                get("/invalid-uuid") {
                    UUID.fromString("invalid-uuid")
                }
            }
        }

        val response1 = client.get("/illegal-argument")
        assertEquals(HttpStatusCode.BadRequest, response1.status)

        val response2 = client.get("/invalid-uuid")
        assertEquals(HttpStatusCode.BadRequest, response2.status)
    }

    @Test
    fun testDateTimeParseExceptionReturnsBadRequest() = testApplication {
        application {
            configureStatusPages()
            configureSerialization()
            routing {
                get("/date-parse-error") {
                    throw DateTimeParseException("Invalid date", "abc", 0)
                }
            }
        }

        val response = client.get("/date-parse-error")
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun testBadRequestExceptionReturnsBadRequest() = testApplication {
        application {
            configureStatusPages()
            configureSerialization()
            routing {
                get("/bad-request") {
                    throw BadRequestException("Bad request")
                }
            }
        }

        val response = client.get("/bad-request")
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun testSerializationExceptionReturnsBadRequest() = testApplication {
        application {
            configureStatusPages()
            configureSerialization()
            routing {
                get("/serialization-error") {
                    throw SerializationException("Serialization failed")
                }
            }
        }

        val response = client.get("/serialization-error")
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    @Test
    fun testUnhandledExceptionReturnsInternalServerErrorWithoutStackTrace() = testApplication {
        application {
            configureStatusPages()
            configureSerialization()
            routing {
                get("/unhandled") {
                    throw RuntimeException("Secret DB password connection error at line 42")
                }
            }
        }

        val response = client.get("/unhandled")
        assertEquals(HttpStatusCode.InternalServerError, response.status)
        val body = response.bodyAsText()
        assertFalse(body.contains("RuntimeException"))
        assertFalse(body.contains("Secret DB password"))
        assertFalse(body.contains("at com.ramitsuri"))
    }
}
