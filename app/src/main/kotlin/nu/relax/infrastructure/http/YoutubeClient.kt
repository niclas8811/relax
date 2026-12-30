package nu.relax.infrastructure.http

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import nu.relax.YoutubeConfig

private val logger = KotlinLogging.logger {}

data class YoutubeVideo(
    val videoId: String,
    val title: String,
)

class YoutubeClient(
    private val config: YoutubeConfig,
    httpClient: HttpClient? = null,
) {
    private val http = httpClient ?: HttpClientFactory.create()

    suspend fun searchVideo(query: String): YoutubeVideo =
        retry {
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
                    }.requireSuccess("YouTube")
                    .body()

            if (response.items.isEmpty()) {
                logger.warn { "YouTube returned no results for '$query', using fallback" }
                return@retry FALLBACK
            }
            val pick = response.items.random()
            YoutubeVideo(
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
