package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.LokasyonEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LokasyonDao {
    @Query("SELECT * FROM lokasyonlar ORDER BY lokasyonAdi ASC")
    fun getAllLokasyonlar(): Flow<List<LokasyonEntity>>

    @Query("SELECT * FROM lokasyonlar WHERE lokasyonNo = :lokasyonNo")
    suspend fun getLokasyonById(lokasyonNo: String): LokasyonEntity?

    @Query("SELECT * FROM lokasyonlar WHERE organizasyon = :organizasyon ORDER BY lokasyonAdi ASC")
    fun getLokasyonlarByOrganizasyon(organizasyon: String): Flow<List<LokasyonEntity>>

    @Query("SELECT * FROM lokasyonlar WHERE firma = :firma ORDER BY lokasyonAdi ASC")
    fun getLokasyonlarByFirma(firma: String): Flow<List<LokasyonEntity>>

    @Query("SELECT * FROM lokasyonlar WHERE kat = :kat ORDER BY lokasyonAdi ASC")
    fun getLokasyonlarByKat(kat: String): Flow<List<LokasyonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLokasyon(lokasyon: LokasyonEntity)

    @Update
    suspend fun updateLokasyon(lokasyon: LokasyonEntity)

    @Delete
    suspend fun deleteLokasyon(lokasyon: LokasyonEntity)

    @Query("DELETE FROM lokasyonlar")
    suspend fun deleteAllLokasyonlar()

    @Query("SELECT COUNT(*) FROM lokasyonlar")
    fun getLokasyonCount(): Flow<Int>

    @Query("SELECT DISTINCT organizasyon FROM lokasyonlar ORDER BY organizasyon ASC")
    fun getAllOrganizasyonlar(): Flow<List<String>>

    @Query("SELECT DISTINCT firma FROM lokasyonlar ORDER BY firma ASC")
    fun getAllFirmalar(): Flow<List<String>>

    @Query("SELECT DISTINCT kat FROM lokasyonlar ORDER BY kat ASC")
    fun getAllKatlar(): Flow<List<String>>
}
