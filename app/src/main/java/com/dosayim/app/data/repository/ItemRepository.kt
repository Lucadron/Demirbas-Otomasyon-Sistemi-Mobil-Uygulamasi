package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.ItemDao
import com.dosayim.app.data.entity.ItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import com.dosayim.app.data.entity.capitalized
import com.dosayim.app.data.entity.codeKey

class ItemRepository(private val itemDao: ItemDao) {

    val allItems: Flow<List<ItemEntity>> = itemDao.getAllItems().map { rows -> rows.map { it.capitalized() } }

    val itemCount: Flow<Int> = itemDao.getItemCount()

    val allKategoriler: Flow<List<String>> = itemDao.getAllKategoriler()

    val allLokasyonlar: Flow<List<String>> = itemDao.getAllLokasyonlar()

    // Autocomplete için
    val allUrunAdlari: Flow<List<String>> = itemDao.getAllUrunAdlari()

    val allMarkalar: Flow<List<String>> = itemDao.getAllMarkalar()

    val allModeller: Flow<List<String>> = itemDao.getAllModeller()

    fun getModellerByMarka(marka: String): Flow<List<String>> {
        return itemDao.getModellerByMarka(marka)
    }

    suspend fun getItemById(id: Int): ItemEntity? {
        return itemDao.getItemById(id)?.capitalized()
    }

    suspend fun getItemBySeriNo(seriNo: String): ItemEntity? {
        return itemDao.getItemBySeriNo(seriNo)
    }

    suspend fun isSeriNoUsed(seriNo: String, excludeId: Int = 0): Boolean {
        val normalized = seriNo.codeKey()
        if (normalized.isBlank()) return false
        return itemDao.otherSerials(excludeId).any { it.codeKey() == normalized }
    }

    suspend fun getItemByBarkod(barkod: Long): ItemEntity? {
        return itemDao.getItemByBarkod(barkod)
    }

    /**
     * Mevcut kayıtlardaki en büyük barkod numarasını döndürür (yoksa 0).
     */
    suspend fun getMaxBarkod(): Long {
        return itemDao.getMaxBarkod() ?: 0L
    }

    /**
     * En son eklenen kaydın lokasyon numarasını döndürür (yoksa boş).
     */
    suspend fun getLastLokasyonNo(): String {
        return itemDao.getLastLokasyonNo() ?: ""
    }

    /**
     * En büyük barkoda sahip kaydın lokasyon numarasını döndürür (yoksa boş).
     */
    suspend fun getLokasyonByMaxBarkod(): String {
        return itemDao.getLokasyonByMaxBarkod() ?: ""
    }

    fun getItemsByKategori(kategori: String): Flow<List<ItemEntity>> {
        return itemDao.getItemsByKategori(kategori)
    }

    fun getItemsByLokasyon(lokasyonNo: String): Flow<List<ItemEntity>> {
        return itemDao.getItemsByLokasyon(lokasyonNo)
    }

    suspend fun insertItem(item: ItemEntity): Long = itemDao.saveChecked(item.capitalized())

    suspend fun insertItems(items: List<ItemEntity>, overwrite: Boolean = false) {
        itemDao.insertChecked(items.map { it.capitalized() }, overwrite)
    }

    suspend fun updateItem(item: ItemEntity) {
        itemDao.saveChecked(item.capitalized())
    }

    suspend fun deleteItem(item: ItemEntity) {
        itemDao.deleteItem(item)
    }

    suspend fun deleteAllItems() {
        itemDao.deleteAllItems()
    }
}
