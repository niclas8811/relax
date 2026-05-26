package nu.relax.infrastructure.http

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import nu.relax.PexelsConfig
import nu.relax.UnsplashConfig
import nu.relax.YoutubeConfig

/**
 * Client resilience tests.
 *
 * Full MockEngine tests exercising happy paths, fallbacks, recent-history avoidance,
 * and error scenarios will be added right after the shared HttpClientFactory
 * extraction (the immediate next step). That refactor will allow us to inject
 * a test HttpClient into all three media clients.
 */
class MediaClientsTest :
    FunSpec({

        test("PexelsClient returns null immediately and gracefully when API key is blank") {
            val client =
                PexelsClient(
                    PexelsConfig(apiKey = "", baseUrl = "https://example.com"),
                )
            val video = client.searchVideo("quiet forest at dusk slow")
            video.shouldBeNull()
        }
    })
