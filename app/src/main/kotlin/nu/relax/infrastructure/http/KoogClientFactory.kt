package nu.relax.infrastructure.http

import ai.koog.http.client.KoogHttpClient
import ai.koog.http.client.ktor.fromKtorClient
import ai.koog.prompt.executor.clients.openai.OpenAIClientSettings
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.engine.HttpClientEngine
import nu.relax.GrokConfig

/**
 * Builds the Koog prompt executor for xAI/Grok (OpenAI-compatible Chat Completions).
 * [engine] is only for tests (e.g. Ktor MockEngine); production uses CIO.
 */
fun buildGrokExecutor(
    config: GrokConfig,
    engine: HttpClientEngine? = null,
): MultiLLMPromptExecutor {
    val ktorClient =
        HttpClientFactory.createForAgent(
            baseUrl = config.baseUrl,
            bearerToken = config.apiKey,
            engine = engine,
        )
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
