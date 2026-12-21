package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Autocomplete önerileri için kullanım frekansı tablosu
 * Her seçimde sayaç artırılır ve sık kullanılanlar üstte gösterilir
 */
@Entity(tableName = "autocomplete_usage")
data class AutocompleteUsageEntity(
    @PrimaryKey
    val value: String, // Ürün adı, marka veya model
    val type: AutocompleteType, // VALUE_TYPE: URUN_ADI, MARKA, MODEL
    var usageCount: Int = 0, // Kaç kez kullanıldı
    var lastUsedAt: Long = System.currentTimeMillis() // Son kullanım tarihi
)

enum class AutocompleteType {
    URUN_ADI,
    MARKA,
    MODEL
}
