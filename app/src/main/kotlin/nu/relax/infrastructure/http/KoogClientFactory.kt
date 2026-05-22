package nu.relax.infrastructure.http

import ai.koog.http.client.KoogHttpClient
import ai.koog.http.client.ktor.fromKtorClient
import ai.koog.prompt.executor.clients.openai.OpenAIClientSettings
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.contentType
import nu.relax.GrokConfig

fun buildGrokExecutor(config: GrokConfig): MultiLLMPromptExecutor {
    val ktorClient =
        HttpClient(CIO) {
            install(HttpTimeout) {
                requestTimeoutMillis = 180_000
                connectTimeoutMillis = 15_000
                socketTimeoutMillis = 180_000
            }
            engine {
                requestTimeout = 180_000
            }
            defaultRequest {
                url(config.baseUrl)
                contentType(ContentType.Application.Json)
                header("Authorization", "Bearer ${config.apiKey}")
            }
        }
    return MultiLLMPromptExecutor(
        OpenAILLMClient(
            settings = OpenAIClientSettings(baseUrl = config.baseUrl),
            httpClient =
                KoogHttpClient.fromKtorClient(
                    clientName = "xai",
                    logger = KotlinLogging.logger("koog.xai"),
                    baseClient = ktorClient,
                ),
        ),
    )
}
