package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.CatalogItemEntity
import com.dosayim.app.data.repository.CatalogRepository
import com.dosayim.app.utils.ImageUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogState(
    val items: List<CatalogItemEntity> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class CatalogViewModel(
    private val catalogRepository: CatalogRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogState())
    val state: StateFlow<CatalogState> = _state.asStateFlow()

    init {
        loadCatalog()
    }

    private fun loadCatalog() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                catalogRepository.allCatalogItems.collect { items ->
                    _state.value = _state.value.copy(
                        items = items,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Katalog yüklenemedi: ${e.message}"
                )
            }
        }
    }

    /**
     * Yeni katalog/numune kaydı ekler.
     * Çekilen geçici fotoğraf kalıcı olarak kaydedilir.
     */
    fun addCatalogItem(
        kategori: String,
        urunAdi: String,
        marka: String,
        model: String,
        seriNo: String,
        sayimNotu: String,
        tempImagePath: String,
        onSaved: () -> Unit = {}
    ) {
        if (urunAdi.isBlank()) {
            _state.value = _state.value.copy(errorMessage = "Ürün adı zorunludur")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isSaving = true, errorMessage = null)
            try {
                val imagePath = if (tempImagePath.isNotBlank()) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        ImageUtils.saveCatalogImage(context, tempImagePath)
                    } ?: error("FOTOĞRAF KAYDEDİLEMEDİ")
                } else {
                    ""
                }

                catalogRepository.insertCatalogItem(
                    CatalogItemEntity(
                        kategori = kategori.trim(),
                        urunAdi = urunAdi.trim(),
                        marka = marka.trim(),
                        model = model.trim(),
                        seriNo = seriNo.trim(),
                        sayimNotu = sayimNotu.trim(),
                        resimDosyaYolu = imagePath
                    )
                )

                _state.value = _state.value.copy(
                    isSaving = false,
                    successMessage = "✓ Katalog kaydı eklendi"
                )
                onSaved()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isSaving = false,
                    errorMessage = "Kayıt hatası: ${e.message}"
                )
            }
        }
    }

    fun deleteCatalogItem(item: CatalogItemEntity) {
        viewModelScope.launch {
            try {
                if (item.resimDosyaYolu.isNotBlank()) {
                    ImageUtils.deleteImage(item.resimDosyaYolu)
                }
                catalogRepository.deleteCatalogItem(item)
                _state.value = _state.value.copy(successMessage = "✓ Katalog kaydı silindi")
            } catch (e: Exception) {
                _state.value = _state.value.copy(errorMessage = "Silme hatası: ${e.message}")
            }
        }
    }

    fun clearMessages() {
        _state.value = _state.value.copy(errorMessage = null, successMessage = null)
    }
}

class CatalogViewModelFactory(
    private val catalogRepository: CatalogRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CatalogViewModel::class.java)) {
            return CatalogViewModel(catalogRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
