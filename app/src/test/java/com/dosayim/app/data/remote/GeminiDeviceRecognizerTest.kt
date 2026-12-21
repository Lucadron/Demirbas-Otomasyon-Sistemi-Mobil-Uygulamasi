package com.dosayim.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * GeminiDeviceRecognizer saf çözümleme fonksiyonları için birim testleri.
 * Ağ gerektirmez.
 */
class GeminiDeviceRecognizerTest {

    private fun apiResponse(innerJsonText: String): String {
        // Gemini generateContent yanıt yapısını taklit eder; inner text JSON kaçışlı gömülür.
        val escaped = innerJsonText
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
        return """
            {
              "candidates": [
                {
                  "content": { "parts": [ { "text": "$escaped" } ] },
                  "finishReason": "STOP"
                }
              ]
            }
        """.trimIndent()
    }

    @Test
    fun parseGeminiJson_validResponse_returnsAllFields() {
        val inner = """{"kategori":"Dizüstü Bilgisayar","urun_adi":"Notebook","marka":"Dell","model":"Latitude 5420","guven_skoru":"yüksek"}"""
        val info = GeminiDeviceRecognizer.parseGeminiJson(apiResponse(inner))

        assertNotNull(info)
        assertEquals("Dizüstü Bilgisayar", info!!.kategori)
        assertEquals("Notebook", info.urunAdi)
        assertEquals("Dell", info.marka)
        assertEquals("Latitude 5420", info.model)
        assertEquals("yüksek", info.guvenSkoru)
        assertTrue(!info.isEmpty())
    }

    @Test
    fun parseGeminiJson_markdownFencedJson_isCleanedAndParsed() {
        val inner = "```json\n{\"kategori\":\"Yazıcı\",\"urun_adi\":\"\",\"marka\":\"HP\",\"model\":\"\",\"guven_skoru\":\"\"}\n```"
        val info = GeminiDeviceRecognizer.parseGeminiJson(apiResponse(inner))

        assertNotNull(info)
        assertEquals("Yazıcı", info!!.kategori)
        assertEquals("HP", info.marka)
        assertEquals("", info.urunAdi)
        assertEquals("", info.model)
    }

    @Test
    fun parseGeminiJson_missingFields_defaultToBlank() {
        val inner = """{"marka":"Canon"}"""
        val info = GeminiDeviceRecognizer.parseGeminiJson(apiResponse(inner))

        assertNotNull(info)
        assertEquals("Canon", info!!.marka)
        assertEquals("", info.kategori)
        assertEquals("", info.urunAdi)
        assertEquals("", info.model)
        assertEquals("", info.guvenSkoru)
    }

    @Test
    fun parseGeminiJson_allBlank_isEmptyTrue() {
        val inner = """{"kategori":"","urun_adi":"","marka":"","model":"","guven_skoru":"düşük"}"""
        val info = GeminiDeviceRecognizer.parseGeminiJson(apiResponse(inner))

        assertNotNull(info)
        assertTrue(info!!.isEmpty())
    }

    @Test
    fun parseGeminiJson_malformedBody_returnsNull() {
        assertNull(GeminiDeviceRecognizer.parseGeminiJson("not-a-json"))
        assertNull(GeminiDeviceRecognizer.parseGeminiJson("""{"candidates":[]}"""))
    }

    @Test
    fun parseGeminiError_extractsMessage() {
        val body = """{"error":{"code":400,"message":"API key not valid","status":"INVALID_ARGUMENT"}}"""
        assertEquals("API key not valid", GeminiDeviceRecognizer.parseGeminiError(body))
    }

    @Test
    fun parseGeminiError_noError_returnsNull() {
        assertNull(GeminiDeviceRecognizer.parseGeminiError("""{"ok":true}"""))
        assertNull(GeminiDeviceRecognizer.parseGeminiError("broken"))
    }

    @Test
    fun parseGeminiJson_embeddedLabelsInUrunAdi_areReExtractedIntoFields() {
        // Modelin tüm açıklamayı urun_adi'ye döküp etiketleri gömdüğü gerçek senaryo
        val inner = """{"kategori":"Telekomünikasyon Ekipmanları","urun_adi":"IP Telefon Masaüstü Telefonu / VoIP Telefonu olduğunu gösteriyor. -> Sadeleştirelim: Kategori: Telekomünikasyon Ekipmanları, urun_adi: IP Telefon, marka: Grandstream, model: GXP1600 Serisi, guven_skoru: 0.90","marka":"","model":"","guven_skoru":""}"""
        val info = GeminiDeviceRecognizer.parseGeminiJson(apiResponse(inner))

        assertNotNull(info)
        assertEquals("Telekomünikasyon Ekipmanları", info!!.kategori)
        assertEquals("IP Telefon", info.urunAdi)
        assertEquals("Grandstream", info.marka)
        assertEquals("GXP1600 Serisi", info.model)
        assertEquals("0.90", info.guvenSkoru)
    }

    @Test
    fun sanitizeDeviceInfo_cleanFields_arePreservedWithoutLabels() {
        val raw = DeviceInfo(
            kategori = "Dizüstü Bilgisayar",
            urunAdi = "Notebook",
            marka = "Dell",
            model = "Latitude 5420",
            guvenSkoru = "yüksek"
        )
        val cleaned = GeminiDeviceRecognizer.sanitizeDeviceInfo(raw)

        assertEquals("Dizüstü Bilgisayar", cleaned.kategori)
        assertEquals("Notebook", cleaned.urunAdi)
        assertEquals("Dell", cleaned.marka)
        assertEquals("Latitude 5420", cleaned.model)
        assertEquals("yüksek", cleaned.guvenSkoru)
    }

    @Test
    fun extractLabeledValues_parsesLabelsUntilNextLabel() {
        val text = "Kategori: Yazıcı, marka: HP, model: LaserJet 1020, guven_skoru: 0.80"
        val map = GeminiDeviceRecognizer.extractLabeledValues(text)

        assertEquals("Yazıcı", GeminiDeviceRecognizer.cleanValue(map["kategori"] ?: ""))
        assertEquals("HP", GeminiDeviceRecognizer.cleanValue(map["marka"] ?: ""))
        assertEquals("LaserJet 1020", GeminiDeviceRecognizer.cleanValue(map["model"] ?: ""))
        assertEquals("0.80", GeminiDeviceRecognizer.cleanValue(map["guven_skoru"] ?: ""))
    }

    @Test
    fun cleanValue_trimsQuotesSeparatorsAndWhitespace() {
        assertEquals("IP Telefon", GeminiDeviceRecognizer.cleanValue("  IP   Telefon,  "))
        assertEquals("Grandstream", GeminiDeviceRecognizer.cleanValue("\"Grandstream\""))
        assertEquals("GXP1625", GeminiDeviceRecognizer.cleanValue("GXP1625."))
    }

    @Test
    fun stripJsonFences_removesFences() {
        assertEquals("{\"a\":1}", GeminiDeviceRecognizer.stripJsonFences("```json\n{\"a\":1}\n```"))
        assertEquals("{\"a\":1}", GeminiDeviceRecognizer.stripJsonFences("```\n{\"a\":1}\n```"))
        assertEquals("{\"a\":1}", GeminiDeviceRecognizer.stripJsonFences("{\"a\":1}"))
    }

    @Test
    fun isRetryableStatus_onlyReturnsTrueForTransientStatuses() {
        assertTrue(GeminiDeviceRecognizer.isRetryableStatus(408))
        assertTrue(GeminiDeviceRecognizer.isRetryableStatus(429))
        assertTrue(GeminiDeviceRecognizer.isRetryableStatus(500))
        assertTrue(GeminiDeviceRecognizer.isRetryableStatus(503))
        assertTrue(GeminiDeviceRecognizer.isRetryableStatus(599))

        assertFalse(GeminiDeviceRecognizer.isRetryableStatus(400))
        assertFalse(GeminiDeviceRecognizer.isRetryableStatus(401))
        assertFalse(GeminiDeviceRecognizer.isRetryableStatus(403))
        assertFalse(GeminiDeviceRecognizer.isRetryableStatus(404))
    }

    @Test
    fun calculateBackoffMs_usesExponentialDelayAndJitterBounds() {
        assertEquals(1_000L, GeminiDeviceRecognizer.calculateBackoffMs(1, 0))
        assertEquals(1_500L, GeminiDeviceRecognizer.calculateBackoffMs(1, 500))
        assertEquals(2_100L, GeminiDeviceRecognizer.calculateBackoffMs(2, 100))
        assertEquals(4_500L, GeminiDeviceRecognizer.calculateBackoffMs(3, 500))
        assertEquals(1_500L, GeminiDeviceRecognizer.calculateBackoffMs(1, 5_000))
    }

    @Test
    fun parseRetryAfterMs_parsesSecondsAndCapsLargeValues() {
        assertEquals(2_000L, GeminiDeviceRecognizer.parseRetryAfterMs("2"))
        assertEquals(10_000L, GeminiDeviceRecognizer.parseRetryAfterMs("120"))
        assertEquals(0L, GeminiDeviceRecognizer.parseRetryAfterMs("-2"))
        assertNull(GeminiDeviceRecognizer.parseRetryAfterMs("invalid"))
        assertNull(GeminiDeviceRecognizer.parseRetryAfterMs(null))
    }

    @Test
    fun parseRetryAfterMs_parsesHttpDateAndClampsPastDates() {
        val now = 1_445_411_880_000L
        val fiveSecondsLater = 1_445_411_885_000L
        val futureHeader = "Wed, 21 Oct 2015 07:18:05 GMT"
        val pastHeader = "Wed, 21 Oct 2015 07:17:59 GMT"

        assertEquals(
            fiveSecondsLater - now,
            GeminiDeviceRecognizer.parseRetryAfterMs(futureHeader, now)
        )
        assertEquals(0L, GeminiDeviceRecognizer.parseRetryAfterMs(pastHeader, now))
    }
}
