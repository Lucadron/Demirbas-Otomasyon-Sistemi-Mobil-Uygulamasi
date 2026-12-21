package com.dosayim.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Demirbaş Tekrar Sayım ve Var/Yok Kontrol kaydı.
 *
 * Alan sırası "Müşteri Verileri" modeliyle uyumludur. Yalnızca [barkod] zorunludur;
 * diğer tüm alanlar boş bırakılabilir (nullable mantığıyla boş string varsayılır).
 *
 * Kaynaklar aynı tabloyu/yapıyı kullanır:
 *  - "Yeni Kayıt" (items) formundan çekilen kayıtlar
 *  - Excel'den içe aktarılan kayıtlar
 *  - Sahada barkod okutularak eklenen/güncellenen kayıtlar
 *
 * [sayimNotu] var/yok kontrolünün durumunu taşır:
 *  - "Var"       : barkod okutulup mevcut kayıtta eşleşme bulundu
 *  - "Yeni Ürün" : okutulan barkod kayıtlarda yoktu, yeni oluşturuldu
 */
@Entity(tableName = "sayim_kayitlari")
data class SayimKayitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val barkod: String,
    val kategori: String = "",
    val urunAdi: String = "",
    val marka: String = "",
    val model: String = "",
    val seriNo: String = "",
    val lokasyonBarkodu: String = "",
    val zimmet: String = "",
    val sayimNotu: String = "",
    val resimDosyaYolu: String = "",
    val kayitTarihi: Long = System.currentTimeMillis()
)
