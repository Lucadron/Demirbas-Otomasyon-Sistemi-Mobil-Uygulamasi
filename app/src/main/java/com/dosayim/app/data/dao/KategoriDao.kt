package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.KategoriEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KategoriDao {
    @Query("SELECT * FROM kategoriler ORDER BY kategoriAdi ASC")
    fun getAllKategoriler(): Flow<List<KategoriEntity>>

    @Query("SELECT * FROM kategoriler WHERE kategoriNo = :kategoriNo")
    suspend fun getKategoriById(kategoriNo: Int): KategoriEntity?

    @Query("SELECT * FROM kategoriler WHERE kategoriAdi = :kategoriAdi")
    suspend fun getKategoriByAdi(kategoriAdi: String): KategoriEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKategori(kategori: KategoriEntity): Long

    @Update
    suspend fun updateKategori(kategori: KategoriEntity)

    @Delete
    suspend fun deleteKategori(kategori: KategoriEntity)

    @Query("DELETE FROM kategoriler")
    suspend fun deleteAllKategoriler()

    @Query("SELECT COUNT(*) FROM kategoriler")
    fun getKategoriCount(): Flow<Int>
}
