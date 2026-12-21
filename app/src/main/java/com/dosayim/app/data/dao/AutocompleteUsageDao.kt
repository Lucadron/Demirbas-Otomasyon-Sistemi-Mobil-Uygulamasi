package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.AutocompleteType
import com.dosayim.app.data.entity.AutocompleteUsageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AutocompleteUsageDao {

    /**
     * Kullanım frekansını artır (UPSERT)
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(usage: AutocompleteUsageEntity)

    /**
     * Belirli bir değerin kullanım sayısını artır
     */
    suspend fun incrementUsage(value: String, type: AutocompleteType) {
        val current = getUsageByValue(value, type)
        if (current != null) {
            insertOrUpdate(
                current.copy(
                    usageCount = current.usageCount + 1,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        } else {
            insertOrUpdate(
                AutocompleteUsageEntity(
                    value = value,
                    type = type,
                    usageCount = 1,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        }
    }

    /**
     * Tipe göre kullanım frekansını getir
     */
    @Query("SELECT * FROM autocomplete_usage WHERE type = :type ORDER BY usageCount DESC, lastUsedAt DESC")
    fun getUsagesByType(type: AutocompleteType): Flow<List<AutocompleteUsageEntity>>

    /**
     * Belirli bir değerin kullanım bilgisini getir
     */
    @Query("SELECT * FROM autocomplete_usage WHERE value = :value AND type = :type")
    suspend fun getUsageByValue(value: String, type: AutocompleteType): AutocompleteUsageEntity?

    /**
     * Frekans bazlı sıralı değerler (sadece value'lar)
     */
    @Query("SELECT value FROM autocomplete_usage WHERE type = :type ORDER BY usageCount DESC, lastUsedAt DESC")
    fun getFrequentValues(type: AutocompleteType): Flow<List<String>>

    /**
     * Tüm kullanım verilerini sil
     */
    @Query("DELETE FROM autocomplete_usage")
    suspend fun clearAll()

    /**
     * Tipe göre kullanım verilerini sil
     */
    @Query("DELETE FROM autocomplete_usage WHERE type = :type")
    suspend fun clearByType(type: AutocompleteType)
}
