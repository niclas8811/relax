package nu.relax.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.json.Json
import nu.relax.GrokConfig
import nu.relax.domain.RelaxScene

private val logger = KotlinLogging.logger {}

class SceneAgent(
    private val executor: SingleLLMPromptExecutor,
    private val grokConfig: GrokConfig,
) {
    private val model =
        LLModel(
            provider = LLMProvider.OpenAI,
            id = grokConfig.model,
            capabilities =
                listOf(
                    LLMCapability.Temperature,
                    LLMCapability.Completion,
                    LLMCapability.OpenAIEndpoint.Completions,
                ),
        )

    suspend fun describe(userPrompt: String): RelaxScene {
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = SYSTEM_PROMPT,
                temperature = 0.4,
            )
        val raw = agent.run(userPrompt)
        logger.info { "scene raw response: ${raw.take(300)}" }
        return Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
    }

    private fun extractJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        val start = trimmed.indexOf("{")
        val end = trimmed.lastIndexOf("}")
        require(start >= 0 && end > start) { "No JSON object found in response: $trimmed" }
        return trimmed.substring(start, end + 1)
    }
}

private val SYSTEM_PROMPT =
    """
    Du tolkar en användares fritext om en miljö de vill slappna av i.
    Returnera ENDAST ett JSON-objekt:
    {
      "imageQuery": "<engelska söktermer för en avslappnande, landskaplig bild på Unsplash, 2-4 ord, t.ex. 'sarek mountain lake' eller 'maldives underwater coral'>",
      "musicQuery": "<engelska söktermer för en lång ambient/avslappnande video på YouTube som passar miljön, t.ex. 'forest ambient music 1 hour' eller 'ocean waves underwater calm'>",
      "mood": "<ett svenskt ord, t.ex. lugn, mäktig, drömsk, varm, kall>",
      "poeticText": "<en mening på svenska, max 80 tecken, som målar bilden poetiskt>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()
