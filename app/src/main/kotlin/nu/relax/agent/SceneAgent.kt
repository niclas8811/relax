package nu.relax.agent

import ai.koog.agents.core.agent.AIAgent
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nu.relax.GrokConfig
import nu.relax.domain.RelaxScene
import kotlin.time.Duration.Companion.milliseconds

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
                systemPrompt = SYSTEM_PROMPT + softMusicSeedClause(seed),
                temperature = 0.4,
            )
        val raw = agent.run(userPrompt)
        logger.info { "scene raw response: ${raw.take(300)}" }
        val scene = Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
        validateScene(scene)
        return scene
    }

    suspend fun surprise(): RelaxScene {
        val musicSeed = MUSICAL_SEEDS.random()
        val sceneSeed = SCENE_SEEDS.random()
        logger.info { "surprise seeds — scene: $sceneSeed, music: $musicSeed" }
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = SURPRISE_PROMPT + sceneSeedClause(sceneSeed) + hardMusicSeedClause(musicSeed),
                temperature = 0.9,
            )
        val raw = agent.run("Hitta på en oväntad, lugn karibisk eller marin naturscen åt mig nu.")
        logger.info { "surprise raw response: ${raw.take(300)}" }
        val scene = Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
        validateScene(scene)
        return scene
    }

    private fun hardMusicSeedClause(seed: String): String =
        "\n\nVIKTIGT för musicQuery denna gång: använd \"$seed\" som musikalisk stil/instrument. Bygg din musicQuery runt denna stil."

    private fun softMusicSeedClause(seed: String): String =
        "\n\nLåt dig inspireras av \"$seed\" som musikalisk stil eller instrument. Prioritera stämningen från användarens beskrivning när du skapar musicQuery."

    private fun sceneSeedClause(seed: String): String =
        "\n\nVIKTIGT för denna scen: utgå från biomet/platsen \"$seed\". Bygg seedPrompt, imageQuery och videoQuery runt detta tema (men håll dig till naturkraven ovan)."

    private fun extractJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        val start = trimmed.indexOf("{")
        val end = trimmed.lastIndexOf("}")
        if (start < 0 || end <= start) {
            throw SceneGenerationException("No JSON object found in agent response")
        }
        return trimmed.substring(start, end + 1)
    }

    private fun validateScene(scene: RelaxScene) {
        require(scene.imageQuery.isNotBlank()) { "imageQuery must not be blank" }
        require(scene.videoQuery.isNotBlank()) { "videoQuery must not be blank" }
        require(scene.musicQuery.isNotBlank()) { "musicQuery must not be blank" }
        require(scene.mood.isNotBlank()) { "mood must not be blank" }
        require(scene.poeticText.isNotBlank()) { "poeticText must not be blank" }
    }

    private class SceneGenerationException(
        message: String,
    ) : RuntimeException(message)
}

@Serializable
private data class SeedsFile(
    val sceneSeeds: List<String>,
    val musicalSeeds: List<String>,
)

private val seeds: SeedsFile by lazy {
    val text =
        SceneAgent::class.java.classLoader
            .getResource("seeds.json")
            ?.readText()
            ?: error("seeds.json not found on classpath")
    Json.decodeFromString(SeedsFile.serializer(), text)
}

private val SCENE_SEEDS: List<String> get() = seeds.sceneSeeds
private val MUSICAL_SEEDS: List<String> get() = seeds.musicalSeeds

private val SYSTEM_PROMPT =
    """
    Du tolkar en användares fritext om en miljö de vill slappna av i.
    Appen har ett mjukt karibiskt/pirat-tema (Captain's Cave) — om användaren är vag, luta mot lugn ocean, lagun, korall, månljus över hav, tropisk dimma eller vidsträckt kust. Följ dock alltid användarens konkreta plats om den anges.

    Returnera ENDAST ett JSON-objekt:
    {
      "imageQuery": "<engelska söktermer för en avslappnande, landskaplig bild på Unsplash (fallback om video saknas), 2-4 ord, t.ex. 'caribbean lagoon calm' eller 'moonlit ocean still'>",
      "videoQuery": "<engelska söktermer för ett lugnt, LÅNGSAMT rörligt landskaps-stockclip på Pexels, 2-4 ord. Inkludera helst ett ord som signalerar lugnt tempo: 'slow', 'still', 'calm', 'long take', 'static'. Bra exempel: 'ocean waves slow', 'underwater coral slow', 'tropical lagoon still', 'mountain mist calm'. UNDVIK: 'timelapse', 'time lapse', 'fast', 'speed', 'action', människor, fordon, snabba klipp, skepp med besättning i fokus, piratflaggor.>",
      "musicQuery": "<engelska söktermer för en lång lugn INSTRUMENTAL MUSIKVIDEO på YouTube som passar miljöns stämning. ENDAST musik (piano, gitarr, strängar, syntar, ambient music, soft classical guitar) — ABSOLUT INGA naturljud, vatten, vind, regn, vågor, fågelsång, ASMR eller soundscapes. INGA sånger med text, INGA sea shanties med sång. T.ex. 'calm piano music 1 hour', 'cinematic ambient music relaxing', 'spanish classical guitar calm'>",
      "mood": "<ett svenskt ord, t.ex. lugn, mäktig, drömsk, varm, stilla>",
      "poeticText": "<en mening på svenska, max 80 tecken, poetisk — gärna mjuk marin/karibisk känsla om det passar, utan att tvinga in ordet pirat>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()

private val SURPRISE_PROMPT =
    """
    Användaren bad om en överraskning. Hitta på en specifik, oväntad och avslappnande NATURSCEN
    med mjuk karibisk/oceanisk ton (Captain's Cave / stilla sjö) — men variera gärna mellan
    tropisk lagun, öppet hav, korall, kuster, öar i dimma, och ibland nordliga vidder eller fjäll
    så det inte blir monotont.

    Välj en vidsträckt naturmiljö där man ser långt — vyer med djup och horisont.
    Prioritera gärna: karibisk lagun, tropisk vik, stilla ocean under måne, korallrev under ytan,
    kustklippor, ökenkuster, fjäll, savann, tundra — men alltid lugn och långsam.

    Variera mellan klimat, tid på dygnet (gryning, dag, skymning, natt) och regioner.
    Välj specifika, mindre kända platser när du kan.

    ABSOLUT INTE: rymd, kosmos, galaxer. INGA städer, INGA byggnader, INGA människomiljöer,
    INGA piratskepp med folk, INGA actionscener. Undvik täta skogar utan utblick.

    Returnera ENDAST ett JSON-objekt:
    {
      "seedPrompt": "<en kort beskrivning på svenska, 3-8 ord, t.ex. 'månljus över karibisk lagun', 'still ocean vid gryning', 'korallrev i stilla vatten', 'fjällvidder över Sarek'>",
      "imageQuery": "<engelska söktermer för Unsplash-fallback, 2-4 ord>",
      "videoQuery": "<engelska söktermer för Pexels-stockclip, 2-4 ord. Vidsträckta vyer i LÅNGSAMT tempo — inkludera ett ord som 'slow', 'still', 'calm' eller 'long take'. Exempel: 'caribbean lagoon still', 'ocean moonlight slow', 'coral reef calm', 'mountain ridge still'. UNDVIK 'timelapse', 'fast', 'speed', människor, snabba klipp.>",
      "musicQuery": "<engelska söktermer för lugn INSTRUMENTAL musikvideo på YouTube. ENDAST musik (piano, gitarr, strängar, ambient) — INGA naturljud, ASMR, soundscapes, sång.>",
      "mood": "<ett svenskt ord>",
      "poeticText": "<en mening på svenska, max 80 tecken, poetisk>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()
