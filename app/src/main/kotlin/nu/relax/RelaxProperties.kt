package nu.relax

import io.ktor.server.application.Application

data class GrokConfig(
    val apiKey: String,
    val baseUrl: String,
    val model: String,
)

data class UnsplashConfig(
    val accessKey: String,
    val baseUrl: String,
)

data class YoutubeConfig(
    val apiKey: String,
    val baseUrl: String,
)

data class PexelsConfig(
    val apiKey: String,
    val baseUrl: String,
)

data class RelaxProperties(
    val grok: GrokConfig,
    val unsplash: UnsplashConfig,
    val youtube: YoutubeConfig,
    val pexels: PexelsConfig,
)

fun Application.loadProperties(): RelaxProperties {
    val config = environment.config

    fun str(key: String) = config.property(key).getString()
    return RelaxProperties(
        grok =
            GrokConfig(
                apiKey = str("relax.grok.apiKey"),
                baseUrl = str("relax.grok.baseUrl"),
                model = str("relax.grok.model"),
            ),
        unsplash =
            UnsplashConfig(
                accessKey = str("relax.unsplash.accessKey"),
                baseUrl = str("relax.unsplash.baseUrl"),
            ),
        youtube =
            YoutubeConfig(
                apiKey = str("relax.youtube.apiKey"),
                baseUrl = str("relax.youtube.baseUrl"),
            ),
        pexels =
            PexelsConfig(
                apiKey = str("relax.pexels.apiKey"),
                baseUrl = str("relax.pexels.baseUrl"),
            ),
    )
}
