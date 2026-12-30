package com.example.ai

import android.util.Log
import com.example.model.ComprehensionQuestion
import com.example.model.Difficulty
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

private const val TAG = "QuestionGenerator"
private const val PRIMARY_MODEL = "gemini-3.8-flash"
private const val FALLBACK_MODEL = "gemini-flash-latest"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val API_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

private val POSITIONAL_OPTION_REGEX = Regex(
    "\\b(all of the above|none of the above|both [a-d] and [a-d]|either [a-d] or [a-d])\\b",
    RegexOption.IGNORE_CASE
)

class InvalidApiKeyException(message: String) : Exception(message)

class QuestionGeneratorRepository {

    private val systemInstructionText = """
        You are an expert reading comprehension exam writer.
        Follow every rule strictly:
        1. Use ONLY information stated in the passage or reasonably inferred from it. Never bring in outside facts.
        2. Every question must have EXACTLY 4 options and EXACTLY ONE unambiguously correct answer.
        3. Mix these five categories across the set: Main Idea, Detail, Inference, Vocabulary, and Author's Attitude.
        4. Never use positional options like "All of the above", "None of the above", or "Both A and B".
        5. Make all 4 options in each question roughly the SAME word count and grammatical structure so the correct answer does not stand out by length.
        6. Vary correctIndex across 0, 1, 2, and 3 evenly.
        7. For supportingQuote, copy an EXACT verbatim sentence or clause directly from the passage (exact spelling and punctuation) that proves the correct answer.
        8. For explanation, give a short, crisp 1-2 sentence rationale linking the quote to the correct answer.
    """.trimIndent()

    private fun buildResponseSchema(): JSONObject = JSONObject().apply {
        put("type", "OBJECT")
        put(
            "properties",
            JSONObject().apply {
                put(
                    "questions",
                    JSONObject().apply {
                        put("type", "ARRAY")
                        put("description", "List of reading comprehension multiple-choice questions")
                        put(
                            "items",
                            JSONObject().apply {
                                put("type", "OBJECT")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put(
                                            "category",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put(
                                                    "enum",
                                                    JSONArray(
                                                        listOf(
                                                            "Main Idea",
                                                            "Detail",
                                                            "Inference",
                                                            "Vocabulary",
                                                            "Author's Attitude"
                                                        )
                                                    )
                                                )
                                                put("description", "Reading skill tested by this question")
                                            }
                                        )
                                        put(
                                            "question",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put("description", "Clear multiple-choice question stem")
                                            }
                                        )
                                        put(
                                            "options",
                                            JSONObject().apply {
                                                put("type", "ARRAY")
                                                put("items", JSONObject().apply { put("type", "STRING") })
                                                put(
                                                    "description",
                                                    "Exactly 4 mutually distinct answer choices of similar length"
                                                )
                                            }
                                        )
                                        put(
                                            "correctIndex",
                                            JSONObject().apply {
                                                put("type", "INTEGER")
                                                put(
                                                    "description",
                                                    "0-based index (0, 1, 2, or 3) of the single correct option"
                                                )
                                            }
                                        )
                                        put(
                                            "explanation",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put(
                                                    "description",
                                                    "Concise 1-2 sentence explanation of why the correct option is right"
                                                )
                                            }
                                        )
                                        put(
                                            "supportingQuote",
                                            JSONObject().apply {
                                                put("type", "STRING")
                                                put(
                                                    "description",
                                                    "Exact verbatim sentence or phrase copied directly from the passage supporting the answer"
                                                )
                                            }
                                        )
                                    }
                                )
                                put(
                                    "required",
                                    JSONArray(
                                        listOf(
                                            "category",
                                            "question",
                                            "options",
                                            "correctIndex",
                                            "explanation",
                                            "supportingQuote"
                                        )
                                    )
                                )
                            }
                        )
                    }
                )
            }
        )
        put("required", JSONArray(listOf("questions")))
    }

    suspend fun generateQuestions(
        apiKey: String,
        passage: String,
        difficulty: Difficulty,
        questionCount: Int,
        onStatusUpdate: () -> Unit = {}
    ): List<ComprehensionQuestion> {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isEmpty()) {
            throw InvalidApiKeyException("Add your Gemini API key to generate questions.")
        }

        val difficultyRules = when (difficulty) {
            Difficulty.EASY -> """
                Difficulty: Easy (Class 9 level)
                - Use simple, clear English in stems and options.
                - Focus mostly on direct answers and straightforward vocabulary in context, with at most 1 light inference.
                - Wrong options should be clearly distinct from the correct answer while staying similar in length.
            """.trimIndent()
            Difficulty.MEDIUM -> """
                Difficulty: Medium
                - Include a balanced mix of main idea, detail, inference, vocabulary in context, and author's attitude.
                - Include plausible wrong options that require careful reading to rule out.
            """.trimIndent()
            Difficulty.HARD -> """
                Difficulty: Hard (Competitive exam level)
                - Focus mostly on inference, nuanced author's attitude, implicit assumptions, and subtle vocabulary in context.
                - Make wrong options very similar to the correct answer, differing by small but real shifts in scope, tone, certainty, or logic.
            """.trimIndent()
        }

        val prompt = """
            Generate exactly $questionCount multiple-choice reading comprehension questions for the passage below.

            $difficultyRules

            Passage:
            \"\"\"
            ${passage.trim()}
            \"\"\"
        """.trimIndent()

        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                callGeminiRest(
                    apiKey = cleanedKey,
                    model = PRIMARY_MODEL,
                    prompt = prompt,
                    includeThinkingLevelLow = true
                )
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; trying fallback model")
            onStatusUpdate()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                callGeminiRest(
                    apiKey = cleanedKey,
                    model = FALLBACK_MODEL,
                    prompt = prompt,
                    includeThinkingLevelLow = false
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: InvalidApiKeyException) {
            throw e
        } catch (e: RetryableGeminiException) {
            Log.w(TAG, "Primary model unavailable (HTTP ${e.code}); trying fallback model")
            onStatusUpdate()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                callGeminiRest(
                    apiKey = cleanedKey,
                    model = FALLBACK_MODEL,
                    prompt = prompt,
                    includeThinkingLevelLow = false
                )
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("The model returned an empty response. Please try again.")
        }

        return parseAndShuffleQuestions(rawJson)
    }

    private class RetryableGeminiException(val code: Int, message: String) : Exception(message)

    private suspend fun callGeminiRest(
        apiKey: String,
        model: String,
        prompt: String,
        includeThinkingLevelLow: Boolean
    ): String = withContext(Dispatchers.IO) {
        val url = URL("$API_BASE_URL/$model:generateContent")
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 30_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            // Send key via header so it never appears in URL logs.
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            val generationConfig = JSONObject().apply {
                put("responseMimeType", "application/json")
                put("responseSchema", buildResponseSchema())
                put("maxOutputTokens", 8192)
                if (includeThinkingLevelLow) {
                    put("thinkingConfig", JSONObject().apply { put("thinkingLevel", "LOW") })
                }
            }

            val body = JSONObject().apply {
                put(
                    "systemInstruction",
                    JSONObject().apply {
                        put("parts", JSONArray().put(JSONObject().put("text", systemInstructionText)))
                    }
                )
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().apply {
                            put("role", "user")
                            put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                        }
                    )
                )
                put("generationConfig", generationConfig)
            }

            connection.outputStream.use { out ->
                out.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()

            if (status !in 200..299) {
                val apiErrorMessage = extractApiErrorMessage(responseText)
                when {
                    status == 401 || status == 403 ||
                        apiErrorMessage.contains("api key", ignoreCase = true) ||
                        apiErrorMessage.contains("API_KEY_INVALID", ignoreCase = true) -> {
                        throw InvalidApiKeyException(
                            "Your Gemini API key was rejected. Check or replace it in API Key settings."
                        )
                    }
                    status == 404 || status == 429 || status == 503 || status == 504 -> {
                        throw RetryableGeminiException(
                            status,
                            apiErrorMessage.ifBlank { "Gemini API temporarily unavailable (HTTP $status)." }
                        )
                    }
                    status == 400 && includeThinkingLevelLow &&
                        apiErrorMessage.contains("thinking", ignoreCase = true) -> {
                        throw RetryableGeminiException(status, apiErrorMessage)
                    }
                    else -> {
                        throw IOException(
                            apiErrorMessage.ifBlank { "Gemini API request failed (HTTP $status)." }
                        )
                    }
                }
            }

            val json = JSONObject(responseText)
            val candidates = json.optJSONArray("candidates")
                ?: throw IllegalStateException("No answer candidates returned by Gemini.")
            if (candidates.length() == 0) {
                throw IllegalStateException("Gemini returned no content. Please try a different passage.")
            }
            val parts = candidates.getJSONObject(0)
                .optJSONObject("content")
                ?.optJSONArray("parts")
                ?: throw IllegalStateException("Incomplete response from Gemini.")

            val textBuffer = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "")
                if (text.isNotEmpty()) {
                    textBuffer.append(text)
                }
            }
            textBuffer.toString()
        } finally {
            connection.disconnect()
        }
    }

    private fun extractApiErrorMessage(errorBody: String): String {
        if (errorBody.isBlank()) return ""
        return try {
            JSONObject(errorBody).optJSONObject("error")?.optString("message", "").orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    private fun parseAndShuffleQuestions(jsonString: String): List<ComprehensionQuestion> {
        val cleaned = jsonString.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val root = JSONObject(cleaned)
        val array = root.getJSONArray("questions")
        val parsed = mutableListOf<ComprehensionQuestion>()
        val random = Random(System.currentTimeMillis())

        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val category = obj.optString("category", "Detail").ifBlank { "Detail" }
            val questionText = obj.getString("question").trim()
            val optionsArray = obj.getJSONArray("options")
            val originalOptions = (0 until optionsArray.length())
                .map { optionsArray.getString(it).trim() }
                .take(4)

            if (originalOptions.size < 4) continue

            val rawCorrectIndex = obj.getInt("correctIndex").coerceIn(0, originalOptions.lastIndex)
            val explanation = obj.getString("explanation").trim()
            val quote = obj.optString("supportingQuote", "").trim()

            val hasPositionalOption = originalOptions.any { POSITIONAL_OPTION_REGEX.containsMatchIn(it) }
            val (finalOptions, finalCorrectIndex) = if (hasPositionalOption) {
                originalOptions to rawCorrectIndex
            } else {
                val correctOption = originalOptions[rawCorrectIndex]
                val shuffled = originalOptions.shuffled(random)
                val newIndex = shuffled.indexOf(correctOption).coerceAtLeast(0)
                shuffled to newIndex
            }

            parsed.add(
                ComprehensionQuestion(
                    id = i + 1,
                    category = category,
                    question = questionText,
                    options = finalOptions,
                    correctIndex = finalCorrectIndex,
                    explanation = explanation,
                    supportingQuote = quote
                )
            )
        }

        if (parsed.isEmpty()) {
            throw IllegalStateException("No valid questions were returned. Please try again.")
        }
        return parsed
    }
}
