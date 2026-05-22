package nu.relax

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.html.respondHtml
import io.ktor.server.netty.EngineMain
import io.ktor.server.plugins.calllogging.CallLogging
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import nu.relax.agent.SceneAgent
import nu.relax.infrastructure.http.PexelsClient
import nu.relax.infrastructure.http.UnsplashClient
import nu.relax.infrastructure.http.YoutubeClient
import nu.relax.infrastructure.http.buildGrokExecutor
import nu.relax.web.errorPage
import nu.relax.web.landingPage
import nu.relax.web.relaxPage

private val logger = KotlinLogging.logger {}

fun main(args: Array<String>) = EngineMain.main(args)

@Suppress("unused")
fun Application.main() {
    val props = loadProperties()

    val grokExecutor = buildGrokExecutor(props.grok)
    val sceneAgent = SceneAgent(grokExecutor, props.grok)
    val unsplash = UnsplashClient(props.unsplash)
    val youtube = YoutubeClient(props.youtube)
    val pexels = PexelsClient(props.pexels)

    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
    install(CallLogging)
    install(StatusPages) {
        exception<Throwable> { call, cause ->
            logger.error(cause) { "unhandled: ${cause.message}" }
            call.respondHtml(HttpStatusCode.InternalServerError) { errorPage(cause.message) }
        }
    }

    routing {
        get("/health") {
            call.respondText("OK")
        }

        get("/") {
            call.respondHtml { landingPage() }
        }

        post("/relax") {
            val prompt = call.receiveParameters()["prompt"]?.trim().orEmpty()
            if (prompt.isBlank()) {
                call.respondHtml { landingPage() }
                return@post
            }
            val scene = sceneAgent.describe(prompt)
            logger.info { "scene: $scene" }
            val pexelsVideo = pexels.searchVideo(scene.videoQuery)
            val photo = if (pexelsVideo == null) unsplash.searchPhoto(scene.imageQuery) else null
            val music = youtube.searchVideo(scene.musicQuery)
            call.respondHtml { relaxPage(scene, pexelsVideo, photo, music) }
        }
    }
}
