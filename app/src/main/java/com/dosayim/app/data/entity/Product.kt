package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(
    tableName = "items"
)
data class ItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kategori: String,
    val urunAdi: String,
    val marka: String,
    val model: String,
    val seriNo: String,
    val barkod: Long,
    val adet: Int,
    val lokasyonNo: String,
    val sayimNotu: String? = null,
    val aciklama: String? = null,
    val zimmet: String? = null,
    val resimDosyaYolu: String,
    val kayitTarihi: Long = System.currentTimeMillis()
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String,
    val name: String,
    val quantity: Int = 0,
    val price: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
