package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.CatalogDao
import com.dosayim.app.data.entity.CatalogItemEntity
import kotlinx.coroutines.flow.Flow

class CatalogRepository(private val catalogDao: CatalogDao) {

    val allCatalogItems: Flow<List<CatalogItemEntity>> = catalogDao.getAllCatalogItems()

    val catalogCount: Flow<Int> = catalogDao.getCatalogCount()

    suspend fun getCatalogItemById(id: Int): CatalogItemEntity? {
        return catalogDao.getCatalogItemById(id)
    }

    suspend fun insertCatalogItem(item: CatalogItemEntity): Long {
        return catalogDao.insertCatalogItem(item)
    }

    suspend fun updateCatalogItem(item: CatalogItemEntity) {
        catalogDao.updateCatalogItem(item)
    }

    suspend fun deleteCatalogItem(item: CatalogItemEntity) {
        catalogDao.deleteCatalogItem(item)
    }
}
