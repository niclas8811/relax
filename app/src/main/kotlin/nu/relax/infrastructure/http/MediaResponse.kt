package nu.relax.infrastructure.http

import io.ktor.client.statement.HttpResponse
import io.ktor.http.isSuccess
import java.io.IOException

internal fun HttpResponse.requireSuccess(provider: String): HttpResponse {
    if (!status.isSuccess()) {
        throw IOException(provider + " returned HTTP status " + status.value)
    }
    return this
}
