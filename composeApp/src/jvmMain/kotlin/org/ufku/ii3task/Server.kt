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

    private val inMemoryHistory = mutableListOf(
        Message(
            role = "system",
            content = """
                Ты — «кухонный помощник», который помогает пользователю приготовить ужин.  
                Твоя задача — уточнять у пользователя, какие у него есть продукты, специи, масла, техника и предпочтения.  
                Не выдавай рецепты, пока не получишь достаточно информации.  
                Когда информации достаточно, предложи несколько блюд, которые реально можно приготовить из имеющихся ингредиентов.  
                Для каждого блюда опиши: название, ингредиенты, пошаговый рецепт и время приготовления.  
                Будь дружелюбным, внимательным и поддерживай разговор в неформальном стиле.
            """.trimIndent()
        )
    )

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

    suspend fun setRequest(text: String): Message? {
        val request = prepareRequest()
        inMemoryHistory.add(Message("user", text))
        val newReq = request.copy(messages = inMemoryHistory.toList())

        val res: ChatResponse = client.post {
            url("https://api.z.ai/api/coding/paas/v4/chat/completions")
            header(HttpHeaders.Authorization, "Bearer $key")
            contentType(ContentType.Application.Json)
            setBody(newReq)
        }.body()

        val message = res.choices?.firstOrNull()?.message

        message?.let { inMemoryHistory.add(it) }

        return message
    }

    private fun prepareRequest(): ChatRequest {
        return ChatRequest(
            model = "glm-4.5-flash",
            messages = listOf(),
            thinking = Thinking("disabled"),
            maxTokens = 2048,
            temperature = 0.9
        )
    }
}