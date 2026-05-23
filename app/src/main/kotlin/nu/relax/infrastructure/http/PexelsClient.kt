package nu.relax.infrastructure.http

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import nu.relax.PexelsConfig

private val logger = KotlinLogging.logger {}

data class PexelsVideo(
    val url: String,
    val width: Int,
    val height: Int,
    val durationSeconds: Int,
    val photographerName: String,
    val photographerUrl: String,
)

class PexelsClient(
    private val config: PexelsConfig,
) {
    private val http =
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

    suspend fun searchVideo(query: String): PexelsVideo? {
        if (config.apiKey.isBlank()) {
            logger.warn { "Pexels API key not configured, skipping" }
            return null
        }
        val response: SearchResponse =
            try {
                http
                    .get("${config.baseUrl}/search") {
                        parameter("query", query)
                        parameter("orientation", "landscape")
                        parameter("size", "medium")
                        parameter("per_page", 15)
                        header("Authorization", config.apiKey)
                    }.body()
            } catch (e: Exception) {
                logger.warn(e) { "Pexels search failed for '$query'" }
                return null
            }

        if (response.videos.isEmpty()) {
            logger.warn { "Pexels returned no videos for '$query'" }
            return null
        }
        // Longer clips tend to be slower-paced. Pick randomly among the top 3 longest
        // to keep variety without falling back to short, fast-cut material.
        val video =
            response.videos
                .sortedByDescending { it.duration }
                .take(3)
                .random()
        logger.info { "Pexels picked video ${video.id} (${video.duration}s) for '$query'" }
        val file =
            pickBestFile(video.videoFiles) ?: run {
                logger.warn { "Pexels video ${video.id} has no usable mp4 file" }
                return null
            }
        return PexelsVideo(
            url = file.link,
            width = file.width ?: video.width,
            height = file.height ?: video.height,
            durationSeconds = video.duration,
            photographerName = video.user.name,
            photographerUrl = video.user.url,
        )
    }

    private fun pickBestFile(files: List<VideoFile>): VideoFile? {
        val mp4 = files.filter { it.fileType == "video/mp4" && it.link.isNotBlank() }
        if (mp4.isEmpty()) return null
        // Prefer ~720p for fast loading + decent quality. Fall back to whatever's closest.
        return mp4.minByOrNull { kotlin.math.abs((it.height ?: 0) - 720) }
    }

    @Serializable
    private data class SearchResponse(
        val videos: List<Video> = emptyList(),
    )

    @Serializable
    private data class Video(
        val id: Long,
        val width: Int,
        val height: Int,
        val duration: Int,
        val user: User,
        @SerialName("video_files") val videoFiles: List<VideoFile>,
    )

    @Serializable
    private data class User(
        val name: String,
        val url: String,
    )

    @Serializable
    private data class VideoFile(
        val link: String,
        @SerialName("file_type") val fileType: String? = null,
        val width: Int? = null,
        val height: Int? = null,
        val quality: String? = null,
    )
}
