package nu.relax.infrastructure.cache

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import nu.relax.domain.RelaxScene
import nu.relax.infrastructure.http.PexelsVideo
import nu.relax.infrastructure.http.UnsplashPhoto
import nu.relax.infrastructure.http.YoutubeVideo
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class SceneCacheTest :
    FunSpec({

        fun dummyScene(prompt: String) =
            CachedScene(
                prompt = prompt,
                scene =
                    RelaxScene(
                        imageQuery = "test image",
                        videoQuery = "test video",
                        musicQuery = "test music",
                        mood = "lugn",
                        poeticText = "En stilla plats.",
                    ),
                pexelsVideo =
                    PexelsVideo(
                        url = "https://example.com/video.mp4",
                        width = 1920,
                        height = 1080,
                        durationSeconds = 60,
                        photographerName = "Test",
                        photographerUrl = "https://example.com",
                    ),
                photo = null,
                music = YoutubeVideo("abc123", "Calm Piano 1 Hour"),
            )

        test("put and get returns the same value") {
            val cache = SceneCache(ttl = 5.minutes)
            val scene = dummyScene("sarek vid gryning")

            cache.put("sarek vid gryning", scene)
            val hit = cache.get("sarek vid gryning")

            hit shouldBe scene
        }

        test("get is case-insensitive and trims whitespace") {
            val cache = SceneCache()
            val scene = dummyScene("  Fjällsjö i dimma  ")

            cache.put("  Fjällsjö i dimma  ", scene)

            cache.get("fjällsjö i dimma") shouldBe scene
            cache.get("  FJÄLLSJÖ I DIMMA  ") shouldBe scene
            cache.get("fjallsjo-i-dimm a").shouldBeNull()
        }

        test("miss returns null") {
            val cache = SceneCache()
            cache.get("nonexistent prompt").shouldBeNull()
        }

        test("expired entry is removed and returns null") {
            val cache = SceneCache(ttl = 50.milliseconds)
            val scene = dummyScene("kortlivad")

            cache.put("kortlivad", scene)
            cache.get("kortlivad") shouldBe scene

            Thread.sleep(80)

            cache.get("kortlivad").shouldBeNull()
            // second get after removal should still be null (no resurrection)
            cache.get("kortlivad").shouldBeNull()
        }

        test("evicts oldest entries when maxSize is reached") {
            val cache = SceneCache(ttl = 10.minutes, maxSize = 3)

            val s1 = dummyScene("one")
            val s2 = dummyScene("two")
            val s3 = dummyScene("three")
            val s4 = dummyScene("four")
            val s5 = dummyScene("five")

            cache.put("one", s1)
            cache.put("two", s2)
            cache.put("three", s3)
            cache.put("four", s4) // should evict "one" (oldest expiresAt)
            cache.put("five", s5) // should evict "two"

            cache.get("one").shouldBeNull()
            cache.get("two").shouldBeNull()
            cache.get("three") shouldBe s3
            cache.get("four") shouldBe s4
            cache.get("five") shouldBe s5
        }

        test("put when at capacity evicts the correct number (at least 1)") {
            val cache = SceneCache(ttl = 10.minutes, maxSize = 2)
            cache.put("a", dummyScene("a"))
            cache.put("b", dummyScene("b"))
            cache.put("c", dummyScene("c"))

            // at least one of the first two must be gone
            val remaining = listOf(cache.get("a"), cache.get("b")).count { it != null }
            remaining shouldBe 1
            cache.get("c") shouldNotBe null // last one stays
        }
    })
