package nu.relax.infrastructure.http

import ai.koog.http.client.KoogHttpClient
import ai.koog.http.client.ktor.fromKtorClient
import ai.koog.prompt.executor.clients.openai.OpenAIClientSettings
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import nu.relax.GrokConfig

fun buildGrokExecutor(config: GrokConfig): MultiLLMPromptExecutor {
    val ktorClient =
        HttpClientFactory.createForAgent(
            baseUrl = config.baseUrl,
            bearerToken = config.apiKey,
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
