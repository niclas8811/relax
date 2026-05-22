package nu.relax.infrastructure.http

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nu.relax.YoutubeConfig

private val logger = KotlinLogging.logger {}

data class YoutubeVideo(
    val videoId: String,
    val title: String,
)

class YoutubeClient(
    private val config: YoutubeConfig,
) {
    private val http =
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

    suspend fun searchVideo(query: String): YoutubeVideo {
        val response: SearchResponse =
            http
                .get("${config.baseUrl}/search") {
                    parameter("part", "snippet")
                    parameter("q", query)
                    parameter("type", "video")
                    parameter("videoEmbeddable", "true")
                    parameter("videoDuration", "long")
                    parameter("videoCategoryId", "10")
                    parameter("maxResults", 15)
                    parameter("key", config.apiKey)
                }.body()

        if (response.items.isEmpty()) {
            logger.warn { "YouTube returned no results for '$query', using fallback" }
            return FALLBACK
        }
        val pick = response.items.random()
        return YoutubeVideo(
            videoId = pick.id.videoId,
            title = pick.snippet.title,
        )
    }

    @Serializable
    private data class SearchResponse(
        val items: List<Item>,
    )

    @Serializable
    private data class Item(
        val id: Id,
        val snippet: Snippet,
    )

    @Serializable
    private data class Id(
        @SerialName("videoId") val videoId: String,
    )

    @Serializable
    private data class Snippet(
        val title: String,
    )

    companion object {
        // Long ambient nature video — used when search returns nothing.
        private val FALLBACK = YoutubeVideo(videoId = "DWcJFNfaw9c", title = "Ambient nature")
    }
}
