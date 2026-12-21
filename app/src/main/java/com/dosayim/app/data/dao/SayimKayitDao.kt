package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.SayimKayitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SayimKayitDao {
    @Query("SELECT * FROM sayim_kayitlari ORDER BY id DESC")
    fun getAllSayimKayitlari(): Flow<List<SayimKayitEntity>>

    @Query("SELECT * FROM sayim_kayitlari WHERE id = :id")
    suspend fun getById(id: Int): SayimKayitEntity?

    /**
     * Okutulan/aranan barkod ile eşleşen ilk kaydı döndürür.
     * Karşılaştırma baştaki/sondaki boşluklar kırpılarak yapılır.
     */
    @Query("SELECT * FROM sayim_kayitlari WHERE TRIM(barkod) = TRIM(:barkod) LIMIT 1")
    suspend fun findByBarkod(barkod: String): SayimKayitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SayimKayitEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SayimKayitEntity>)

    @Update
    suspend fun update(item: SayimKayitEntity)

    @Delete
    suspend fun delete(item: SayimKayitEntity)

    @Query("DELETE FROM sayim_kayitlari")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM sayim_kayitlari")
    fun getCount(): Flow<Int>
}
