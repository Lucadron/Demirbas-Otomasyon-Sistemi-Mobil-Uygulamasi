package com.dosayim.app.data.repository

import com.dosayim.app.data.dao.KategoriDao
import com.dosayim.app.data.entity.KategoriEntity
import kotlinx.coroutines.flow.Flow

class KategoriRepository(private val kategoriDao: KategoriDao) {

    val allKategoriler: Flow<List<KategoriEntity>> = kategoriDao.getAllKategoriler()

    val kategoriCount: Flow<Int> = kategoriDao.getKategoriCount()

    suspend fun getKategoriById(kategoriNo: Int): KategoriEntity? {
        return kategoriDao.getKategoriById(kategoriNo)
    }

    suspend fun getKategoriByAdi(kategoriAdi: String): KategoriEntity? {
        return kategoriDao.getKategoriByAdi(kategoriAdi)
    }

    suspend fun insertKategori(kategori: KategoriEntity): Long {
        return kategoriDao.insertKategori(kategori)
    }

    suspend fun updateKategori(kategori: KategoriEntity) {
        kategoriDao.updateKategori(kategori)
    }

    suspend fun deleteKategori(kategori: KategoriEntity) {
        kategoriDao.deleteKategori(kategori)
    }

    suspend fun deleteAllKategoriler() {
        kategoriDao.deleteAllKategoriler()
    }
}
