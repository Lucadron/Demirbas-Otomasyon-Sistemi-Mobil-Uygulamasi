package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.SayimKayitDao
import com.dosayim.app.data.entity.SayimKayitEntity
import kotlinx.coroutines.flow.Flow

class SayimRepository(private val sayimKayitDao: SayimKayitDao) {

    val allKayitlar: Flow<List<SayimKayitEntity>> = sayimKayitDao.getAllSayimKayitlari()

    val kayitCount: Flow<Int> = sayimKayitDao.getCount()

    suspend fun getById(id: Int): SayimKayitEntity? {
        return sayimKayitDao.getById(id)
    }

    suspend fun findByBarkod(barkod: String): SayimKayitEntity? {
        if (barkod.isBlank()) return null
        return sayimKayitDao.findByBarkod(barkod)
    }

    suspend fun insert(item: SayimKayitEntity): Long {
        return sayimKayitDao.insert(item)
    }

    suspend fun insertAll(items: List<SayimKayitEntity>) {
        sayimKayitDao.insertAll(items)
    }

    suspend fun update(item: SayimKayitEntity) {
        sayimKayitDao.update(item)
    }

    suspend fun delete(item: SayimKayitEntity) {
        sayimKayitDao.delete(item)
    }

    suspend fun deleteAll() {
        sayimKayitDao.deleteAll()
    }
}
