package nu.relax.agent

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.throwables.shouldThrowAny
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.kotest.matchers.string.shouldStartWith
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import nu.relax.GrokConfig
import nu.relax.infrastructure.http.buildGrokExecutor

/**
 * Exercises the full Koog path (AIAgent -> MultiLLMPromptExecutor -> OpenAILLMClient ->
 * KoogHttpClient over Ktor) against a mocked OpenAI-compatible Chat Completions endpoint.
 * No real LLM or API key is used.
 */
class SceneAgentTest :
    FunSpec({

        val grokConfig =
            GrokConfig(
                apiKey = "test-key",
                baseUrl = "https://llm.test/v1",
                model = "grok-test-model",
            )

        data class Captured(
            val method: HttpMethod,
            val url: String,
            val authorization: String?,
            val body: JsonObject,
        )

        fun completion(content: String): String =
            buildJsonObject {
                put("id", "chatcmpl-test")
                put("object", "chat.completion")
                put("created", 1_700_000_000)
                put("model", grokConfig.model)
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
                put(
                    "usage",
                    buildJsonObject {
                        put("prompt_tokens", 10)
                        put("completion_tokens", 20)
                        put("total_tokens", 30)
                    },
                )
            }.toString()

        fun agentReturning(
            captured: MutableList<Captured>,
            status: HttpStatusCode = HttpStatusCode.OK,
            content: String,
        ): SceneAgent {
            val engine =
                MockEngine { request ->
                    captured +=
                        Captured(
                            method = request.method,
                            url = request.url.toString(),
                            authorization = request.headers[HttpHeaders.Authorization],
                            body = Json.parseToJsonElement(request.body.toByteArray().decodeToString()).jsonObject,
                        )
                    val body = if (status == HttpStatusCode.OK) completion(content) else content
                    respond(
                        content = body,
                        status = status,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            return SceneAgent(buildGrokExecutor(grokConfig, engine), grokConfig)
        }

        val sceneJson =
            """
            {"imageQuery":"moonlit lagoon calm","videoQuery":"ocean waves slow",
             "musicQuery":"calm piano music 1 hour","mood":"lugn",
             "poeticText":"Havet andas stilla under månen","seedPrompt":"månljus över lagun"}
            """.trimIndent()

        fun JsonObject.messages() = getValue("messages").jsonArray.map { it.jsonObject }

        fun JsonObject.str(key: String) = getValue(key).jsonPrimitive.content

        test("describe() sends one Chat Completions request with model, temperature, system and user prompt") {
            val captured = mutableListOf<Captured>()
            val agent = agentReturning(captured, content = sceneJson)

            val scene = agent.describe("en lugn strand i skymning")

            scene.imageQuery shouldBe "moonlit lagoon calm"
            scene.videoQuery shouldBe "ocean waves slow"
            scene.musicQuery shouldBe "calm piano music 1 hour"
            scene.mood shouldBe "lugn"
            scene.poeticText shouldBe "Havet andas stilla under månen"

            captured shouldHaveSize 1
            val req = captured.single()
            req.method shouldBe HttpMethod.Post
            req.url shouldStartWith "https://llm.test/v1/"
            req.url shouldEndWith "chat/completions"
            req.authorization shouldBe "Bearer test-key"
            req.body.str("model") shouldBe "grok-test-model"
            req.body
                .getValue("temperature")
                .jsonPrimitive.double shouldBe 0.4

            val messages = req.body.messages()
            messages.map { it.str("role") } shouldBe listOf("system", "user")
            messages[0].toString() shouldContain "Du tolkar en användares fritext"
            messages[0].toString() shouldContain "Låt dig inspireras av"
            messages[1].toString() shouldContain "en lugn strand i skymning"
            // The scene agent is tool-less: no tool definitions may be sent to the LLM.
            (req.body["tools"]?.jsonArray?.size ?: 0) shouldBe 0
        }

        test("surprise() uses the surprise prompt with scene + music seeds and temperature 0.9") {
            val captured = mutableListOf<Captured>()
            val agent = agentReturning(captured, content = sceneJson)

            val scene = agent.surprise()

            scene.seedPrompt shouldBe "månljus över lagun"
            captured shouldHaveSize 1
            val body = captured.single().body
            body.getValue("temperature").jsonPrimitive.double shouldBe 0.9
            val messages = body.messages()
            messages.map { it.str("role") } shouldBe listOf("system", "user")
            messages[0].toString() shouldContain "Användaren bad om en överraskning"
            messages[0].toString() shouldContain "VIKTIGT för denna scen"
            messages[0].toString() shouldContain "VIKTIGT för musicQuery"
            messages[1].toString() shouldContain "oväntad, lugn karibisk"
        }

        test("JSON wrapped in prose or markdown fences is extracted") {
            val agent = agentReturning(mutableListOf(), content = "Här är din scen:\n```json\n$sceneJson\n```\nNjut!")
            agent.describe("fjäll").mood shouldBe "lugn"
        }

        test("response without any JSON object fails with a clear error") {
            val agent = agentReturning(mutableListOf(), content = "Tyvärr, jag kan inte hjälpa till med det.")
            val e = shouldThrowAny { agent.describe("hav") }
            e.message shouldBe "No JSON object found in agent response"
        }

        test("malformed JSON fails with a serialization error") {
            val agent = agentReturning(mutableListOf(), content = """{"imageQuery": "x", "mood": }""")
            shouldThrow<SerializationException> { agent.describe("hav") }
        }

        test("scene with a blank required field is rejected") {
            val blankMood = sceneJson.replace("\"mood\":\"lugn\"", "\"mood\":\" \"")
            val agent = agentReturning(mutableListOf(), content = blankMood)
            val e = shouldThrow<IllegalArgumentException> { agent.describe("hav") }
            e.message shouldBe "mood must not be blank"
        }

        test("LLM HTTP errors propagate instead of producing a scene") {
            val captured = mutableListOf<Captured>()
            val agent =
                agentReturning(
                    captured,
                    status = HttpStatusCode.InternalServerError,
                    content = """{"error":{"message":"boom","type":"server_error"}}""",
                )
            shouldThrowAny { agent.describe("hav") }
            (captured.size >= 1) shouldBe true
        }

        test("LLM auth errors (401) propagate") {
            val agent =
                agentReturning(
                    mutableListOf(),
                    status = HttpStatusCode.Unauthorized,
                    content = """{"error":{"message":"invalid api key","type":"invalid_request_error"}}""",
                )
            shouldThrowAny { agent.surprise() }
        }
    })
