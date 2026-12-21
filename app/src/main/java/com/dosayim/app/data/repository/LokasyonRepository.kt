package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.LokasyonDao
import com.dosayim.app.data.entity.LokasyonEntity
import kotlinx.coroutines.flow.Flow

class LokasyonRepository(private val lokasyonDao: LokasyonDao) {

    val allLokasyonlar: Flow<List<LokasyonEntity>> = lokasyonDao.getAllLokasyonlar()

    val lokasyonCount: Flow<Int> = lokasyonDao.getLokasyonCount()

    val allOrganizasyonlar: Flow<List<String>> = lokasyonDao.getAllOrganizasyonlar()

    val allFirmalar: Flow<List<String>> = lokasyonDao.getAllFirmalar()

    val allKatlar: Flow<List<String>> = lokasyonDao.getAllKatlar()

    suspend fun getLokasyonById(lokasyonNo: String): LokasyonEntity? {
        return lokasyonDao.getLokasyonById(lokasyonNo)
    }

    fun getLokasyonlarByOrganizasyon(organizasyon: String): Flow<List<LokasyonEntity>> {
        return lokasyonDao.getLokasyonlarByOrganizasyon(organizasyon)
    }

    fun getLokasyonlarByFirma(firma: String): Flow<List<LokasyonEntity>> {
        return lokasyonDao.getLokasyonlarByFirma(firma)
    }

    fun getLokasyonlarByKat(kat: String): Flow<List<LokasyonEntity>> {
        return lokasyonDao.getLokasyonlarByKat(kat)
    }

    suspend fun insertLokasyon(lokasyon: LokasyonEntity) {
        lokasyonDao.insertLokasyon(lokasyon)
    }

    suspend fun updateLokasyon(lokasyon: LokasyonEntity) {
        lokasyonDao.updateLokasyon(lokasyon)
    }

    suspend fun deleteLokasyon(lokasyon: LokasyonEntity) {
        lokasyonDao.deleteLokasyon(lokasyon)
    }

    suspend fun deleteAllLokasyonlar() {
        lokasyonDao.deleteAllLokasyonlar()
    }
}
