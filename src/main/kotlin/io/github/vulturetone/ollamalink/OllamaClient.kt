package io.github.vulturetone.ollamalink

import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.future.await
import java.io.IOException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

object OllamaClient {
    private val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()
    private val gson = Gson()

    /** The configured stop tokens, plus a newline in single-line mode so Ollama stops generating at the end of the line. */
    fun stopTokens(settings: OllamaLinkSettings.Data): List<String> {
        val stops = settings.stopTokens.lines().map { it.replace("\\n", "\n") }.filter { it.isNotEmpty() }
        return if (settings.singleLine && "\n" !in stops) stops + "\n" else stops
    }

    /** Fill-in-the-middle request. Cancelling the calling coroutine cancels the HTTP request. */
    suspend fun complete(settings: OllamaLinkSettings.Data, prefix: String, suffix: String): String {
        val options = mutableMapOf<String, Any>("num_predict" to settings.maxTokens, "temperature" to 0.2)
        stopTokens(settings).takeIf { it.isNotEmpty() }?.let { options["stop"] = it }
        val body = gson.toJson(
            mapOf(
                "model" to settings.model,
                "prompt" to prefix,
                // With an empty suffix Ollama switches to the chat template and answers in prose and markdown.
                "suffix" to suffix.ifEmpty { "\n" },
                "stream" to false,
                "keep_alive" to "30m",
                "options" to options,
            )
        )
        val request = HttpRequest.newBuilder(URI.create(settings.url.trimEnd('/') + "/api/generate"))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()
        val response = http.sendAsync(request, HttpResponse.BodyHandlers.ofString()).await()
        if (response.statusCode() != 200) throw IOException("Ollama returned HTTP ${response.statusCode()}: ${response.body().take(200)}")
        return JsonParser.parseString(response.body()).asJsonObject["response"]?.asString.orEmpty()
    }

    /** Names of the models pulled on the Ollama instance at [baseUrl]. Blocking: call off the EDT. */
    fun listModels(baseUrl: String): List<String> {
        val request = HttpRequest.newBuilder(URI.create(baseUrl.trim().trimEnd('/') + "/api/tags"))
            .timeout(Duration.ofSeconds(5))
            .GET()
            .build()
        val response = http.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) throw IOException("HTTP ${response.statusCode()}")
        val models = JsonParser.parseString(response.body()).asJsonObject["models"]?.asJsonArray ?: return emptyList()
        return models.map { it.asJsonObject["name"].asString }.sorted()
    }
}
