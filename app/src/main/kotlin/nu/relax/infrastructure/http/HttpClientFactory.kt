package nu.relax.infrastructure.http

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Central factory for Ktor HttpClients used by the media clients and agent.
 * Keeps timeout, JSON, and auth configuration in one place.
 *
 * Tests can pass a pre-configured client (e.g. with MockEngine) via the
 * optional `httpClient` parameter on the individual *Client constructors.
 */
object HttpClientFactory {
    fun create(
        baseUrl: String? = null,
        bearerToken: String? = null,
        apiKeyHeader: String? = null, // e.g. "Client-ID xxx" for Unsplash
        timeoutMs: Long = 30_000,
        installJson: Boolean = true,
    ): HttpClient =
        HttpClient(CIO) {
            install(HttpTimeout) {
                requestTimeoutMillis = timeoutMs
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = timeoutMs
            }

            if (installJson) {
                install(ContentNegotiation) {
                    json(Json { ignoreUnknownKeys = true })
                }
            }

            if (!baseUrl.isNullOrBlank()) {
                defaultRequest {
                    url(baseUrl)
                }
            }

            when {
                !bearerToken.isNullOrBlank() -> {
                    defaultRequest {
                        headers.append("Authorization", "Bearer $bearerToken")
                        headers.append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    }
                }

                !apiKeyHeader.isNullOrBlank() -> {
                    defaultRequest {
                        headers.append("Authorization", apiKeyHeader)
                        headers.append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    }
                }
            }
        }

    /**
     * Convenience for the Grok/Koog agent path (very long timeouts).
     */
    fun createForAgent(
        baseUrl: String,
        bearerToken: String,
    ): HttpClient =
        create(
            baseUrl = baseUrl,
            bearerToken = bearerToken,
            timeoutMs = 180_000,
        )
}
