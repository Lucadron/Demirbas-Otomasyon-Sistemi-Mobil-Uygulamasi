package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

/**
 * Müşteri Verileri kaydı.
 *
 * "Yeni Kayıt" ekranındaki Seri No alanı ile bu tablodaki [barkod] alanı üzerinden
 * eşleştirme (lookup) yapılır. Eşleşen kaydın dolu alanları yeni kayıt formuna taşınır.
 */
@Entity(tableName = "musteri_verileri")
data class CustomerDataEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kategori: String = "",
    val urunAdi: String = "",
    val marka: String = "",
    val model: String = "",
    val seriNo: String = "",
    val barkod: String = "",
    val adet: Int = 1,
    val lokasyonNo: String = "",
    val zimmet: String = "",
    @ColumnInfo(defaultValue = "''") val cariKod: String = ""
)
