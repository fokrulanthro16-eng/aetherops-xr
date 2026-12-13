package com.aetherops.xr.engine

import com.aetherops.xr.domain.AgentRole
import com.aetherops.xr.domain.LlmSettings
import com.aetherops.xr.domain.ScenarioDefinition
import com.aetherops.xr.domain.ScenarioStepTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight OpenAI/Gemini-compatible REST client using JDK HttpURLConnection and org.json.
 * Enriches deterministic scenario steps with live LLM reasoning when an API key is configured.
 */
class OpenAiCompatibleClient {

    suspend fun enrichStep(
        settings: LlmSettings,
        scenario: ScenarioDefinition,
        template: ScenarioStepTemplate,
    ): ScenarioStepTemplate? {
        if (!settings.useLiveLlm || settings.apiKey.isBlank() || settings.endpointUrl.isBlank()) {
            return null
        }
        return withContext(Dispatchers.IO) {
            runCatching {
            val url = URL(settings.endpointUrl.trim())
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer ${settings.apiKey.trim()}")
            }

            val systemPrompt =
                "You are ${template.agentRole.displayName} in AetherOps XR, a spatial AI governance war room. " +
                    "Respond ONLY with compact JSON: {\"reasoning\":\"<1 concise technical sentence under 160 chars>\",\"confidence\":0.92,\"risk\":0.41}."
            val userPrompt =
                "Scenario: ${scenario.title} (${scenario.domainTag}). Phase: ${template.phase}. " +
                    "Tool call executed: ${template.toolCall}. Baseline observation: ${template.reasoning}"

            val body = JSONObject().apply {
                put("model", settings.modelName.ifBlank { "gpt-4o-mini" })
                put("temperature", 0.2)
                put("max_tokens", 140)
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    },
                )
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            conn.disconnect()

            if (code !in 200..299) return@runCatching null

            val content = JSONObject(raw)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
                .trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val parsed = JSONObject(content)
            val reasoning = parsed.optString("reasoning", template.reasoning)
                .takeIf { it.isNotBlank() } ?: template.reasoning
            val confidence = parsed.optDouble("confidence", template.confidenceScore.toDouble())
                .toFloat()
                .coerceIn(0.1f, 0.99f)
            val risk = parsed.optDouble("risk", template.riskScore.toDouble())
                .toFloat()
                .coerceIn(0.05f, 0.99f)

                template.copy(
                    reasoning = reasoning,
                    confidenceScore = confidence,
                    riskScore = risk,
                )
            }.getOrNull()
        }
    }
}
