package com.dosayim.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dosayim.app.data.entity.CatalogItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {
    @Query("SELECT * FROM catalog_items ORDER BY kayitTarihi DESC")
    fun getAllCatalogItems(): Flow<List<CatalogItemEntity>>

    @Query("SELECT * FROM catalog_items WHERE id = :id")
    suspend fun getCatalogItemById(id: Int): CatalogItemEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCatalogItem(item: CatalogItemEntity): Long

    @Update
    suspend fun updateCatalogItem(item: CatalogItemEntity)

    @Delete
    suspend fun deleteCatalogItem(item: CatalogItemEntity)

    @Query("SELECT COUNT(*) FROM catalog_items")
    fun getCatalogCount(): Flow<Int>
}
