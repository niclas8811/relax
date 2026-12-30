package nu.relax.infrastructure.cache

import io.github.oshai.kotlinlogging.KotlinLogging
import nu.relax.domain.RelaxScene
import nu.relax.infrastructure.http.PexelsVideo
import nu.relax.infrastructure.http.UnsplashPhoto
import nu.relax.infrastructure.http.YoutubeVideo
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

private val logger = KotlinLogging.logger {}

data class CachedScene(
    val prompt: String,
    val scene: RelaxScene,
    val pexelsVideo: PexelsVideo?,
    val photo: UnsplashPhoto?,
    val music: YoutubeVideo?,
    val degraded: Boolean = false,
)

class SceneCache(
    private val ttl: Duration = 7.days,
    private val maxSize: Int = 1000,
) {
    private val store = ConcurrentHashMap<String, Entry>()

    fun get(prompt: String): CachedScene? {
        val key = normalize(prompt)
        val entry = store[key] ?: return null
        if (System.currentTimeMillis() > entry.expiresAt) {
            store.remove(key)
            return null
        }
        logger.debug { "cache hit for '$key'" }
        return entry.value
    }

    fun put(
        prompt: String,
        value: CachedScene,
    ) {
        val key = normalize(prompt)
        if (store.size >= maxSize) {
            val evictCount = (maxSize / 10).coerceAtLeast(1)
            store.entries
                .asSequence()
                .sortedBy { it.value.expiresAt }
                .take(evictCount)
                .map { it.key }
                .forEach { store.remove(it) }
        }
        store[key] = Entry(value, System.currentTimeMillis() + ttl.inWholeMilliseconds)
    }

    private fun normalize(prompt: String): String = prompt.trim().lowercase()

    private data class Entry(
        val value: CachedScene,
        val expiresAt: Long,
    )
}
