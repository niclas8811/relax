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
import nu.relax.UnsplashConfig

private val logger = KotlinLogging.logger {}

data class UnsplashPhoto(
    val url: String,
    val photographerName: String,
    val photographerUrl: String,
)

class UnsplashClient(
    private val config: UnsplashConfig,
) {
    private val http =
        HttpClient(CIO) {
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
        }

    suspend fun searchPhoto(query: String): UnsplashPhoto {
        val response: SearchResponse =
            http
                .get("${config.baseUrl}/search/photos") {
                    parameter("query", query)
                    parameter("orientation", "landscape")
                    parameter("per_page", 1)
                    header("Authorization", "Client-ID ${config.accessKey}")
                    header("Accept-Version", "v1")
                }.body()

        val first = response.results.firstOrNull()
        if (first == null) {
            logger.warn { "Unsplash returned no results for '$query', using fallback" }
            return FALLBACK
        }
        return UnsplashPhoto(
            url = first.urls.full,
            photographerName = first.user.name,
            photographerUrl = first.user.links.html,
        )
    }

    @Serializable
    private data class SearchResponse(
        val results: List<Result>,
    )

    @Serializable
    private data class Result(
        val urls: Urls,
        val user: User,
    )

    @Serializable
    private data class Urls(
        val full: String,
        val regular: String,
    )

    @Serializable
    private data class User(
        val name: String,
        val links: UserLinks,
    )

    @Serializable
    private data class UserLinks(
        @SerialName("html") val html: String,
    )

    companion object {
        private val FALLBACK =
            UnsplashPhoto(
                url = "https://images.unsplash.com/photo-1506905925346-21bda4d32df4?w=2400",
                photographerName = "Eberhard Grossgasteiger",
                photographerUrl = "https://unsplash.com/@eberhardgross",
            )
    }
}
