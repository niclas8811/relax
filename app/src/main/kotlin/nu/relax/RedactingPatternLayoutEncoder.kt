package nu.relax

import ch.qos.logback.classic.encoder.PatternLayoutEncoder
import ch.qos.logback.classic.spi.ILoggingEvent
import kotlinx.serialization.json.JsonPrimitive
import java.net.URLEncoder
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * Redacts secrets from the complete log output, including library logs and stack traces.
 */
class RedactingPatternLayoutEncoder : PatternLayoutEncoder() {
    override fun encode(event: ILoggingEvent): ByteArray {
        val bytes = super.encode(event)
        val cs = charset ?: Charset.defaultCharset()
        val text = String(bytes, cs)
        val redacted = LogRedactor.redact(text)
        return if (text == redacted) bytes else redacted.toByteArray(cs)
    }
}

internal object LogRedactor {
    @Volatile
    private var configured: List<String> = emptyList()

    private val envNames =
        listOf(
            "XAI_API_KEY",
            "PEXELS_API_KEY",
            "UNSPLASH_ACCESS_KEY",
            "YOUTUBE_API_KEY",
        )

    private val credentialPattern =
        Regex("""(?i)\b(Bearer|Client-ID|Basic)\s+[A-Za-z0-9._\+/=-]+""")

    private val queryPattern =
        Regex("""(?i)([?&](?:key|api_key|apikey|access_token|access_key|token)=)[^&\s"'<>]+""")

    private val jsonPattern =
        Regex("""(?i)(["'](?:api_key|apiKey|apikey|access_key|accessKey|access_token|authorization|secret)["']\s*[:=]\s*["'])([^"']+)""")

    private val xaiPattern = Regex("""\bxai-[A-Za-z0-9_*.-]+""")

    @Synchronized
    fun register(props: RelaxProperties) {
        configured =
            (
                configured +
                    listOf(
                        props.grok.apiKey,
                        props.pexels.apiKey,
                        props.unsplash.accessKey,
                        props.youtube.apiKey,
                    )
            ).filter { it.isNotBlank() }.distinct()
    }

    fun redact(text: String): String {
        val secrets =
            (configured + envNames.mapNotNull { System.getenv(it) })
                .filter { it.isNotBlank() }
                .flatMap {
                    listOf(
                        it,
                        URLEncoder.encode(it, StandardCharsets.UTF_8),
                        JsonPrimitive(it).toString().drop(1).dropLast(1),
                    )
                }.distinct()
                .sortedByDescending { it.length }

        var result = text
        for (secret in secrets) {
            result = result.replace(secret, "[REDACTED]")
        }
        result = credentialPattern.replace(result, "$1 [REDACTED]")
        result = queryPattern.replace(result, "$1[REDACTED]")
        result = jsonPattern.replace(result, "$1[REDACTED]")
        result = xaiPattern.replace(result, "[REDACTED]")
        return result
    }
}
