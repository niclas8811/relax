package nu.relax.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.json.Json
import nu.relax.GrokConfig
import nu.relax.domain.RelaxScene

private val logger = KotlinLogging.logger {}

class SceneAgent(
    private val executor: MultiLLMPromptExecutor,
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
        val seed = MUSICAL_SEEDS.random()
        logger.info { "musical seed: $seed" }
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = SYSTEM_PROMPT + musicSeedClause(seed),
                temperature = 0.4,
            )
        val raw = agent.run(userPrompt)
        logger.info { "scene raw response: ${raw.take(300)}" }
        return Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
    }

    suspend fun surprise(): RelaxScene {
        val seed = MUSICAL_SEEDS.random()
        logger.info { "musical seed (surprise): $seed" }
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = SURPRISE_PROMPT + musicSeedClause(seed),
                temperature = 0.9,
            )
        val raw = agent.run("Hitta på en oväntad, avslappnande scen åt mig nu.")
        logger.info { "surprise raw response: ${raw.take(300)}" }
        return Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
    }

    private fun musicSeedClause(seed: String): String =
        "\n\nVIKTIGT för musicQuery denna gång: använd \"$seed\" som musikalisk stil/instrument. Bygg din musicQuery runt denna stil."

    private fun extractJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        val start = trimmed.indexOf("{")
        val end = trimmed.lastIndexOf("}")
        require(start >= 0 && end > start) { "No JSON object found in response: $trimmed" }
        return trimmed.substring(start, end + 1)
    }
}

private val MUSICAL_SEEDS =
    listOf(
        "solo piano",
        "classical guitar",
        "celtic harp",
        "string quartet",
        "cello solo",
        "violin minimalist",
        "synth pads ambient",
        "lo-fi beats chill",
        "neoclassical piano",
        "tibetan singing bowls",
        "drone ambient",
        "shakuhachi flute meditation",
        "post-rock instrumental",
        "ethereal choir",
        "icelandic ambient",
        "minimalist piano like Einaudi",
        "jazz piano late night",
        "ambient electronic Brian Eno",
        "gregorian chant",
        "film score cinematic strings",
        "harp and flute meditation",
        "japanese koto traditional",
        "indian classical sitar",
        "spanish classical guitar",
        "scandinavian folk acoustic",
    )

private val SYSTEM_PROMPT =
    """
    Du tolkar en användares fritext om en miljö de vill slappna av i.
    Returnera ENDAST ett JSON-objekt:
    {
      "imageQuery": "<engelska söktermer för en avslappnande, landskaplig bild på Unsplash (fallback om video saknas), 2-4 ord, t.ex. 'sarek mountain lake' eller 'maldives underwater coral'>",
      "videoQuery": "<engelska söktermer för ett lugnt, långsamt rörligt landskaps-stockclip på Pexels, 2-4 ord. Tänk på vad som loopar snyggt: 'clouds time lapse', 'ocean waves slow', 'forest sunlight', 'campfire close up', 'underwater coral'. Undvik människor, fordon, snabba rörelser.>",
      "musicQuery": "<engelska söktermer för en lång lugn INSTRUMENTAL MUSIKVIDEO på YouTube som passar miljöns stämning. ENDAST musik (piano, gitarr, strängar, syntar, ambient music) — ABSOLUT INGA naturljud, vatten, vind, regn, vågor, fågelsång, ASMR eller soundscapes. T.ex. 'calm piano music 1 hour', 'cinematic ambient music relaxing', 'deep focus instrumental music'>",
      "mood": "<ett svenskt ord, t.ex. lugn, mäktig, drömsk, varm, kall>",
      "poeticText": "<en mening på svenska, max 80 tecken, som målar bilden poetiskt>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()

private val SURPRISE_PROMPT =
    """
    Användaren bad om en överraskning. Hitta på en specifik, oväntad och avslappnande scen.
    Välj antingen NATUR eller RYMD/KOSMOS — variera mellan dessa, undvik att alltid välja samma.

    NATUR: lugna miljöer från jorden — bergslandskap, hav, skogar, öknar, polarregioner, vulkanlandskap, korallrev, mossiga skogar, ovanliga väderfenomen, mindre kända naturplatser. Variation i klimat, tid på dygnet, årstid. INGA städer, INGA människomiljöer, INGA byggnader.

    RYMD/KOSMOS: galaxer, nebulosor, planeter och deras månar, asteroidbälten, stjärnsamlingar, svarta hål, supernovarester, kometer, vyer från rymdfärja eller satellit, fjärran solsystem, mjölkvägen från jorden, norrsken från rymden. Spegla det majestätiska och stilla.

    Undvik klyschor som "tropisk strand" eller "tät skog" — välj specifika, mindre kända platser eller fenomen.

    Returnera ENDAST ett JSON-objekt:
    {
      "seedPrompt": "<en kort beskrivning på svenska, 3-8 ord, t.ex. 'gryning över patagoniska glaciärer', 'andromedagalaxen i fjärran', 'mossig skog i Olympic National Park', 'saturnus ringar i närbild'>",
      "imageQuery": "<engelska söktermer för Unsplash-fallback, 2-4 ord>",
      "videoQuery": "<engelska söktermer för Pexels-stockclip, 2-4 ord. För natur: 'forest sunlight slow', 'ocean waves drone', 'aurora timelapse'. För rymd: 'nebula slow', 'galaxy stars space', 'earth from space'. Långsamt rörligt, ingen människa.>",
      "musicQuery": "<engelska söktermer för lugn INSTRUMENTAL musikvideo på YouTube. ENDAST musik (piano, gitarr, strängar, ambient) — INGA naturljud, ASMR, soundscapes.>",
      "mood": "<ett svenskt ord>",
      "poeticText": "<en mening på svenska, max 80 tecken, poetisk>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()
