package nu.relax

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.AppenderBase
import ch.qos.logback.core.OutputStreamAppender
import com.sun.net.httpserver.HttpServer
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.testing.testApplication
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.slf4j.LoggerFactory
import java.net.InetSocketAddress
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

class RelaxApplicationTest :
    FunSpec({
        val keys =
            listOf(
                "dummy-xai-secret-value",
                "dummy-pexels-secret-value",
                "dummy-unsplash-secret-value",
                "dummy-youtube-secret-value",
            )
        val poem = "Havet andas stilla under månen"
        val genericError = "Vi kunde tyvärr inte skapa din scen just nu. Försök igen om en stund."

        class ProviderStub {
            @Volatile var llm = "ok"

            @Volatile var pexels = "video"

            @Volatile var unsplash = "ok"

            @Volatile var youtube = "ok"
            val calls = ConcurrentHashMap<String, AtomicInteger>()

            private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
            val url get() = "http://127.0.0.1:" + server.address.port

            fun count(provider: String): Int = calls[provider]?.get() ?: 0

            init {
                server.createContext("/") { exchange ->
                    exchange.requestBody.readAllBytes()
                    val path = exchange.requestURI.path
                    val name = path.removePrefix("/").substringBefore("/")
                    calls.computeIfAbsent(name) { AtomicInteger() }.incrementAndGet()
                    val failure = "internal-provider-detail " + keys.joinToString(" ")
                    var status = 200
                    val body =
                        when (name) {
                            "llm" -> {
                                when (llm) {
                                    "401", "500" -> {
                                        status = llm.toInt()
                                        buildJsonObject {
                                            put("error", buildJsonObject { put("message", failure) })
                                        }.toString()
                                    }

                                    else -> {
                                        val content =
                                            when (llm) {
                                                "nojson" -> {
                                                    failure
                                                }

                                                "badjson" -> {
                                                    """{"imageQuery": "internal-provider-detail", "mood": }"""
                                                }

                                                else -> {
                                                    """{"imageQuery":"moonlit lagoon","videoQuery":"ocean waves",""" +
                                                        """"musicQuery":"calm piano","mood":"lugn",""" +
                                                        """"poeticText":"Havet andas stilla under månen",""" +
                                                        """"seedPrompt":"månljus över lagun"}"""
                                                }
                                            }
                                        buildJsonObject {
                                            put("id", "chatcmpl-test")
                                            put("object", "chat.completion")
                                            put("created", 1_700_000_000)
                                            put("model", "grok-test")
                                            put(
                                                "choices",
                                                buildJsonArray {
                                                    add(
                                                        buildJsonObject {
                                                            put("index", 0)
                                                            put(
                                                                "message",
                                                                buildJsonObject {
                                                                    put("role", "assistant")
                                                                    put("content", content)
                                                                },
                                                            )
                                                            put("finish_reason", "stop")
                                                        },
                                                    )
                                                },
                                            )
                                        }.toString()
                                    }
                                }
                            }

                            else -> {
                                val mode =
                                    when (name) {
                                        "pexels" -> pexels
                                        "unsplash" -> unsplash
                                        "youtube" -> youtube
                                        else -> "404"
                                    }
                                when {
                                    mode.toIntOrNull() != null -> {
                                        status = mode.toInt()
                                        buildJsonObject { put("error", failure) }.toString()
                                    }

                                    mode == "badjson" -> {
                                        "not json"
                                    }

                                    name == "pexels" && mode == "video" -> {
                                        """{"videos":[{"id":1,"width":1280,"height":720,"duration":30,""" +
                                            """"user":{"name":"Filmare","url":"https://example.org/filmare"},""" +
                                            """"video_files":[{"link":"https://example.org/clip.mp4","file_type":"video/mp4"}]}]}"""
                                    }

                                    name == "pexels" -> {
                                        """{"videos":[]}"""
                                    }

                                    name == "unsplash" && mode == "none" -> {
                                        """{"results":[]}"""
                                    }

                                    name == "unsplash" -> {
                                        """{"results":[{"urls":{"full":"https://example.org/photo.jpg",""" +
                                            """"regular":"https://example.org/photo.jpg"},""" +
                                            """"user":{"name":"Fotograf","links":{"html":"https://example.org/fotograf"}}}]}"""
                                    }

                                    name == "youtube" && mode == "none" -> {
                                        """{"items":[]}"""
                                    }

                                    name == "youtube" -> {
                                        """{"items":[{"id":{"videoId":"testMusic01"},"snippet":{"title":"Lugn musik"}}]}"""
                                    }

                                    else -> {
                                        status = 404
                                        "{}"
                                    }
                                }
                            }
                        }
                    val bytes = body.toByteArray(StandardCharsets.UTF_8)
                    exchange.responseHeaders.add("Content-Type", "application/json")
                    exchange.sendResponseHeaders(status, bytes.size.toLong())
                    exchange.responseBody.use { it.write(bytes) }
                }
                server.start()
            }

            fun close() = server.stop(0)
        }

        class Capture : AppenderBase<ILoggingEvent>() {
            val events = CopyOnWriteArrayList<ILoggingEvent>()

            override fun append(eventObject: ILoggingEvent) {
                events.add(eventObject)
            }
        }

        data class Result(
            val status: HttpStatusCode,
            val body: String,
        )

        class Harness(
            val stub: ProviderStub,
            val capture: Capture,
            val send: suspend (Boolean) -> Result,
            val landing: suspend () -> String,
        )

        suspend fun withApp(block: suspend Harness.() -> Unit) {
            val stub = ProviderStub()
            val rootLogger = LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME) as Logger
            val capture = Capture()
            capture.context = rootLogger.loggerContext
            capture.start()
            rootLogger.addAppender(capture)
            var ip = 0
            try {
                testApplication {
                    environment {
                        config =
                            MapApplicationConfig(
                                "relax.grok.apiKey" to keys[0],
                                "relax.grok.baseUrl" to stub.url + "/llm/v1",
                                "relax.grok.model" to "grok-test",
                                "relax.pexels.apiKey" to keys[1],
                                "relax.pexels.baseUrl" to stub.url + "/pexels",
                                "relax.unsplash.accessKey" to keys[2],
                                "relax.unsplash.baseUrl" to stub.url + "/unsplash",
                                "relax.youtube.apiKey" to keys[3],
                                "relax.youtube.baseUrl" to stub.url + "/youtube",
                            )
                    }
                    application { main() }
                    Harness(
                        stub = stub,
                        capture = capture,
                        send = { surprise ->
                            val response =
                                client.post("/relax") {
                                    headers.append("X-Forwarded-For", "192.0.2." + (++ip))
                                    contentType(ContentType.Application.FormUrlEncoded)
                                    setBody(
                                        if (surprise) {
                                            "surprise=1"
                                        } else {
                                            "prompt=" + URLEncoder.encode("en lugn lagun", StandardCharsets.UTF_8)
                                        },
                                    )
                                }
                            Result(response.status, response.bodyAsText())
                        },
                        landing = { client.get("/").bodyAsText() },
                    ).block()
                }
            } finally {
                rootLogger.detachAppender(capture)
                capture.stop()
                stub.close()
            }
        }

        fun encodedLogs(h: Harness): String {
            val rootLogger = LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME) as Logger
            val appender = rootLogger.getAppender("STDOUT") as OutputStreamAppender<*>
            val encoder = appender.encoder
            check(encoder is RedactingPatternLayoutEncoder)
            return h.capture.events.joinToString("") { String(encoder.encode(it), encoder.charset ?: Charsets.UTF_8) }
        }

        fun assertNoSecrets(
            h: Harness,
            result: Result,
        ) {
            val logs = encodedLogs(h)
            for (key in keys) {
                logs shouldNotContain key
                result.body shouldNotContain key
            }
        }

        for (mode in listOf("401", "500", "nojson", "badjson")) {
            for (surprise in listOf(false, true)) {
                test("LLM error $mode returns a generic error page (surprise=$surprise)") {
                    withApp {
                        stub.llm = mode
                        val result = send(surprise)
                        result.status shouldBe HttpStatusCode.InternalServerError
                        result.body shouldContain genericError
                        result.body shouldNotContain "internal-provider-detail"
                        result.body shouldNotContain "OpenAILLMClient"
                        result.body shouldNotContain "Field '"
                        val errors = capture.events.filter { it.loggerName == "nu.relax.Application" }
                        errors.isNotEmpty() shouldBe true
                        errors.first().formattedMessage shouldContain "unhandled:"
                        val logged = encodedLogs(this)
                        if (mode != "badjson") {
                            logged shouldContain "[REDACTED]"
                            logged shouldContain "internal-provider-detail"
                        } else {
                            logged shouldContain "Unexpected JSON token"
                        }
                        assertNoSecrets(this, result)

                        // A failed LLM request must not leave a cached scene.
                        stub.llm = "ok"
                        val recovered = send(surprise)
                        recovered.status shouldBe HttpStatusCode.OK
                        recovered.body shouldContain poem
                        stub.count("llm") shouldBe 2
                    }
                }
            }
        }

        for (mode in listOf("401", "500", "badjson")) {
            for (surprise in listOf(false, true)) {
                test("visual media error $mode degrades to poem and is not cached (surprise=$surprise)") {
                    withApp {
                        stub.pexels = mode
                        stub.unsplash = mode
                        val result = send(surprise)
                        result.status shouldBe HttpStatusCode.OK
                        result.body shouldContain poem
                        result.body shouldContain """<div class="bg-neutral""""
                        result.body shouldNotContain "<video"
                        result.body shouldNotContain "internal-provider-detail"
                        result.body shouldContain "testMusic01"
                        stub.count("unsplash") shouldBe 3
                        encodedLogs(this) shouldContain "Unsplash unavailable"
                        assertNoSecrets(this, result)

                        stub.pexels = "video"
                        stub.unsplash = "ok"
                        val recovered = send(surprise)
                        recovered.status shouldBe HttpStatusCode.OK
                        recovered.body shouldContain "https://example.org/clip.mp4"
                        recovered.body shouldNotContain """<div class="bg-neutral""""
                        stub.count("llm") shouldBe 2
                    }
                }
            }
        }

        test("YouTube failure also degrades and the described scene is not cached") {
            withApp {
                stub.youtube = "401"
                val result = send(false)
                result.status shouldBe HttpStatusCode.OK
                result.body shouldContain poem
                result.body shouldContain "https://example.org/clip.mp4"
                result.body shouldNotContain """<div class="music-wrap"""
                encodedLogs(this) shouldContain "YouTube unavailable"
                assertNoSecrets(this, result)

                stub.youtube = "ok"
                send(false).body shouldContain "testMusic01"
                stub.count("llm") shouldBe 2
            }
        }

        test("Pexels failure falls back to Unsplash without caching the partial result") {
            withApp {
                stub.pexels = "401"
                val result = send(false)
                result.status shouldBe HttpStatusCode.OK
                result.body shouldContain "https://example.org/photo.jpg"

                stub.pexels = "video"
                send(false).body shouldContain "https://example.org/clip.mp4"
                stub.count("llm") shouldBe 2
            }
        }

        test("successful video, photo and empty-result fallbacks remain cached") {
            for (kind in listOf("video", "photo", "none")) {
                withApp {
                    when (kind) {
                        "photo" -> {
                            stub.pexels = "none"
                        }

                        "none" -> {
                            stub.pexels = "none"
                            stub.unsplash = "none"
                            stub.youtube = "none"
                        }
                    }
                    val first = send(false)
                    first.status shouldBe HttpStatusCode.OK
                    first.body shouldNotContain """<div class="bg-neutral""""
                    first.body shouldContain
                        when (kind) {
                            "video" -> "https://example.org/clip.mp4"
                            "photo" -> "https://example.org/photo.jpg"
                            else -> "photo-1506905925346-21bda4d32df4"
                        }
                    if (kind == "none") first.body shouldContain "DWcJFNfaw9c"

                    stub.llm = "401"
                    stub.pexels = "401"
                    stub.unsplash = "401"
                    stub.youtube = "401"
                    val cached = send(false)
                    cached.status shouldBe HttpStatusCode.OK
                    cached.body shouldBe first.body
                    stub.count("llm") shouldBe 1
                }
            }
        }

        test("scene description has an accessible label") {
            withApp {
                val html = landing()
                html shouldContain """for="relax-prompt""""
                html shouldContain """id="relax-prompt""""
                html shouldContain "Beskriv en miljö du vill befinna dig i</label>"
            }
        }
    })
