package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.entity.CatalogItemEntity
import com.dosayim.app.data.local.SecureSettingsStore
import com.dosayim.app.data.remote.DeviceInfo
import com.dosayim.app.data.remote.GeminiDeviceRecognizer
import com.dosayim.app.data.remote.RecognitionResult
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.utils.ImageUtils
import com.dosayim.app.utils.NetworkUtils
import kotlinx.coroutines.Dispatchers
import com.dosayim.app.data.entity.*
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ItemFormState(
    val id: Int = 0,
    val kategori: String = "",
    val urunAdi: String = "",
    val marka: String = "",
    val model: String = "",
    val seriNo: String = "",
    val barkod: Long = 0L,
    val adet: Int = 1,
    val lokasyonNo: String = "",
    val sayimNotu: String = "",
    val aciklama: String = "",
    val zimmet: String = "",
    val resimDosyaYolu: String = "",
    val tempImagePath: String = "", // Geçici resim yolu
    val kayitTarihi: Long = System.currentTimeMillis(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSaved: Boolean = false,
    val isDirty: Boolean = false,
    val isDuplicateBarcode: Boolean = false,
    val isSerialChecking: Boolean = true,
    val existingItem: ItemEntity? = null,
    val customerMatches: List<CustomerDataEntity> = emptyList(),
    val sourceCustomer: CustomerDataEntity? = null,
    val acceptedKey: String = ""
) {
    val isDuplicateSerial get() = existingItem != null
    val decisionRequired get() = isDuplicateSerial || customerMatches.isNotEmpty()
    val canSave get() = isDirty && !isLoading && !isSerialChecking && !decisionRequired &&
        !isDuplicateBarcode && urunAdi.isNotBlank() && barkod > 0 && adet > 0 && lokasyonNo.isNotBlank()

    fun checked(index: PlateIndex?): ItemFormState {
        val key = seriNo.codeKey()
        return copy(
            isSerialChecking = index == null,
            existingItem = index?.inventoryMatch(key, id),
            customerMatches = if (key == acceptedKey) emptyList() else index?.customers(key).orEmpty(),
            isDuplicateBarcode = index?.barcodeUsed(barkod, id) == true
        )
    }

    companion object {
        fun fromCustomer(row: CustomerDataEntity): ItemFormState {
            val source = row.capitalized()
            // The customer barcode identifies the plate. The inventory tag is scanned separately.
            return ItemFormState(
                seriNo = source.barkod.ifBlank { source.seriNo },
                sourceCustomer = source
            ).fillFrom(source)
        }
    }

    fun fillFrom(row: CustomerDataEntity): ItemFormState {
        val source = row.capitalized()
        return copy(
            kategori = source.kategori.ifBlank { kategori }, urunAdi = source.urunAdi.ifBlank { urunAdi },
            marka = source.marka.ifBlank { marka }, model = source.model.ifBlank { model },
            adet = source.adet.takeIf { it > 0 } ?: adet, lokasyonNo = source.lokasyonNo.ifBlank { lokasyonNo },
            zimmet = source.zimmet.ifBlank { zimmet }, customerMatches = emptyList(),
            acceptedKey = seriNo.codeKey(), isDirty = true, isSaved = false
        )
    }
}

/**
 * Yapay zeka (Gemini) cihaz tanımlama durumu.
 */
data class AiRecognitionState(
    val isAnalyzing: Boolean = false,
    val result: DeviceInfo? = null, // Başarılı tespit → onay penceresi gösterilir
    val message: String? = null,    // Bilgi/uyarı/hata mesajı
    val isError: Boolean = false,
    val progressMessage: String = "Cihaz analiz ediliyor..."
)

class ItemFormViewModel(
    private val itemRepository: ItemRepository,
    private val context: Context,
    private val customerDataRepository: CustomerDataRepository? = null,
    customerId: Int = -1
) : ViewModel() {

    private val _formState = MutableStateFlow(ItemFormState(isLoading = customerId > 0))
    val formState: StateFlow<ItemFormState> = _formState.asStateFlow()

    // ---- Yapay Zeka (Gemini) cihaz tanımlama durumu ----
    private val secureSettings by lazy { SecureSettingsStore(context) }
    private val deviceRecognizer by lazy { GeminiDeviceRecognizer() }

    private val _aiState = MutableStateFlow(AiRecognitionState())
    val aiState: StateFlow<AiRecognitionState> = _aiState.asStateFlow()

    private var index: PlateIndex? = null

    init {
        // Load once per navigation entry. Recomposition and rotation must not reset edits.
        if (customerId > 0) viewModelScope.launch {
            try {
                val row = customerDataRepository?.getCustomerById(customerId)
                _formState.value = if (row == null) ItemFormState(errorMessage = "MÜŞTERİ KAYDI BULUNAMADI").checked(index)
                    else ItemFormState.fromCustomer(row).checked(index)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _formState.value = ItemFormState(errorMessage = "MÜŞTERİ KAYDI AÇILAMADI").checked(index)
            }
        }
        viewModelScope.launch {
            try {
                combine(itemRepository.allItems, customerDataRepository?.allCustomers ?: flowOf(emptyList())) {
                    items, customers -> PlateIndex(items, customers)
                }.flowOn(Dispatchers.Default).collect {
                    index = it
                    _formState.value = _formState.value.checked(it)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                index = null
                _formState.value = _formState.value.checked(null).copy(errorMessage = "Kayıtlar okunamadı.")
            }
        }
    }

    private fun edit(change: ItemFormState.() -> ItemFormState) {
        val current = _formState.value
        if (current.isLoading) return
        _formState.value = current.change().copy(isDirty = true, isSaved = false, errorMessage = null).checked(index)
    }

    fun onKategoriChanged(value: String) = edit { copy(kategori = value.caps()) }
    fun onUrunAdiChanged(value: String) = edit { copy(urunAdi = value.caps()) }
    fun onMarkaChanged(value: String) = edit { copy(marka = value.caps()) }
    fun onModelChanged(value: String) = edit { copy(model = value.caps()) }
    fun onSeriNoChanged(value: String) = edit {
        val samePlate = value.codeKey() == acceptedKey
        copy(seriNo = value.caps(), acceptedKey = if (samePlate) acceptedKey else "",
            sourceCustomer = sourceCustomer.takeIf { samePlate })
    }
    fun onBarkodChanged(value: String) {
        val number = if (value.isEmpty()) 0L else value.toLongOrNull() ?: return
        if (number >= 0) edit { copy(barkod = number) }
    }
    fun onAdetChanged(value: Int) = edit { copy(adet = value) }
    fun onLokasyonNoChanged(value: String) = edit { copy(lokasyonNo = value.caps()) }
    fun onSayimNotuChanged(value: String) = edit { copy(sayimNotu = value.caps()) }
    fun onZimmetChanged(value: String) = edit { copy(zimmet = value.caps()) }
    fun onAciklamaChanged(value: String) = edit { copy(aciklama = value.caps()) }

    fun fetchMatch(customer: CustomerDataEntity? = null) {
        val state = _formState.value
        if (state.isLoading) return
        state.existingItem?.let { loadItem(it.id); return }
        val chosen = customer ?: state.customerMatches.singleOrNull() ?: return
        if (chosen in state.customerMatches) edit { fillFrom(chosen) }
    }

    fun clearColumns() {
        if (!_formState.value.isLoading) _formState.value = ItemFormState().checked(index)
    }

    // ---- Yapay Zeka (Gemini) cihaz tanımlama ----

    /**
     * AI için çekilen geçici yüksek-çözünürlüklü fotoğrafı Gemini'ye gönderir.
     *
     * Görsel yalnızca analiz için kullanılır; işlem sonunda geçici dosya SİLİNİR
     * ve diske kaydedilmez (thumbnail akışı etkilenmez).
     */
    fun identifyDevice(tempImagePath: String) {
        // Çevrimdışı kontrolü — sayım akışını kesmeden uyar
        if (!NetworkUtils.isOnline(context)) {
            _aiState.value = AiRecognitionState(
                message = "Cihaz tanımlama özelliği için internet bağlantısı gereklidir",
                isError = true
            )
            File(tempImagePath).takeIf { it.exists() }?.delete()
            return
        }

        val apiKey = secureSettings.geminiApiKey
        if (apiKey.isBlank()) {
            _aiState.value = AiRecognitionState(
                message = "Lütfen Ayarlar'dan Gemini API anahtarınızı girin",
                isError = true
            )
            File(tempImagePath).takeIf { it.exists() }?.delete()
            return
        }

        val model = secureSettings.geminiModel
        _aiState.value = AiRecognitionState(isAnalyzing = true)

        viewModelScope.launch {
            val result = try {
                val bytes = withContext(Dispatchers.IO) {
                    ImageUtils.encodeForAi(tempImagePath)
                }
                if (bytes == null) {
                    RecognitionResult.Error("Fotoğraf okunamadı")
                } else {
                    deviceRecognizer.recognize(bytes, apiKey, model) { attempt, maxRetries ->
                        _aiState.value = AiRecognitionState(
                            isAnalyzing = true,
                            progressMessage = "Sunucu yoğun, yeniden deneniyor ($attempt/$maxRetries)..."
                        )
                    }
                }
            } catch (e: Exception) {
                RecognitionResult.Error("İşlem hatası: ${e.message ?: "bilinmeyen"}")
            } finally {
                // Geçici AI fotoğrafını her durumda sil
                withContext(Dispatchers.IO) {
                    File(tempImagePath).takeIf { it.exists() }?.delete()
                }
            }

            _aiState.value = when (result) {
                is RecognitionResult.Success -> AiRecognitionState(result = result.info)
                is RecognitionResult.NotRecognized -> AiRecognitionState(
                    message = "Görselden cihaz modeli net tespit edilemedi, lütfen farklı " +
                        "açıdan veya marka etiketini yakından çekerek tekrar deneyin",
                    isError = true
                )
                is RecognitionResult.Error -> AiRecognitionState(
                    message = result.message,
                    isError = true
                )
            }
        }
    }

    /**
     * Tespit edilen cihaz bilgisini forma uygular.
     * @param overwrite true ise dolu alanların da üzerine yazılır; false ise yalnızca boş alanlar doldurulur.
     */
    fun applyRecognition(overwrite: Boolean) {
        val info = _aiState.value.result ?: return
        val s = _formState.value
        edit { copy(
            kategori = pickValue(s.kategori, info.kategori, overwrite),
            urunAdi = pickValue(s.urunAdi, info.urunAdi, overwrite),
            marka = pickValue(s.marka, info.marka, overwrite),
            model = pickValue(s.model, info.model, overwrite)
        ) }
        _aiState.value = AiRecognitionState()
    }

    /**
     * AI durumunu (hata/sonuç/mesaj) temizler.
     */
    fun clearAiState() {
        _aiState.value = AiRecognitionState()
    }

    private fun pickValue(current: String, detected: String, overwrite: Boolean): String {
        if (detected.isBlank()) return current
        return when {
            overwrite -> detected.caps()
            current.isBlank() -> detected.caps()
            else -> current
        }
    }

    fun onPhotoCaptured(tempImagePath: String) = edit { copy(tempImagePath = tempImagePath) }

    fun saveItem() {
        val draft = _formState.value.checked(index)
        if (!draft.canSave) return
        _formState.value = draft.copy(isLoading = true, errorMessage = null)
        viewModelScope.launch {
            try {
                val image = if (draft.tempImagePath.isBlank()) draft.resimDosyaYolu else withContext(Dispatchers.IO) {
                    ImageUtils.saveImageWithBarcode(context, draft.tempImagePath, draft.barkod.toString(),
                        java.util.UUID.randomUUID().toString()) ?: error("Fotoğraf kaydedilemedi.")
                }
                val row = ItemEntity(
                    id = draft.id, kategori = draft.kategori, urunAdi = draft.urunAdi.trim(),
                    marka = draft.marka, model = draft.model, seriNo = draft.seriNo.trim(),
                    barkod = draft.barkod, adet = draft.adet, lokasyonNo = draft.lokasyonNo.trim(),
                    sayimNotu = draft.sayimNotu.ifBlank { null }, aciklama = draft.aciklama.ifBlank { null },
                    zimmet = draft.zimmet.ifBlank { null }, resimDosyaYolu = image, kayitTarihi = draft.kayitTarihi
                )
                val staged = draft.copy(resimDosyaYolu = image, tempImagePath = "")
                _formState.value = staged.copy(isLoading = true)
                val id = if (row.id == 0) itemRepository.insertItem(row).toInt() else {
                    itemRepository.updateItem(row)
                    row.id
                }
                _formState.value = staged.copy(id = id, isSaved = true, isDirty = false,
                    acceptedKey = row.seriNo.codeKey()).checked(index)
            } catch (e: Exception) {
                _formState.value = _formState.value.copy(isLoading = false,
                    errorMessage = "Kayıt hatası: ${e.message}").checked(index)
            }
        }
    }

    /**
     * Mevcut bir kaydı yükler (düzenleme için)
     */
    fun loadItem(itemId: Int) {
        viewModelScope.launch {
            _formState.value = _formState.value.copy(isLoading = true)
            try {
                val item = itemRepository.getItemById(itemId)
                if (item != null) {
                    _formState.value = ItemFormState(
                        id = item.id,
                        kategori = item.kategori,
                        urunAdi = item.urunAdi,
                        marka = item.marka,
                        model = item.model,
                        seriNo = item.seriNo,
                        acceptedKey = item.seriNo.codeKey(),
                        barkod = item.barkod,
                        adet = item.adet,
                        lokasyonNo = item.lokasyonNo,
                        sayimNotu = item.sayimNotu ?: "",
                        aciklama = item.aciklama ?: "",
                        zimmet = item.zimmet ?: "",
                        resimDosyaYolu = item.resimDosyaYolu,
                        kayitTarihi = item.kayitTarihi,
                        isLoading = false
                    ).checked(index)
                } else error("Kayıt bulunamadı")
            } catch (e: Exception) {
                _formState.value = _formState.value.copy(
                    isLoading = false,
                    errorMessage = "Yükleme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Resmi siler
     */
    fun deleteImage() = edit { copy(resimDosyaYolu = "", tempImagePath = "") }

    /**
     * Mevcut kaydı siler
     */
    fun deleteItem(onDeleted: () -> Unit) {
        val currentState = _formState.value

        if (currentState.id == 0) {
            // Yeni kayıt, silmeye gerek yok
            return
        }

        viewModelScope.launch {
            _formState.value = currentState.copy(isLoading = true, errorMessage = null)

            try {
                // Resim varsa sil
                if (currentState.resimDosyaYolu.isNotEmpty()) {
                    ImageUtils.deleteImage(currentState.resimDosyaYolu)
                }

                // Kaydı veritabanından sil
                val item = ItemEntity(
                    id = currentState.id,
                    kategori = currentState.kategori,
                    urunAdi = currentState.urunAdi,
                    marka = currentState.marka,
                    model = currentState.model,
                    seriNo = currentState.seriNo,
                    barkod = currentState.barkod,
                    adet = currentState.adet,
                    lokasyonNo = currentState.lokasyonNo,
                    sayimNotu = currentState.sayimNotu.ifBlank { null },
                    aciklama = currentState.aciklama.ifBlank { null },
                    resimDosyaYolu = currentState.resimDosyaYolu,
                    kayitTarihi = currentState.kayitTarihi
                )

                itemRepository.deleteItem(item)

                // Formu sıfırla ve callback çağır
                resetForm()
                onDeleted()

            } catch (e: Exception) {
                _formState.value = currentState.copy(
                    isLoading = false,
                    errorMessage = "Silme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Formu sıfırlar (yeni kayıt için)
     * Mevcut barkod varsa 1 artırarak yeni kayıt açar
     * Lokasyon kullanıcı değiştirene kadar korunur
     */
    fun resetForm() {
        val currentState = _formState.value

        // Geçici dosyaları temizle
        if (currentState.tempImagePath.isNotEmpty()) {
            ImageUtils.deleteImage(currentState.tempImagePath)
        }

        // Mevcut barkod varsa 1 artır
        val newBarkod = if (currentState.barkod > 0) {
            currentState.barkod + 1
        } else {
            0L
        }

        // Lokasyonu koru - kullanıcı değiştirene kadar aynı kalsın
        _formState.value = ItemFormState(
            barkod = newBarkod,
            lokasyonNo = currentState.lokasyonNo
        ).checked(index)
    }

    /**
     * Mevcut kaydı çoğaltır (1 adet)
     * Barkod +1 artırılır
     * Resim kopyalanır
     */
    fun duplicateItem() {
        val currentState = _formState.value

        // Minimum validasyon
        if (currentState.isDirty || currentState.isLoading || currentState.id == 0 ||
            currentState.urunAdi.isBlank() || currentState.barkod <= 0 || currentState.lokasyonNo.isBlank()) {
            _formState.value = currentState.copy(
                errorMessage = "Çoğaltmak için zorunlu alanları doldurun (Ürün Adı, Barkod, Lokasyon No)"
            )
            return
        }

        viewModelScope.launch {
            _formState.value = currentState.copy(isLoading = true, errorMessage = null)

            try {
                // Yeni barkod: kopyalanan ürünün barkodu değil, mevcut en büyük barkod + 1
                val newBarkod = itemRepository.getMaxBarkod() + 1

                // Lokasyon kuralı: kopyalanan ürün en son (en büyük) barkodla aynı lokasyonda ise
                // lokasyon aynı kalır; farklı lokasyonda ise en son barkodun lokasyonu alınır.
                val maxBarkodLokasyon = itemRepository.getLokasyonByMaxBarkod()
                val targetLokasyon = if (currentState.lokasyonNo == maxBarkodLokasyon) {
                    currentState.lokasyonNo
                } else {
                    maxBarkodLokasyon.ifBlank { currentState.lokasyonNo }
                }

                // Mükerrer barkod kontrolu
                val allItems = itemRepository.allItems.first()
                val isDuplicate = allItems.any { it.barkod == newBarkod }

                if (isDuplicate) {
                    _formState.value = currentState.copy(
                        isLoading = false,
                        errorMessage = "⚠️ Barkod $newBarkod zaten kayıtlı! Lütfen kontrol edin."
                    )
                    return@launch
                }

                // Resim varsa kopyala - yeni barkod numarası ile isimlendirilir ({barkod}.jpg)
                var newImagePath = ""
                if (currentState.resimDosyaYolu.isNotBlank()) {
                    newImagePath = ImageUtils.copyImage(
                        context,
                        currentState.resimDosyaYolu,
                        newBarkod.toString()
                    ) ?: ""
                }

                // Yeni kayıt oluştur
                val newItem = ItemEntity(
                    id = 0,
                    kategori = currentState.kategori,
                    urunAdi = currentState.urunAdi,
                    marka = currentState.marka,
                    model = currentState.model,
                    seriNo = "",
                    barkod = newBarkod,
                    adet = 1,
                    lokasyonNo = targetLokasyon,
                    sayimNotu = currentState.sayimNotu.ifBlank { null },
                    aciklama = currentState.aciklama.ifBlank { null },
                    zimmet = currentState.zimmet.ifBlank { null },
                    resimDosyaYolu = newImagePath,
                    kayitTarihi = System.currentTimeMillis()
                )

                val newId = itemRepository.insertItem(newItem)

                // Yeni oluşturulan kaydı yükle
                val newlyCreatedItem = itemRepository.getItemById(newId.toInt())
                if (newlyCreatedItem != null) {
                    _formState.value = ItemFormState(
                        id = newlyCreatedItem.id,
                        kategori = newlyCreatedItem.kategori,
                        urunAdi = newlyCreatedItem.urunAdi,
                        marka = newlyCreatedItem.marka,
                        model = newlyCreatedItem.model,
                        seriNo = "",
                        barkod = newlyCreatedItem.barkod,
                        adet = newlyCreatedItem.adet,
                        lokasyonNo = newlyCreatedItem.lokasyonNo,
                        sayimNotu = newlyCreatedItem.sayimNotu ?: "",
                        aciklama = newlyCreatedItem.aciklama ?: "",
                        zimmet = newlyCreatedItem.zimmet ?: "",
                        resimDosyaYolu = newlyCreatedItem.resimDosyaYolu,
                        kayitTarihi = newlyCreatedItem.kayitTarihi,
                        isLoading = false,
                        errorMessage = "✓ 1 kayıt çoğaltıldı"
                    )
                } else {
                    _formState.value = currentState.copy(
                        isLoading = false,
                        errorMessage = "✓ 1 kayıt çoğaltıldı"
                    )
                }

            } catch (e: Exception) {
                _formState.value = currentState.copy(
                    isLoading = false,
                    errorMessage = "Çoğaltma hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * TOPLU ÇOĞALTMA - N adet kayıt oluşturur, barkodları otomatik artırır
     * Her kayıt kaynak kaydın kopyası olur (barkod hariç)
     *
     * @param count Kaç adet kayıt oluşturulacak
     */
    fun bulkDuplicateItem(count: Int) {
        val currentState = _formState.value
        if (currentState.isLoading || currentState.isDirty || currentState.id == 0) return
        // Validasyon
        if (currentState.urunAdi.isBlank() || currentState.barkod == 0L || currentState.lokasyonNo.isBlank()) {
            _formState.value = currentState.copy(
                errorMessage = "Toplu çoğaltma için zorunlu alanları doldurun (Ürün Adı, Barkod, Lokasyon No)",
            )
            return
        }

        if (count <= 0) {
            _formState.value = currentState.copy(
                errorMessage = "Adet 1 veya daha fazla olmalıdır"
            )
            return
        }

        if (count > 1000) {
            _formState.value = currentState.copy(
                errorMessage = "Maksimum 1000 adet çoğaltma yapılabilir"
            )
            return
        }

        viewModelScope.launch {
            _formState.value = currentState.copy(isLoading = true, errorMessage = null)

            try {
                val batch = mutableListOf<ItemEntity>()

                // Barkodlar kopyalanan üründen değil, mevcut en büyük barkoddan devam eder.
                val currentBarkod = itemRepository.getMaxBarkod()

                // Lokasyon kuralı: kopyalanan ürün en son (en büyük) barkodla aynı lokasyonda ise
                // lokasyon aynı kalır; farklı lokasyonda ise en son barkodun lokasyonu alınır.
                val maxBarkodLokasyon = itemRepository.getLokasyonByMaxBarkod()
                val targetLokasyon = if (currentState.lokasyonNo == maxBarkodLokasyon) {
                    currentState.lokasyonNo
                } else {
                    maxBarkodLokasyon.ifBlank { currentState.lokasyonNo }
                }

                // Belirtilen adette kayıt oluştur (kontrol yok, basitçe +1, +2, +3...)
                for (i in 1..count) {
                    // Yeni barkod oluştur
                    val newBarkod = currentBarkod + i

                    // Resim varsa kopyala - yeni barkod numarası ile isimlendirilir ({barkod}.jpg)
                    var newImagePath = ""
                    if (currentState.resimDosyaYolu.isNotBlank()) {
                        newImagePath = ImageUtils.copyImage(
                            context,
                            currentState.resimDosyaYolu,
                            newBarkod.toString()
                        ) ?: ""
                    }

                    // Yeni kayıt oluştur (kaynak kaydın kopyası)
                    val newItem = ItemEntity(
                        id = 0, // Yeni kayıt
                        kategori = currentState.kategori,
                        urunAdi = currentState.urunAdi,
                        marka = currentState.marka,
                        model = currentState.model,
                        seriNo = "",
                        barkod = newBarkod,
                        adet = 1, // Her kayıt 1 adet
                        lokasyonNo = targetLokasyon,
                        sayimNotu = currentState.sayimNotu.ifBlank { null },
                        aciklama = currentState.aciklama.ifBlank { null },
                        zimmet = currentState.zimmet.ifBlank { null },
                        resimDosyaYolu = newImagePath,
                        kayitTarihi = System.currentTimeMillis()
                    )

                    batch.add(newItem)
                }

                itemRepository.insertItems(batch)
                if (batch.isNotEmpty()) {
                    val lastItem = itemRepository.getItemByBarkod(batch.last().barkod)
                    if (lastItem != null) {
                        _formState.value = ItemFormState(
                            id = lastItem.id,
                            kategori = lastItem.kategori,
                            urunAdi = lastItem.urunAdi,
                            marka = lastItem.marka,
                            model = lastItem.model,
                            seriNo = lastItem.seriNo,
                            barkod = lastItem.barkod,
                            adet = lastItem.adet,
                            lokasyonNo = lastItem.lokasyonNo,
                            sayimNotu = lastItem.sayimNotu ?: "",
                            aciklama = lastItem.aciklama ?: "",
                            zimmet = lastItem.zimmet ?: "",
                            resimDosyaYolu = lastItem.resimDosyaYolu,
                            kayitTarihi = lastItem.kayitTarihi,
                            isLoading = false,
                            errorMessage = "✓ $count adet kayıt başarıyla oluşturuldu!",
                        )
                    } else {
                        _formState.value = currentState.copy(
                            isLoading = false,
                            errorMessage = "✓ $count adet kayıt başarıyla oluşturuldu!",
                        )
                    }
                } else {
                    _formState.value = currentState.copy(
                        isLoading = false,
                        errorMessage = "Çoğaltma işlemi tamamlandı",
                    )
                }

            } catch (e: Exception) {
                _formState.value = currentState.copy(
                    isLoading = false,
                    errorMessage = "Toplu çoğaltma hatası: ${e.message}",
                )
            }
        }
    }

    /**
     * Barkod veya seri no'yu +1 artırır
     * Sonunda sayı varsa artırır, yoksa -1, -2 ekler
     */
    private fun incrementCode(code: String): String {
        if (code.isBlank()) return code

        // Sondaki sayıları bul
        val regex = Regex("(.*?)(\\d+)$")
        val matchResult = regex.find(code)

        return if (matchResult != null) {
            // Sonunda sayı var, artır
            val prefix = matchResult.groupValues[1]
            val number = matchResult.groupValues[2].toLongOrNull() ?: 0
            val incrementedNumber = number + 1
            // Sıfır padding'i koru
            val paddedNumber = incrementedNumber.toString().padStart(matchResult.groupValues[2].length, '0')
            "$prefix$paddedNumber"
        } else {
            // Sonunda sayı yok, -1 ekle
            "$code-1"
        }
    }

    /**
     * Önceki kaydı yükler (ID'ye göre)
     */
    fun loadPreviousItem() {
        val currentId = _formState.value.id
        if (currentId <= 1) return // İlk kayıttaysak daha öncesi yok

        viewModelScope.launch {
            try {
                // Önceki ID'yi bul (mevcut ID'den küçük en büyük ID)
                val items = itemRepository.allItems.first()
                val previousItem = items.filter { it.id < currentId }
                    .maxByOrNull { it.id }

                previousItem?.let { loadItem(it.id) }
            } catch (e: Exception) {
                _formState.value = _formState.value.copy(
                    errorMessage = "Önceki kayıt yüklenemedi: ${e.message}"
                )
            }
        }
    }

    /**
     * Sonraki kaydı yükler (ID'ye göre)
     */
    fun loadNextItem() {
        val currentId = _formState.value.id

        viewModelScope.launch {
            try {
                // Sonraki ID'yi bul (mevcut ID'den büyük en küçük ID)
                val items = itemRepository.allItems.first()
                val nextItem = items.filter { it.id > currentId }
                    .minByOrNull { it.id }

                nextItem?.let { loadItem(it.id) }
            } catch (e: Exception) {
                _formState.value = _formState.value.copy(
                    errorMessage = "Sonraki kayıt yüklenemedi: ${e.message}"
                )
            }
        }
    }

    fun applyCatalogItem(catalog: CatalogItemEntity) {
        viewModelScope.launch {
            val code = itemRepository.getMaxBarkod() + 1
            val location = itemRepository.getLastLokasyonNo()
            if (_formState.value.isDirty) return@launch
            _formState.value = ItemFormState(
                kategori = catalog.kategori.caps(), urunAdi = catalog.urunAdi.caps(),
                marka = catalog.marka.caps(), model = catalog.model.caps(),
                seriNo = catalog.seriNo.caps(), barkod = code, lokasyonNo = location.caps(),
                sayimNotu = catalog.sayimNotu.orEmpty().caps(), isDirty = true,
                resimDosyaYolu = if (catalog.resimDosyaYolu.isBlank()) "" else
                    ImageUtils.copyImage(context, catalog.resimDosyaYolu, code.toString(), java.util.UUID.randomUUID().toString()).orEmpty()
            ).checked(index)
        }
    }

    fun clearError() {
        _formState.value = _formState.value.copy(errorMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        // Geçici dosyaları temizle
        ImageUtils.cleanupTempFiles(context)
    }
}
