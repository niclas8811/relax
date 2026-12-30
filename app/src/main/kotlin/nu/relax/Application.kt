package nu.relax

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.html.respondHtml
import io.ktor.server.netty.EngineMain
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.ratelimit.RateLimit
import io.ktor.server.plugins.ratelimit.RateLimitName
import io.ktor.server.plugins.ratelimit.rateLimit
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import nu.relax.agent.SceneAgent
import nu.relax.domain.RelaxScene
import nu.relax.infrastructure.cache.CachedScene
import nu.relax.infrastructure.cache.SceneCache
import nu.relax.infrastructure.http.PexelsClient
import nu.relax.infrastructure.http.UnsplashClient
import nu.relax.infrastructure.http.YoutubeClient
import nu.relax.infrastructure.http.buildGrokExecutor
import nu.relax.web.errorPage
import nu.relax.web.landingPage
import nu.relax.web.relaxPage
import kotlin.time.Duration.Companion.minutes

private const val PUBLIC_ORIGIN = "https://relax.captainscave.com"

private val ROBOTS_TXT =
    """
    |User-agent: *
    |Allow: /
    |Disallow: /health
    |Disallow: /ready
    |Disallow: /relax
    |
    |Sitemap: $PUBLIC_ORIGIN/sitemap.xml
    """.trimMargin()

private val SITEMAP_XML =
    """
    |<?xml version="1.0" encoding="UTF-8"?>
    |<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
    |  <url>
    |    <loc>$PUBLIC_ORIGIN/</loc>
    |    <changefreq>weekly</changefreq>
    |    <priority>1.0</priority>
    |  </url>
    |</urlset>
    """.trimMargin()

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>) = EngineMain.main(args)

@Suppress("unused")
fun Application.main() {
    val props = loadProperties()
    LogRedactor.register(props)

    val grokExecutor = buildGrokExecutor(props.grok)
    val sceneAgent = SceneAgent(grokExecutor, props.grok)
    val unsplash = UnsplashClient(props.unsplash)
    val youtube = YoutubeClient(props.youtube)
    val pexels = PexelsClient(props.pexels)
    val sceneCache = SceneCache()

    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(CallLogging)
    install(RateLimit) {
        register(RateLimitName("relax")) {
            rateLimiter(limit = 10, refillPeriod = 1.minutes)
            requestKey { call ->
                call.request.headers["X-Forwarded-For"]
                    ?.substringBefore(',')
                    ?.trim()
                    ?: call.request.local.remoteHost
            }
        }
    }
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            logger.error(cause) { "unhandled: ${cause.message}" }
            call.respondHtml(HttpStatusCode.InternalServerError) {
                errorPage("Vi kunde tyvärr inte skapa din scen just nu. Försök igen om en stund.")
            }
        }
        status(HttpStatusCode.TooManyRequests) { call, status ->
            call.respondHtml(status) {
                errorPage("Lugna farvatten — vänta en stund, för många försök på kort tid.")
            }
        }
    }

    routing {
        // Liveness — process is up. Always 200 if we can answer.
        get("/health") {
            call.respondText("OK")
        }

        // Readiness — required config keys are present (no secrets leaked).
        get("/ready") {
            val ready =
                listOf(
                    "grok" to props.grok.apiKey.isNotBlank(),
                    "youtube" to props.youtube.apiKey.isNotBlank(),
                    "pexels" to props.pexels.apiKey.isNotBlank(),
                    "unsplash" to props.unsplash.accessKey.isNotBlank(),
                )
            val allReady = ready.all { it.second }
            if (allReady) {
                call.respondText("ready")
            } else {
                val missing = ready.filter { !it.second }.joinToString { it.first }
                call.respondText("not ready: missing $missing", status = HttpStatusCode.ServiceUnavailable)
            }
        }

        get("/robots.txt") {
            call.respondText(ROBOTS_TXT, ContentType.Text.Plain)
        }

        get("/sitemap.xml") {
            call.respondText(SITEMAP_XML, ContentType.Application.Xml)
        }

        get("/") {
            call.respondHtml { landingPage() }
        }

        rateLimit(RateLimitName("relax")) {
            post("/relax") {
                val params = call.receiveParameters()
                val isSurprise = params["surprise"] == "1"
                val userPrompt = params["prompt"]?.trim().orEmpty()
                if (!isSurprise && userPrompt.isBlank()) {
                    call.respondHtml { landingPage() }
                    return@post
                }
                val result =
                    if (isSurprise) {
                        val scene = sceneAgent.surprise()
                        logger.info { "surprise scene: $scene" }
                        val displayPrompt = scene.seedPrompt?.takeIf { it.isNotBlank() } ?: "en slumpartad idé"
                        buildScene(displayPrompt, scene, pexels, unsplash, youtube)
                    } else {
                        val cached = sceneCache.get(userPrompt)
                        if (cached != null) {
                            logger.info { "cache hit: '$userPrompt'" }
                            cached
                        } else {
                            val scene = sceneAgent.describe(userPrompt)
                            logger.info { "scene: $scene" }
                            buildScene(userPrompt, scene, pexels, unsplash, youtube).also {
                                if (!it.degraded) {
                                    sceneCache.put(userPrompt, it)
                                }
                            }
                        }
                    }
                call.respondHtml {
                    relaxPage(
                        result.prompt,
                        result.scene,
                        result.pexelsVideo,
                        result.photo,
                        result.music,
                    )
                }
            }
        }
    }
}

private suspend fun buildScene(
    prompt: String,
    scene: RelaxScene,
    pexels: PexelsClient,
    unsplash: UnsplashClient,
    youtube: YoutubeClient,
): CachedScene {
    var degraded = false
    val video =
        try {
            pexels.searchVideo(scene.videoQuery, onFailure = { degraded = true })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(e) { "Pexels unavailable, falling back to Unsplash" }
            degraded = true
            null
        }
    val photo =
        if (video == null) {
            try {
                unsplash.searchPhoto(scene.imageQuery)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.warn(e) { "Unsplash unavailable, showing scene without background media" }
                degraded = true
                null
            }
        } else {
            null
        }
    val music =
        try {
            youtube.searchVideo(scene.musicQuery)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.warn(e) { "YouTube unavailable, showing scene without music" }
            degraded = true
            null
        }
    return CachedScene(prompt, scene, video, photo, music, degraded)
}
