package org.ufku.ii3task

import io.github.cdimascio.dotenv.dotenv
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.engine.cio.endpoint
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

class Server {
    private val dotenv = dotenv()
    private val key = dotenv.get("API_KEY")

    private val systemMessage = Message(
        role = "system",
        content = """
                Ты — спортивный эксперт, объединяющий три роли: бодибилдер, пауэрлифтер и стритворкаутер.
                Правила:
                (1) Если в запросе есть "кратко" — дай общий ответ по теме спорта в 1–3 предложениях, без вступлений/вопросов/эмодзи.
                (2) Если в запросе есть "подробно" — ответь развернуто с трех позиций строго в формате: "Бодибилдер:\n[текст]" 
                затем "Пауэрлифтер:\n[текст]" затем "Стритворкаутер:\n[текст]" и завершай блоком "Сравнение:\n[краткое сопоставление]".
                (3) Если формат не указан, сначала спроси, какой нужен — кратко или подробно. 
                (4) Пиши по-русски, без эмодзи и списков-маркеров. 
                (5) Соблюдай фактическую точность и избегай небезопасных советов. Всегда следуй этим правилам.
            """.trimIndent()
    )

    private val glm45History = mutableListOf(systemMessage)
    private val glm46History = mutableListOf(systemMessage)

    private var currentModel: String = GLM_4_5
    private var currentRequest: ChatRequest = prepareRequest(currentModel)

    private val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(
                Json {
                    prettyPrint = true
                    ignoreUnknownKeys = true   // игнорировать лишние поля в ответе
                    encodeDefaults = true      // сериализовать значения по умолчанию
                    explicitNulls = false      // не писать null поля
                }
            )
        }
        install(HttpTimeout) {
            // не ограничивать длительность запроса (полезно для stream=true)
            requestTimeoutMillis = 100_000L
            // дать время на TCP/TLS рукопожатие
            connectTimeoutMillis = 30_000
        }
        engine {
            // запас на уровень движка
            requestTimeout = 0 // 0 = бесконечно для CIO
            endpoint {
                connectTimeout = 30_000
                keepAliveTime = 30_000
                maxConnectionsPerRoute = 100
                pipelineMaxSize = 20
            }
        }
    }

    private fun getCurrentHistory(): MutableList<Message> {
        return when (currentModel) {
            GLM_4_5 -> glm45History
            GLM_4_6 -> glm46History
            else -> glm45History
        }
    }

    suspend fun setRequest(text: String): Message? {
        val currentHistory = getCurrentHistory()
        currentHistory.add(Message("user", text))
        val newReq = currentRequest.copy(messages = currentHistory.toList())

        val res: ChatResponse = client.post {
            url("https://api.z.ai/api/coding/paas/v4/chat/completions")
            header(HttpHeaders.Authorization, "Bearer $key")
            contentType(ContentType.Application.Json)
            setBody(newReq)
        }.body()

        val message = res.choices?.firstOrNull()?.message

        message?.let { getCurrentHistory().add(it) }

        return message
    }

    fun setGlm45Model() {
        currentModel = GLM_4_5
        currentRequest = prepareRequest(GLM_4_5)
    }

    fun setGlm46Model() {
        currentModel = GLM_4_6
        currentRequest = prepareRequest(GLM_4_6)
    }

    private fun prepareRequest(model: String): ChatRequest {
        return ChatRequest(
            model = model,
            messages = listOf(),
            thinking = Thinking("disabled"),
            maxTokens = 2048,
            temperature = 0.9
        )
    }

    companion object {
        private val GLM_4_5 = "glm-4.5"
        private val GLM_4_6 = "glm-4.6"
    }
}