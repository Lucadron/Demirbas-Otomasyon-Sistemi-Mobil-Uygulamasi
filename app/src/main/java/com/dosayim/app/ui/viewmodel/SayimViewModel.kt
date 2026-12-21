package com.dosayim.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.SayimKayitEntity
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.data.repository.SayimRepository
import com.dosayim.app.utils.ExcelExporter
import com.dosayim.app.utils.ExcelImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Barkod okutma/arama sonucu durumu.
 */
enum class ScanStatus { VAR, YENI_URUN }

data class ScanResult(
    val kayit: SayimKayitEntity,
    val status: ScanStatus
)

data class SayimUiState(
    val items: List<SayimKayitEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val barkodQuery: String = "",
    val lastScan: ScanResult? = null,
    val message: String? = null,
    val isError: Boolean = false,
    // Yeni Kayıt Formu'na aktarımda üzerine yazma onayı için bekleyen kayıt sayısı
    val transferConfirmExistingCount: Int? = null
)

/**
 * "Sayım ve Kontrol" modülü iş mantığı.
 *
 * Aynı veri tabanını kullanır:
 *  - Yeni Kayıt (items) formundan çekme
 *  - Excel içe/dışa aktarma
 *  - Barkod okutma: bulunursa "Var", bulunmazsa "Yeni Ürün"
 *  - Yeni Kayıt Formu'na toplu aktarım (üzerine yazma onaylı)
 */
class SayimViewModel(
    private val repository: SayimRepository,
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(SayimUiState())
    val state: StateFlow<SayimUiState> = _state.asStateFlow()

    init {
        observeItems()
    }

    private fun observeItems() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            repository.allKayitlar.collect { list ->
                _state.value = _state.value.copy(items = list, isLoading = false)
            }
        }
    }

    fun onBarkodQueryChanged(value: String) {
        _state.value = _state.value.copy(barkodQuery = value)
    }

    /**
     * Barkod okutma/arama akışının çekirdeği.
     *
     * - Eşleşme bulunursa: Sayım Notu "Yeni Ürün" değilse "Var" yapılır ve güncellenir.
     * - Sayım Notu "Yeni Ürün" ise kayıt değiştirilmez ve kullanıcı uyarılır.
     * - Eşleşme yoksa: yeni kayıt oluşturulur, Sayım Notu "Yeni Ürün" yazılır.
     */
    fun processBarkod(rawBarkod: String) {
        val barkod = rawBarkod.trim()
        if (barkod.isBlank()) {
            _state.value = _state.value.copy(message = "Barkod boş olamaz", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                val existing = repository.findByBarkod(barkod)
                if (existing != null) {
                    if (existing.sayimNotu.trim().equals("Yeni Ürün", ignoreCase = true)) {
                        _state.value = _state.value.copy(
                            message = "⚠️ Bu ürünün \"Sayım Notu\" alanında \"Yeni Ürün\" yazıyor. Kayıt değiştirilmedi.",
                            isError = false
                        )
                        return@launch
                    }

                    val updated = existing.copy(sayimNotu = "Var")
                    repository.update(updated)
                    _state.value = _state.value.copy(
                        barkodQuery = "",
                        lastScan = ScanResult(updated, ScanStatus.VAR),
                        message = "✓ Bulundu • \"Var\" olarak işaretlendi",
                        isError = false
                    )
                } else {
                    val yeni = SayimKayitEntity(barkod = barkod, sayimNotu = "Yeni Ürün")
                    val newId = repository.insert(yeni)
                    _state.value = _state.value.copy(
                        barkodQuery = "",
                        lastScan = ScanResult(yeni.copy(id = newId.toInt()), ScanStatus.YENI_URUN),
                        message = "+ Yeni barkod eklendi • \"Yeni Ürün\"",
                        isError = false
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "İşlem hatası: ${e.message}", isError = true)
            }
        }
    }

    fun addKayit(item: SayimKayitEntity) {
        viewModelScope.launch {
            try {
                repository.insert(item)
                _state.value = _state.value.copy(message = "✓ Kayıt eklendi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Ekleme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun updateKayit(item: SayimKayitEntity) {
        viewModelScope.launch {
            try {
                repository.update(item)
                _state.value = _state.value.copy(message = "✓ Kayıt güncellendi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Güncelleme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun deleteKayit(item: SayimKayitEntity) {
        viewModelScope.launch {
            try {
                repository.delete(item)
                _state.value = _state.value.copy(message = "✓ Kayıt silindi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Silme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            try {
                repository.deleteAll()
                _state.value = _state.value.copy(
                    message = "✓ Tüm sayım kayıtları silindi",
                    isError = false,
                    lastScan = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Silme hatası: ${e.message}", isError = true)
            }
        }
    }

    /**
     * Yeni Kayıt (items) formundaki mevcut kayıtları sayım tablosuna çeker.
     */
    fun pullFromYeniKayit() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val items = itemRepository.allItems.first()
                if (items.isEmpty()) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = true,
                        message = "Yeni Kayıt Formu'nda çekilecek kayıt bulunamadı"
                    )
                    return@launch
                }
                val mapped = items.map { it.toSayimKayit() }
                withContext(Dispatchers.IO) { repository.insertAll(mapped) }
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = false,
                    message = "✅ ${mapped.size} kayıt Yeni Kayıt Formu'ndan çekildi"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = true,
                    message = "Çekme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Yeni Kayıt Formu'na aktarım talebi. Hedefte veri varsa önce onay ister.
     */
    fun requestTransferToYeniKayit() {
        viewModelScope.launch {
            if (_state.value.items.isEmpty()) {
                _state.value = _state.value.copy(
                    message = "Aktarılacak sayım kaydı bulunamadı",
                    isError = true
                )
                return@launch
            }
            val existingCount = itemRepository.itemCount.first()
            if (existingCount > 0) {
                // Çakışma/üzerine yazma uyarısı için onay beklet
                _state.value = _state.value.copy(transferConfirmExistingCount = existingCount)
            } else {
                performTransferToYeniKayit(overwrite = false)
            }
        }
    }

    fun cancelTransfer() {
        _state.value = _state.value.copy(transferConfirmExistingCount = null)
    }

    /**
     * Onay sonrası aktarımı yürütür. Hedefteki mevcut kayıtların üzerine yazılır.
     */
    fun confirmTransferToYeniKayit() {
        _state.value = _state.value.copy(transferConfirmExistingCount = null)
        performTransferToYeniKayit(overwrite = true)
    }

    private fun performTransferToYeniKayit(overwrite: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val kayitlar = _state.value.items
                val mapped = kayitlar.map { it.toItemEntity() }
                withContext(Dispatchers.IO) {
                    itemRepository.insertItems(mapped, overwrite)
                }
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = false,
                    message = "✅ ${mapped.size} kayıt Yeni Kayıt Formu'na aktarıldı"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = true,
                    message = "Aktarım hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Excel Aktar (içe aktarma): dış Excel dosyasından satırları okuyup toplu kayıt ekler.
     */
    fun importFromExcel(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val result = withContext(Dispatchers.IO) {
                    ExcelImporter.importSayimFromExcel(context, uri)
                }
                if (result.items.isEmpty()) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = true,
                        message = "Hiç kayıt okunamadı" +
                            if (result.errors.isNotEmpty()) "\n${result.errors.take(5).joinToString("\n")}" else ""
                    )
                    return@launch
                }
                withContext(Dispatchers.IO) { repository.insertAll(result.items) }
                val msg = buildString {
                    append("✅ ${result.items.size} kayıt içe aktarıldı")
                    if (result.errors.isNotEmpty()) {
                        append("\n\n⚠️ ${result.errors.size} satırda hata")
                    }
                }
                _state.value = _state.value.copy(isBusy = false, isError = false, message = msg)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = true,
                    message = "İçe aktarma hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Excel'e Al (dışa aktarma): mevcut sayım kayıtlarını Excel'e aktarır.
     */
    fun exportToExcel(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val list = repository.allKayitlar.first()
                if (list.isEmpty()) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = true,
                        message = "Dışa aktarılacak kayıt bulunamadı"
                    )
                    return@launch
                }
                val intent = ExcelExporter.exportSayimAndGetIntent(context, list)
                if (intent != null) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = false,
                        message = "✅ ${list.size} kayıt dışa aktarıldı"
                    )
                    onShareIntent(intent)
                } else {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = true,
                        message = "Dosya oluşturulamadı"
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isBusy = false,
                    isError = true,
                    message = "Dışa aktarma hatası: ${e.message}"
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null, isError = false)
    }

    private fun ItemEntity.toSayimKayit(): SayimKayitEntity = SayimKayitEntity(
        barkod = if (barkod > 0) barkod.toString() else "",
        kategori = kategori,
        urunAdi = urunAdi,
        marka = marka,
        model = model,
        seriNo = seriNo,
        lokasyonBarkodu = lokasyonNo,
        zimmet = zimmet ?: "",
        sayimNotu = sayimNotu ?: "",
        resimDosyaYolu = resimDosyaYolu
    )

    private fun SayimKayitEntity.toItemEntity(): ItemEntity = ItemEntity(
        id = 0,
        kategori = kategori,
        urunAdi = urunAdi,
        marka = marka,
        model = model,
        seriNo = seriNo,
        barkod = barkod.filter { it.isDigit() }.toLongOrNull() ?: 0L,
        adet = 1,
        lokasyonNo = lokasyonBarkodu,
        sayimNotu = sayimNotu.ifBlank { null },
        aciklama = null,
        zimmet = zimmet.ifBlank { null },
        resimDosyaYolu = resimDosyaYolu
    )
}

class SayimViewModelFactory(
    private val repository: SayimRepository,
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SayimViewModel::class.java)) {
            return SayimViewModel(repository, itemRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
