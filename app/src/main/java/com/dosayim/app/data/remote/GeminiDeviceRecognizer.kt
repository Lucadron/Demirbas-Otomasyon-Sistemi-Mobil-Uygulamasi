package com.dosayim.app.data.remote

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.min

data class DeviceInfo(
    val kategori: String = "",
    val urunAdi: String = "",
    val marka: String = "",
    val model: String = "",
    val guvenSkoru: String = ""
) {
    fun isEmpty(): Boolean =
        kategori.isBlank() && urunAdi.isBlank() && marka.isBlank() && model.isBlank()
}

sealed class RecognitionResult {
    data class Success(val info: DeviceInfo) : RecognitionResult()
    object NotRecognized : RecognitionResult()
    data class Error(val message: String) : RecognitionResult()
}

/**
 * Google Gemini Vision ile fotoğraftan cihaz tanımlama.
 *
 * 408/429/5xx ve geçici ağ hataları için sınırlı exponential backoff kullanır.
 */
class GeminiDeviceRecognizer {

    suspend fun recognize(
        imageBytes: ByteArray,
        apiKey: String,
        model: String,
        onRetry: (attempt: Int, maxRetries: Int) -> Unit = { _, _ -> }
    ): RecognitionResult = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext RecognitionResult.Error("API anahtarı tanımlı değil")
        }

        val endpoint = "$BASE_URL/${model.trim()}:generateContent?key=$apiKey"
        val base64Image = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
        val requestBody = buildRequestBody(base64Image)

        repeat(MAX_RETRIES + 1) { requestIndex ->
            val outcome = executeRequest(endpoint, requestBody)
            when (outcome) {
                is RequestOutcome.Success -> {
                    val info = parseGeminiJson(outcome.body)
                    return@withContext when {
                        info == null -> RecognitionResult.Error("Yanıt çözümlenemedi")
                        info.isEmpty() -> RecognitionResult.NotRecognized
                        else -> RecognitionResult.Success(info)
                    }
                }

                is RequestOutcome.Failure -> {
                    val retriesLeft = requestIndex < MAX_RETRIES
                    if (outcome.retryable && retriesLeft) {
                        val retryAttempt = requestIndex + 1
                        onRetry(retryAttempt, MAX_RETRIES)
                        delay(outcome.retryAfterMs ?: jitteredBackoffMs(retryAttempt))
                    } else {
                        return@withContext RecognitionResult.Error(
                            localizedFailure(outcome)
                        )
                    }
                }
            }
        }

        RecognitionResult.Error(
            "Gemini servisi şu anda yanıt vermiyor. Lütfen sonra tekrar deneyin."
        )
    }

    private fun executeRequest(
        endpoint: String,
        requestBody: String
    ): RequestOutcome {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 20_000
                readTimeout = 40_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }

            connection.outputStream.use { stream ->
                stream.write(requestBody.toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            if (code in 200..299) {
                RequestOutcome.Success(connection.inputStream.readTextAndClose())
            } else {
                val errorBody = connection.errorStream?.readTextAndClose().orEmpty()
                RequestOutcome.Failure(
                    statusCode = code,
                    message = parseGeminiError(errorBody) ?: "Sunucu hatası (HTTP $code)",
                    retryAfterMs = parseRetryAfterMs(
                        connection.getHeaderField("Retry-After")
                    ),
                    retryable = isRetryableStatus(code)
                )
            }
        } catch (_: SocketTimeoutException) {
            RequestOutcome.Failure(
                statusCode = null,
                message = "Bağlantı zaman aşımına uğradı",
                retryAfterMs = null,
                retryable = true
            )
        } catch (_: UnknownHostException) {
            RequestOutcome.Failure(
                statusCode = null,
                message = "Sunucuya ulaşılamadı. İnternet bağlantınızı kontrol edin",
                retryAfterMs = null,
                retryable = true
            )
        } catch (e: Exception) {
            RequestOutcome.Failure(
                statusCode = null,
                message = "İşlem hatası: ${e.message ?: "bilinmeyen"}",
                retryAfterMs = null,
                retryable = false
            )
        } finally {
            connection?.disconnect()
        }
    }

    private fun localizedFailure(failure: RequestOutcome.Failure): String {
        return when (failure.statusCode) {
            408 -> "Gemini sunucusu zamanında yanıt vermedi. Lütfen tekrar deneyin."
            429 -> "Gemini istek sınırına ulaşıldı. Kısa bir süre sonra tekrar deneyin."
            in 500..599 -> "Gemini servisi şu anda yoğun. Birkaç dakika sonra tekrar deneyin."
            null -> failure.message
            else -> failure.message
        }
    }

    private fun buildRequestBody(base64Image: String): String {
        val textPart = JSONObject().put("text", ANALYSIS_PROMPT)
        val imagePart = JSONObject().put(
            "inline_data",
            JSONObject()
                .put("mime_type", "image/jpeg")
                .put("data", base64Image)
        )
        val schema = JSONObject()
            .put("type", "OBJECT")
            .put(
                "properties",
                JSONObject()
                    .put(
                        "kategori",
                        JSONObject().put("type", "STRING")
                            .put("description", "Cihazın genel kategorisi. Kısa. Örn: 'Telekomünikasyon Ekipmanları'")
                    )
                    .put(
                        "urun_adi",
                        JSONObject().put("type", "STRING")
                            .put("description", "Yalnızca kısa Türkçe ürün adı. Marka/model YAZMA. Örn: 'IP Telefon'")
                    )
                    .put(
                        "marka",
                        JSONObject().put("type", "STRING")
                            .put("description", "Yalnızca marka adı. Örn: 'Grandstream'. Yoksa boş.")
                    )
                    .put(
                        "model",
                        JSONObject().put("type", "STRING")
                            .put("description", "Yalnızca model/kod. Örn: 'GXP1625'. Yoksa boş.")
                    )
                    .put(
                        "guven_skoru",
                        JSONObject().put("type", "STRING")
                            .put("description", "0 ile 1 arasında sayı. Örn: '0.90'")
                    )
            )
            .put("propertyOrdering", JSONArray().put("kategori").put("urun_adi").put("marka").put("model").put("guven_skoru"))
        val generationConfig = JSONObject()
            .put("responseMimeType", "application/json")
            .put("responseSchema", schema)
            .put("temperature", 0.1)

        return JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(textPart).put(imagePart))
                )
            )
            .put("generationConfig", generationConfig)
            .toString()
    }

    private sealed class RequestOutcome {
        data class Success(val body: String) : RequestOutcome()
        data class Failure(
            val statusCode: Int?,
            val message: String,
            val retryAfterMs: Long?,
            val retryable: Boolean
        ) : RequestOutcome()
    }

    companion object {
        private const val MAX_RETRIES = 3
        private const val BASE_BACKOFF_MS = 1_000L
        private const val MAX_BACKOFF_MS = 8_000L
        private const val MAX_JITTER_MS = 500L
        private const val MAX_RETRY_AFTER_MS = 10_000L
        private const val MAX_FIELD_LENGTH = 120

        private const val BASE_URL =
            "https://generativelanguage.googleapis.com/v1beta/models"

        private const val ANALYSIS_PROMPT =
            "Bu fotoğraftaki fiziksel varlığı, ofis eşyasını, teknik ekipmanı veya " +
                "laboratuvar/biyomedikal cihazını incele. Üzerindeki etiket, logo ve fiziksel " +
                "formdan yararlanarak alanları doldur.\n" +
                "ÇOK ÖNEMLİ KURALLAR:\n" +
                "- Her alana SADECE o alana ait kısa ve net değeri yaz.\n" +
                "- Açıklama, gerekçe, cümle veya analiz YAZMA.\n" +
                "- 'kategori': cihazın genel kategorisi (kısa).\n" +
                "- 'urun_adi': yalnızca kısa Türkçe ürün adı (örn. 'IP Telefon'). Marka veya model YAZMA.\n" +
                "- 'marka': yalnızca marka adı (örn. 'Grandstream').\n" +
                "- 'model': yalnızca model/kod (örn. 'GXP1625').\n" +
                "- 'guven_skoru': 0 ile 1 arası sayı.\n" +
                "- Emin olmadığın alanı boş bırak (uydurma yapma)."

        fun isRetryableStatus(statusCode: Int): Boolean =
            statusCode == 408 || statusCode == 429 || statusCode in 500..599

        fun calculateBackoffMs(retryAttempt: Int, jitterMs: Long): Long {
            val safeAttempt = retryAttempt.coerceIn(1, MAX_RETRIES)
            var delayMs = BASE_BACKOFF_MS
            repeat(safeAttempt - 1) {
                delayMs = min(delayMs * 2L, MAX_BACKOFF_MS)
            }
            return min(
                delayMs + jitterMs.coerceIn(0L, MAX_JITTER_MS),
                MAX_BACKOFF_MS
            )
        }

        fun jitteredBackoffMs(retryAttempt: Int): Long {
            val jitter = (Math.random() * (MAX_JITTER_MS + 1)).toLong()
            return calculateBackoffMs(retryAttempt, jitter)
        }

        fun parseRetryAfterMs(
            headerValue: String?,
            nowEpochMillis: Long = System.currentTimeMillis()
        ): Long? {
            if (headerValue.isNullOrBlank()) return null
            val raw = headerValue.trim()
            raw.toLongOrNull()?.let { seconds ->
                return seconds.coerceIn(0L, MAX_RETRY_AFTER_MS / 1_000L) * 1_000L
            }

            return try {
                val dateEpochMillis = ZonedDateTime
                    .parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME)
                    .toInstant()
                    .toEpochMilli()
                (dateEpochMillis - nowEpochMillis).coerceIn(0L, MAX_RETRY_AFTER_MS)
            } catch (_: Exception) {
                null
            }
        }

        fun parseGeminiJson(responseBody: String): DeviceInfo? {
            return try {
                val root = JSONObject(responseBody)
                val candidates = root.optJSONArray("candidates") ?: return null
                if (candidates.length() == 0) return null

                val content = candidates.getJSONObject(0).optJSONObject("content") ?: return null
                val parts = content.optJSONArray("parts") ?: return null
                val text = buildString {
                    for (index in 0 until parts.length()) {
                        append(parts.getJSONObject(index).optString("text", ""))
                    }
                }
                val cleaned = stripJsonFences(text).trim()
                if (cleaned.isBlank()) return null

                val obj = JSONObject(cleaned)
                val raw = DeviceInfo(
                    kategori = obj.optString("kategori").trim(),
                    urunAdi = obj.optString("urun_adi").trim(),
                    marka = obj.optString("marka").trim(),
                    model = obj.optString("model").trim(),
                    guvenSkoru = obj.optString("guven_skoru").trim()
                )
                sanitizeDeviceInfo(raw)
            } catch (_: Exception) {
                null
            }
        }

        /**
         * Model bazen tüm açıklamayı tek bir alana (genelde urun_adi) döküp
         * "marka: ... model: ..." biçiminde gömebiliyor. Bu durumda alanları
         * etiketlerden yeniden ayıklar ve her alanı kısaltıp temizler.
         *
         * Saf fonksiyon — birim test edilebilir.
         */
        fun sanitizeDeviceInfo(info: DeviceInfo): DeviceInfo {
            val blob = listOf(info.kategori, info.urunAdi, info.marka, info.model, info.guvenSkoru)
                .filter { it.isNotBlank() }
                .joinToString("\n")
            val labels = extractLabeledValues(blob)

            // Model birden fazla etiket gömdüyse (ör. hem marka: hem model:),
            // değerleri etiketlerden yeniden kur.
            val embedded = labels.size >= 2
            return if (embedded) {
                DeviceInfo(
                    kategori = cleanValue(labels["kategori"] ?: info.kategori),
                    urunAdi = cleanValue(labels["urun_adi"].orEmpty()),
                    marka = cleanValue(labels["marka"] ?: info.marka),
                    model = cleanValue(labels["model"] ?: info.model),
                    guvenSkoru = cleanValue(labels["guven_skoru"] ?: info.guvenSkoru)
                )
            } else {
                DeviceInfo(
                    kategori = cleanValue(info.kategori),
                    urunAdi = cleanValue(info.urunAdi),
                    marka = cleanValue(info.marka),
                    model = cleanValue(info.model),
                    guvenSkoru = cleanValue(info.guvenSkoru)
                )
            }
        }

        /**
         * Metin içindeki "etiket: değer" çiftlerini ayıklar.
         * Desteklenen etiketler: kategori, urun_adi, marka, model, guven_skoru.
         * Değer, bir sonraki etikete veya metin sonuna kadar alınır.
         */
        fun extractLabeledValues(text: String): Map<String, String> {
            if (text.isBlank()) return emptyMap()
            val regex = Regex("(kategori|urun_adi|ürün_adı|urun adi|marka|model|guven_skoru|güven_skoru)\\s*:", RegexOption.IGNORE_CASE)
            val matches = regex.findAll(text).toList()
            if (matches.isEmpty()) return emptyMap()

            val result = linkedMapOf<String, String>()
            for (i in matches.indices) {
                val keyRaw = matches[i].groupValues[1].lowercase()
                val key = when {
                    keyRaw.startsWith("kategori") -> "kategori"
                    keyRaw.startsWith("urun") || keyRaw.startsWith("ürün") -> "urun_adi"
                    keyRaw.startsWith("marka") -> "marka"
                    keyRaw.startsWith("model") -> "model"
                    keyRaw.startsWith("guven") || keyRaw.startsWith("güven") -> "guven_skoru"
                    else -> continue
                }
                val valueStart = matches[i].range.last + 1
                val valueEnd = if (i + 1 < matches.size) matches[i + 1].range.first else text.length
                val value = text.substring(valueStart, valueEnd)
                // İlk kez görülen etiketi koru (sonraki tekrarları yoksay)
                if (!result.containsKey(key)) {
                    result[key] = value
                }
            }
            return result
        }

        /**
         * Tek bir alan değerini temizler: kenar boşluk/tırnak/ayraç kaldırır,
         * iç boşlukları tekleştirir ve aşırı uzun değerleri güvenli sınıra keser.
         */
        fun cleanValue(raw: String): String {
            var value = raw.trim()
            // Satır sonu/çoklu boşlukları tek boşluğa indir
            value = value.replace(Regex("\\s+"), " ").trim()
            // Kenar tırnakları ve ayraçları temizle
            value = value.trim('"', '\'', '`', ',', ';', '.', '-', '–', '>', ' ').trim()
            // Güvenlik: tek satırlık bir alan için aşırı uzun metni kısalt
            if (value.length > MAX_FIELD_LENGTH) {
                value = value.take(MAX_FIELD_LENGTH).trim()
            }
            return value
        }

        fun parseGeminiError(responseBody: String): String? {
            return try {
                JSONObject(responseBody)
                    .optJSONObject("error")
                    ?.optString("message")
                    ?.takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }
        }

        fun stripJsonFences(raw: String): String {
            var value = raw.trim()
            if (value.startsWith("```")) {
                value = value.removePrefix("```")
                if (value.startsWith("json", ignoreCase = true)) {
                    value = value.substring(4)
                }
                val lastFence = value.lastIndexOf("```")
                if (lastFence >= 0) {
                    value = value.substring(0, lastFence)
                }
            }
            return value.trim()
        }
    }
}

private fun java.io.InputStream.readTextAndClose(): String {
    return BufferedReader(InputStreamReader(this, Charsets.UTF_8)).use {
        it.readText()
    }
}
