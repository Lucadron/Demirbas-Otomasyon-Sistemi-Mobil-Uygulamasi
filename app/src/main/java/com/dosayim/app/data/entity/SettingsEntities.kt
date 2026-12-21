package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kategoriler")
data class KategoriEntity(
    @PrimaryKey(autoGenerate = true)
    val kategoriNo: Int = 0,
    val kategoriAdi: String
)

@Entity(tableName = "lokasyonlar")
data class LokasyonEntity(
    @PrimaryKey
    val lokasyonNo: String,
    val organizasyon: String,
    val firma: String,
    val kat: String,
    val lokasyonAdi: String
)
