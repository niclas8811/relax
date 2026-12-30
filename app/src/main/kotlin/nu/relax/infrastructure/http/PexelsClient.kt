package nu.relax.infrastructure.http

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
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
    httpClient: HttpClient? = null,
) {
    private val http = httpClient ?: HttpClientFactory.create()

    private val recentIds = ArrayDeque<Long>(RECENT_CAPACITY)
    private val recentLock = Any()

    suspend fun searchVideo(
        query: String,
        onFailure: (() -> Unit)? = null,
    ): PexelsVideo? {
        var failed = false
        val video = searchVideoInternal(query) { failed = true }
        if (video == null && failed) {
            onFailure?.invoke()
        }
        return video
    }

    private suspend fun searchVideoInternal(
        query: String,
        onFailure: () -> Unit,
    ): PexelsVideo? =
        retry {
            if (config.apiKey.isBlank()) {
                logger.warn { "Pexels API key not configured, skipping" }
                return@retry null
            }
            val page = (1..3).random()
            var response = fetch(query, page, onFailure)
            if (response == null || response.videos.isEmpty()) {
                if (page != 1) {
                    logger.info { "Pexels page $page empty for '$query', retrying page 1" }
                    response = fetch(query, 1, onFailure)
                }
                if (response == null || response.videos.isEmpty()) {
                    logger.warn { "Pexels returned no videos for '$query'" }
                    return@retry null
                }
            }
            // Longer clips tend to be slower-paced. Rank by duration desc, then prefer
            // candidates we haven't shown recently. Falls back to top-3 if everything was recent.
            val ranked = response.videos.sortedByDescending { it.duration }
            val pool =
                synchronized(recentLock) {
                    val fresh = ranked.filter { it.id !in recentIds }.take(5)
                    fresh.ifEmpty { ranked.take(3) }
                }
            val video = pool.random()
            synchronized(recentLock) {
                recentIds.remove(video.id)
                recentIds.addLast(video.id)
                while (recentIds.size > RECENT_CAPACITY) recentIds.removeFirst()
            }
            logger.info { "Pexels picked video ${video.id} (${video.duration}s, page $page) for '$query'" }
            val file =
                pickBestFile(video.videoFiles) ?: run {
                    logger.warn { "Pexels video ${video.id} has no usable mp4 file" }
                    return@retry null
                }
            PexelsVideo(
                url = file.link,
                width = file.width ?: video.width,
                height = file.height ?: video.height,
                durationSeconds = video.duration,
                photographerName = video.user.name,
                photographerUrl = video.user.url,
            )
        }

    private suspend fun fetch(
        query: String,
        page: Int,
        onFailure: () -> Unit,
    ): SearchResponse? =
        try {
            http
                .get("${config.baseUrl}/search") {
                    parameter("query", query)
                    parameter("orientation", "landscape")
                    parameter("size", "medium")
                    parameter("per_page", 15)
                    parameter("page", page)
                    header("Authorization", config.apiKey)
                }.requireSuccess("Pexels")
                .body<SearchResponse>()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            onFailure()
            logger.warn(e) { "Pexels search failed for '$query' (page $page)" }
            null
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

    companion object {
        private const val RECENT_CAPACITY = 40
    }
}
