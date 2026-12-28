package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Transaction
import com.dosayim.app.data.entity.codeKey
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.ItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ItemDao {
    @Query("SELECT * FROM items ORDER BY kayitTarihi DESC")
    fun getAllItems(): Flow<List<ItemEntity>>

    @Query("SELECT seriNo FROM items WHERE seriNo != ''")
    fun observeRecordedPlates(): Flow<List<String>>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun getItemById(id: Int): ItemEntity?

    @Query("SELECT * FROM items WHERE seriNo = :seriNo")
    suspend fun getItemBySeriNo(seriNo: String): ItemEntity?

    @Query("SELECT seriNo FROM items WHERE id != :excludeId AND seriNo != ''")
    suspend fun otherSerials(excludeId: Int): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM items WHERE barkod = :barcode AND id != :excludeId)")
    suspend fun barcodeUsed(barcode: Long, excludeId: Int): Boolean

    @Transaction
    suspend fun saveChecked(item: ItemEntity): Long {
        val key = item.seriNo.codeKey()
        require(key.isEmpty() || otherSerials(item.id).none { it.codeKey() == key }) {
            "Bu Seri No daha önce girilmiştir."
        }
        require(item.barkod <= 0 || !barcodeUsed(item.barkod, item.id)) { "Barkod zaten kayıtlı." }
        if (item.id == 0) return insertItem(item)
        check(updateItem(item) == 1) { "Kayıt bulunamadı." }
        return item.id.toLong()
    }

    @Transaction
    suspend fun insertChecked(rows: List<ItemEntity>, overwrite: Boolean) {
        require(rows.isNotEmpty()) { "Aktarılacak kayıt yok." }
        if (overwrite) deleteAllItems()
        val barcodes = mutableSetOf<Long>()
        val keys = otherSerials(0).mapTo(mutableSetOf()) { it.codeKey() }
        for (row in rows) {
            require(row.barkod > 0 && barcodes.add(row.barkod) && (overwrite || !barcodeUsed(row.barkod, row.id))) {
                "Geçersiz veya tekrarlanan barkod: ${row.barkod}. Aktarım iptal edildi."
            }
            val key = row.seriNo.codeKey()
            require(key.isEmpty() || keys.add(key)) { "Bu Seri No daha önce girilmiştir." }
        }
        insertItems(rows)
    }

    @Query("SELECT * FROM items WHERE barkod = :barkod")
    suspend fun getItemByBarkod(barkod: Long): ItemEntity?

    @Query("SELECT * FROM items WHERE kategori = :kategori ORDER BY kayitTarihi DESC")
    fun getItemsByKategori(kategori: String): Flow<List<ItemEntity>>

    @Query("SELECT * FROM items WHERE lokasyonNo = :lokasyonNo ORDER BY kayitTarihi DESC")
    fun getItemsByLokasyon(lokasyonNo: String): Flow<List<ItemEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertItem(item: ItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ItemEntity>)

    @Update
    suspend fun updateItem(item: ItemEntity): Int

    @Delete
    suspend fun deleteItem(item: ItemEntity)

    @Query("DELETE FROM items")
    suspend fun deleteAllItems()

    @Query("SELECT COUNT(*) FROM items")
    fun getItemCount(): Flow<Int>

    @Query("SELECT MAX(barkod) FROM items")
    suspend fun getMaxBarkod(): Long?

    @Query("SELECT lokasyonNo FROM items ORDER BY kayitTarihi DESC LIMIT 1")
    suspend fun getLastLokasyonNo(): String?

    // Check again inside the same transaction as the inserts, even if the UI index was clear.
    @Transaction
    suspend fun insertCopies(rows: List<ItemEntity>): Long {
        require(rows.isNotEmpty())
        var lastId = 0L
        for (row in rows) {
            require(row.id == 0 && row.seriNo.isEmpty() && row.barkod > 0)
            require(!barcodeUsed(row.barkod, 0)) { "${row.barkod} BARKODU ZATEN KAYITLI" }
            lastId = insertItem(row)
        }
        return lastId
    }

    @Query("SELECT DISTINCT kategori FROM items ORDER BY kategori ASC")
    fun getAllKategoriler(): Flow<List<String>>

    @Query("SELECT DISTINCT lokasyonNo FROM items ORDER BY lokasyonNo ASC")
    fun getAllLokasyonlar(): Flow<List<String>>

    // Autocomplete için benzersiz değerler
    @Query("SELECT DISTINCT urunAdi FROM items WHERE urunAdi != '' ORDER BY urunAdi ASC")
    fun getAllUrunAdlari(): Flow<List<String>>

    @Query("SELECT DISTINCT marka FROM items WHERE marka != '' ORDER BY marka ASC")
    fun getAllMarkalar(): Flow<List<String>>

    @Query("SELECT DISTINCT model FROM items WHERE model != '' ORDER BY model ASC")
    fun getAllModeller(): Flow<List<String>>

    @Query("SELECT DISTINCT model FROM items WHERE marka = :marka AND model != '' ORDER BY model ASC")
    fun getModellerByMarka(marka: String): Flow<List<String>>
}
