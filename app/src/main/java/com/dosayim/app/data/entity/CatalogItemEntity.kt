package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Katalog ve Numune Ürün kaydı.
 * Sık kullanılan örnek ürünlerin şablonlarını tutar; yeni kayıt oluştururken
 * bu bilgiler form alanlarına otomatik doldurulur.
 */
@Entity(tableName = "catalog_items")
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kategori: String = "",
    val urunAdi: String,
    val marka: String = "",
    val model: String = "",
    val seriNo: String = "",
    val sayimNotu: String = "",
    val resimDosyaYolu: String = "",
    val kayitTarihi: Long = System.currentTimeMillis()
)
