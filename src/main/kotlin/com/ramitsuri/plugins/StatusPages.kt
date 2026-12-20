package com.ramitsuri.plugins

import com.ramitsuri.models.Error
import com.ramitsuri.models.ErrorCode
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import kotlinx.serialization.SerializationException
import java.time.format.DateTimeParseException

fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<IllegalArgumentException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                Error(ErrorCode.UNKNOWN, "Invalid request")
            )
        }
        exception<DateTimeParseException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                Error(ErrorCode.UNKNOWN, "Invalid request")
            )
        }
        exception<BadRequestException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                Error(ErrorCode.UNKNOWN, "Invalid request")
            )
        }
        exception<SerializationException> { call, _ ->
            call.respond(
                HttpStatusCode.BadRequest,
                Error(ErrorCode.UNKNOWN, "Invalid request")
            )
        }
        exception<Throwable> { call, cause ->
            call.application.log.error("Unhandled exception", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                Error(ErrorCode.INTERNAL_ERROR, "Internal server error")
            )
        }
    }
}
