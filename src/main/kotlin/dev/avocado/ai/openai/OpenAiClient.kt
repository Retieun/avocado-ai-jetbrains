package dev.avocado.ai.openai

import dev.avocado.ai.generation.PromptBuilder
import dev.avocado.ai.generation.PythonFunctionContext
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

class OpenAiClient(
    private val httpClient: HttpClient = HttpClient.newHttpClient(),
    private val promptBuilder: PromptBuilder = PromptBuilder(),
) {
    fun generateTests(
        apiKey: String,
        model: String,
        timeoutSeconds: Int,
        context: PythonFunctionContext,
    ): String {
        val request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.openai.com/v1/chat/completions"))
            .timeout(Duration.ofSeconds(timeoutSeconds.toLong()))
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestJson(model, promptBuilder.build(context))))
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() == 401) {
            throw OpenAiException("OpenAI authentication failed. Check your API key.")
        }
        if (response.statusCode() !in 200..299) {
            throw OpenAiException("OpenAI request failed with HTTP ${response.statusCode()}: ${response.body().take(300)}")
        }
        return extractContent(response.body()).trim().ifBlank {
            throw OpenAiException("OpenAI returned an empty response.")
        }
    }

    private fun requestJson(model: String, prompt: String): String =
        """
        {
          "model": "${jsonEscape(model)}",
          "temperature": 0.2,
          "messages": [
            {"role": "system", "content": "You generate concise pytest tests and return only Python code."},
            {"role": "user", "content": "${jsonEscape(prompt)}"}
          ]
        }
        """.trimIndent()

    private fun extractContent(body: String): String {
        val match = Regex(""""content"\s*:\s*"((?:\\.|[^"\\])*)"""").find(body)
        return match?.groupValues?.get(1)?.jsonUnescape()
            ?: throw OpenAiException("Could not parse OpenAI response.")
    }

    private fun jsonEscape(value: String): String = buildString {
        value.forEach { char ->
            when (char) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(char)
            }
        }
    }

    private fun String.jsonUnescape(): String = buildString {
        var index = 0
        while (index < this@jsonUnescape.length) {
            val char = this@jsonUnescape[index]
            if (char == '\\' && index + 1 < this@jsonUnescape.length) {
                when (val escaped = this@jsonUnescape[index + 1]) {
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    '"', '\\', '/' -> append(escaped)
                    else -> append(escaped)
                }
                index += 2
            } else {
                append(char)
                index++
            }
        }
    }
}

class OpenAiException(message: String) : RuntimeException(message)
