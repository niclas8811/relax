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
        val musicSeed = MUSICAL_SEEDS.random()
        val sceneSeed = SCENE_SEEDS.random()
        logger.info { "surprise seeds — scene: $sceneSeed, music: $musicSeed" }
        val agent =
            AIAgent(
                promptExecutor = executor,
                llmModel = model,
                systemPrompt = SURPRISE_PROMPT + sceneSeedClause(sceneSeed) + musicSeedClause(musicSeed),
                temperature = 0.9,
            )
        val raw = agent.run("Hitta på en oväntad, avslappnande scen åt mig nu.")
        logger.info { "surprise raw response: ${raw.take(300)}" }
        return Json.decodeFromString(RelaxScene.serializer(), extractJson(raw))
    }

    private fun musicSeedClause(seed: String): String =
        "\n\nVIKTIGT för musicQuery denna gång: använd \"$seed\" som musikalisk stil/instrument. Bygg din musicQuery runt denna stil."

    private fun sceneSeedClause(seed: String): String =
        "\n\nVIKTIGT för denna scen: utgå från biomet/platsen \"$seed\". Bygg seedPrompt, imageQuery och videoQuery runt detta tema (men håll dig till naturkraven ovan)."

    private fun extractJson(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) return trimmed
        val start = trimmed.indexOf("{")
        val end = trimmed.lastIndexOf("}")
        require(start >= 0 && end > start) { "No JSON object found in response: $trimmed" }
        return trimmed.substring(start, end + 1)
    }
}

private val SCENE_SEEDS =
    listOf(
        "alpine meadow at dusk",
        "icelandic black sand coast",
        "tuscan wheat hills in summer",
        "namib desert dunes",
        "patagonian glacier valley",
        "mongolian steppe at sunrise",
        "scottish highlands moor in mist",
        "siberian tundra in autumn",
        "new zealand fjord cliffs",
        "norwegian fjord panorama",
        "atacama salt flats at twilight",
        "moroccan sahara sea of dunes",
        "canadian boreal lakeshore",
        "amazon river bend from above",
        "savanna acacia at sunrise",
        "finnish lake under midnight sun",
        "swiss alps panorama in winter",
        "california redwood ridge",
        "arctic ice floe under low sun",
        "volcanic crater landscape",
        "mediterranean coastline cliffs",
        "lavender fields of provence",
        "japanese rice terrace valley",
        "new mexico mesa at golden hour",
        "scottish loch in still weather",
        "estonian bog at dawn",
        "gobi desert wide horizon",
        "patagonian wind grassland",
        "faroese cliff coast",
        "sahel acacia plain at dusk",
        "icelandic highland plateau",
        "ranthambore dry forest plain",
        "kamchatka volcano slope",
        "norwegian heather plateau",
        "great salt lake shore",
    )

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
      "videoQuery": "<engelska söktermer för ett lugnt, LÅNGSAMT rörligt landskaps-stockclip på Pexels, 2-4 ord. Inkludera helst ett ord som signalerar lugnt tempo: 'slow', 'still', 'calm', 'long take', 'static'. Bra exempel: 'ocean waves slow', 'forest sunlight still', 'mountain mist calm', 'underwater coral slow'. UNDVIK: 'timelapse', 'time lapse', 'fast', 'speed', 'action', människor, fordon, snabba klipp.>",
      "musicQuery": "<engelska söktermer för en lång lugn INSTRUMENTAL MUSIKVIDEO på YouTube som passar miljöns stämning. ENDAST musik (piano, gitarr, strängar, syntar, ambient music) — ABSOLUT INGA naturljud, vatten, vind, regn, vågor, fågelsång, ASMR eller soundscapes. T.ex. 'calm piano music 1 hour', 'cinematic ambient music relaxing', 'deep focus instrumental music'>",
      "mood": "<ett svenskt ord, t.ex. lugn, mäktig, drömsk, varm, kall>",
      "poeticText": "<en mening på svenska, max 80 tecken, som målar bilden poetiskt>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()

private val SURPRISE_PROMPT =
    """
    Användaren bad om en överraskning. Hitta på en specifik, oväntad och avslappnande NATURSCEN.

    Välj en vidsträckt naturmiljö där man ser långt — vyer med djup och horisont.
    Exempel: savann, stäpp, prärie, tundra, fjäll och fjällvidder, ökenlandskap, oceanvy, kustlinje från höjd, glaciär, sjöslätt, lavafält, ljunghed, vetefält och böljande kullar, skogsbryn med utsikt, alpäng.

    Variera mellan klimat (varmt/kallt/tempererat), tid på dygnet (gryning, dag, skymning, natt) och årstid.
    Variera mellan kontinenter och regioner. Välj specifika, mindre kända platser när du kan.

    ABSOLUT INTE: rymd, kosmos, galaxer, stjärnor, planeter. INGA städer, INGA byggnader, INGA människomiljöer.
    Undvik också täta skogar utan utblick och tropiska klyschstränder.

    Returnera ENDAST ett JSON-objekt:
    {
      "seedPrompt": "<en kort beskrivning på svenska, 3-8 ord, t.ex. 'savann vid skymning i Serengeti', 'fjällvidder över Sarek', 'böljande vetefält i Toscana', 'tundra i sensommarljus'>",
      "imageQuery": "<engelska söktermer för Unsplash-fallback, 2-4 ord>",
      "videoQuery": "<engelska söktermer för Pexels-stockclip, 2-4 ord. Vidsträckta vyer i LÅNGSAMT tempo — inkludera ett ord som 'slow', 'still', 'calm' eller 'long take'. Exempel: 'savanna sunset slow', 'mountain ridge still', 'wheat field calm wind', 'tundra wide still', 'coastline cliff slow'. UNDVIK 'timelapse', 'fast', 'speed', människor, snabba klipp.>",
      "musicQuery": "<engelska söktermer för lugn INSTRUMENTAL musikvideo på YouTube. ENDAST musik (piano, gitarr, strängar, ambient) — INGA naturljud, ASMR, soundscapes.>",
      "mood": "<ett svenskt ord>",
      "poeticText": "<en mening på svenska, max 80 tecken, poetisk>"
    }
    Inga kommentarer, ingen markdown, bara JSON.
    """.trimIndent()
