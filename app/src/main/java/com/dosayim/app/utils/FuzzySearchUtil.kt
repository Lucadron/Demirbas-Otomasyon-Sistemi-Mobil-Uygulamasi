package com.dosayim.app.utils

import kotlin.math.min

/**
 * Fuzzy Search (Bulanık Arama) için yardımcı fonksiyonlar
 * Yazım hatalarını tolere eder
 */
object FuzzySearchUtil {

    /**
     * Levenshtein Distance algoritması
     * İki string arasındaki minimum düzenleme mesafesini hesaplar
     *
     * @param s1 İlk string
     * @param s2 İkinci string
     * @return Düzenleme mesafesi (0 = tamamen eşit)
     */
    fun levenshteinDistance(s1: String, s2: String): Int {
        val str1 = s1.lowercase()
        val str2 = s2.lowercase()

        val len1 = str1.length
        val len2 = str2.length

        val dp = Array(len1 + 1) { IntArray(len2 + 1) }

        for (i in 0..len1) {
            dp[i][0] = i
        }

        for (j in 0..len2) {
            dp[0][j] = j
        }

        for (i in 1..len1) {
            for (j in 1..len2) {
                val cost = if (str1[i - 1] == str2[j - 1]) 0 else 1

                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,      // Silme
                    dp[i][j - 1] + 1,      // Ekleme
                    dp[i - 1][j - 1] + cost // Değiştirme
                )
            }
        }

        return dp[len1][len2]
    }

    /**
     * Benzerlik skoru hesaplar (0.0 - 1.0 arası)
     * 1.0 = Tamamen benzer
     * 0.0 = Hiç benzemez
     */
    fun similarityScore(query: String, target: String): Double {
        if (query.isEmpty() || target.isEmpty()) return 0.0

        val distance = levenshteinDistance(query, target)
        val maxLength = maxOf(query.length, target.length)

        return 1.0 - (distance.toDouble() / maxLength)
    }

    /**
     * Fuzzy search ile filtreleme
     * Minimum benzerlik eşiği: 0.6 (ayarlanabilir)
     *
     * @param query Arama sorgusu
     * @param items Aranacak liste
     * @param threshold Minimum benzerlik eşiği (0.0 - 1.0)
     * @return Benzerlik skoruna göre sıralanmış liste
     */
    fun fuzzyFilter(
        query: String,
        items: List<String>,
        threshold: Double = 0.6
    ): List<Pair<String, Double>> {
        if (query.isBlank()) {
            return items.map { it to 1.0 }
        }

        return items
            .map { item ->
                val score = calculateMatchScore(query, item)
                item to score
            }
            .filter { it.second >= threshold }
            .sortedByDescending { it.second }
    }

    /**
     * Gelişmiş eşleşme skoru
     * - Tam eşleşme: 1.0
     * - Başlangıç eşleşmesi: 0.9
     * - İçerik eşleşmesi: 0.7-0.8
     * - Fuzzy eşleşme: 0.6-0.7
     */
    private fun calculateMatchScore(query: String, target: String): Double {
        val queryLower = query.lowercase()
        val targetLower = target.lowercase()

        // Tam eşleşme
        if (queryLower == targetLower) {
            return 1.0
        }

        // Başlangıç eşleşmesi
        if (targetLower.startsWith(queryLower)) {
            return 0.95
        }

        // İçerik eşleşmesi
        if (targetLower.contains(queryLower)) {
            return 0.85
        }

        // Kelime bazlı eşleşme
        val queryWords = queryLower.split(" ")
        val targetWords = targetLower.split(" ")

        var wordMatchScore = 0.0
        queryWords.forEach { queryWord ->
            targetWords.forEach { targetWord ->
                if (targetWord.startsWith(queryWord)) {
                    wordMatchScore += 0.3
                } else if (targetWord.contains(queryWord)) {
                    wordMatchScore += 0.2
                }
            }
        }

        if (wordMatchScore > 0) {
            return min(0.8, 0.6 + wordMatchScore)
        }

        // Fuzzy eşleşme (Levenshtein)
        val fuzzyScore = similarityScore(queryLower, targetLower)
        return fuzzyScore
    }

    /**
     * Örnekler:
     * - "snsung" → "Samsung" (0.86 skor)
     * - "lap" → "Laptop" (0.95 başlangıç eşleşmesi)
     * - "hP" → "HP" (1.0 tam eşleşme)
     */
}
