package com.dosayim.app.ui.viewmodel

import android.content.Context
import com.dosayim.app.data.entity.matchingFields
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.repository.ItemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SearchCriteria(
    val genelArama: String = "",
    val urunAdi: String = "",
    val marka: String = "",
    val model: String = "",
    val seriNo: String = "",
    val lokasyonNo: String = "",
    val ilkBarkod: Long = 0L,
    val sonBarkod: Long = 0L
)

enum class SortField {
    KATEGORI, URUN_ADI, MARKA, MODEL, SERI_NO, BARKOD, LOKASYON_NO
}

enum class SortOrder {
    ASCENDING, DESCENDING
}

data class BulkManagementState(
    val allItems: List<ItemEntity> = emptyList(),
    val filteredItems: List<ItemEntity> = emptyList(),
    val currentPage: Int = 0,
    val itemsPerPage: Int = 10,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val searchCriteria: SearchCriteria = SearchCriteria(),
    val isFiltered: Boolean = false,
    val sortField: SortField? = null,
    val sortOrder: SortOrder = SortOrder.ASCENDING
)

class BulkManagementViewModel(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(BulkManagementState())
    val state: StateFlow<BulkManagementState> = _state.asStateFlow()

    init {
        loadAllItems()
    }

    /**
     * Tüm kayıtları yükle.
     * Aktif bir filtre varsa, veritabanı güncellendiğinde filtre yeniden uygulanır.
     */
    private fun loadAllItems() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                itemRepository.allItems.collect { items ->
                    val current = _state.value
                    val filtered = if (current.isFiltered) {
                        applyFilter(items, current.searchCriteria)
                    } else {
                        items
                    }
                    _state.value = current.copy(
                        allItems = items,
                        filteredItems = filtered,
                        currentPage = current.currentPage.coerceAtMost((filtered.size - 1).coerceAtLeast(0) / current.itemsPerPage),
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Yükleme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Bir kaydın arama kriterlerine uyup uymadığını kontrol eder (AND mantığı).
     */
    private fun matchesCriteria(item: ItemEntity, criteria: SearchCriteria): Boolean {
        val matchesGenelArama = criteria.genelArama.isBlank() ||
            item.matchingFields(criteria.genelArama).isNotEmpty()
        val matchesUrunAdi = criteria.urunAdi.isBlank() ||
            item.urunAdi.contains(criteria.urunAdi, ignoreCase = true)
        val matchesMarka = criteria.marka.isBlank() ||
            item.marka.contains(criteria.marka, ignoreCase = true)
        val matchesModel = criteria.model.isBlank() ||
            item.model.contains(criteria.model, ignoreCase = true)
        val matchesSeriNo = criteria.seriNo.isBlank() ||
            item.seriNo.contains(criteria.seriNo, ignoreCase = true)
        val matchesLokasyon = criteria.lokasyonNo.isBlank() ||
            item.lokasyonNo.contains(criteria.lokasyonNo, ignoreCase = true)

        val matchesBarkodRange = if (criteria.ilkBarkod > 0 || criteria.sonBarkod > 0) {
            val ilk = if (criteria.ilkBarkod > 0) criteria.ilkBarkod else Long.MIN_VALUE
            val son = if (criteria.sonBarkod > 0) criteria.sonBarkod else Long.MAX_VALUE
            item.barkod in ilk..son
        } else {
            true
        }

        return matchesGenelArama && matchesUrunAdi && matchesMarka && matchesModel && matchesSeriNo &&
            matchesLokasyon && matchesBarkodRange
    }

    private fun applyFilter(items: List<ItemEntity>, criteria: SearchCriteria): List<ItemEntity> {
        return items.filter { matchesCriteria(it, criteria) }
    }

    /**
     * Kriterlerde en az bir filtre dolu mu?
     */
    private fun hasAnyCriteria(criteria: SearchCriteria): Boolean {
        return criteria.genelArama.isNotBlank() ||
            criteria.urunAdi.isNotBlank() ||
            criteria.marka.isNotBlank() ||
            criteria.model.isNotBlank() ||
            criteria.seriNo.isNotBlank() ||
            criteria.lokasyonNo.isNotBlank() ||
            criteria.ilkBarkod > 0 ||
            criteria.sonBarkod > 0
    }

    /**
     * Detaylı arama yap
     */
    fun search(criteria: SearchCriteria) {
        viewModelScope.launch {
            val filtered = hasAnyCriteria(criteria)
            _state.value = _state.value.copy(
                isLoading = true,
                searchCriteria = criteria,
                isFiltered = filtered,
                currentPage = 0
            )

            try {
                val results = applyFilter(_state.value.allItems, criteria)

                _state.value = _state.value.copy(
                    filteredItems = results,
                    isFiltered = filtered,
                    isLoading = false,
                    successMessage = null
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Arama hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Aramayı sıfırla - tüm kayıtları göster
     */
    fun clearSearch() {
        _state.value = _state.value.copy(
            filteredItems = _state.value.allItems,
            searchCriteria = SearchCriteria(),
            isFiltered = false,
            currentPage = 0,
            successMessage = null
        )
    }

    /**
     * Sayfa değiştir
     */
    fun goToPage(page: Int) {
        val maxPage = (_state.value.filteredItems.size - 1) / _state.value.itemsPerPage
        if (page in 0..maxPage) {
            _state.value = _state.value.copy(currentPage = page)
        }
    }

    /**
     * Sonraki sayfa
     */
    fun nextPage() {
        goToPage(_state.value.currentPage + 1)
    }

    /**
     * Önceki sayfa
     */
    fun previousPage() {
        goToPage(_state.value.currentPage - 1)
    }

    /**
     * Mevcut sayfadaki kayıtları getir
     */
    fun getCurrentPageItems(): List<ItemEntity> {
        val state = _state.value
        val startIndex = state.currentPage * state.itemsPerPage
        val endIndex = minOf(startIndex + state.itemsPerPage, state.filteredItems.size)
        return state.filteredItems.subList(startIndex.coerceAtMost(endIndex), endIndex)
    }

    /**
     * Toplu silme
     */
    fun bulkDelete(items: List<ItemEntity>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                items.forEach { item ->
                    itemRepository.deleteItem(item)
                }
                _state.value = _state.value.copy(
                    isLoading = false,
                    successMessage = "✓ ${items.size} kayıt başarıyla silindi!"
                )
                // Listeyi yenile
                clearSearch()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Silme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Tek bir kaydı siler (satır bazlı silme)
     */
    fun deleteSingle(item: ItemEntity) {
        viewModelScope.launch {
            try {
                itemRepository.deleteItem(item)
                _state.value = _state.value.copy(
                    successMessage = "✓ Barkod ${item.barkod} silindi"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = "Silme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Tek bir kaydı günceller (satır bazlı düzenleme)
     */
    fun updateSingle(item: ItemEntity) {
        viewModelScope.launch {
            try {
                itemRepository.updateItem(item)
                _state.value = _state.value.copy(
                    successMessage = "✓ Barkod ${item.barkod} güncellendi"
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    errorMessage = "Güncelleme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Toplu düzenleme
     */
    fun bulkEdit(items: List<ItemEntity>, fieldName: String, newValue: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            try {
                items.forEach { item ->
                    val updatedItem = when (fieldName) {
                        "Ürün Adı" -> item.copy(urunAdi = newValue)
                        "Marka" -> item.copy(marka = newValue)
                        "Model" -> item.copy(model = newValue)
                        "Kategori" -> item.copy(kategori = newValue)
                        "Lokasyon No" -> item.copy(lokasyonNo = newValue)
                        "Sayım Notu" -> item.copy(sayimNotu = newValue)
                        "Açıklama" -> item.copy(aciklama = newValue)
                        else -> item
                    }
                    itemRepository.updateItem(updatedItem)
                }
                _state.value = _state.value.copy(
                    isLoading = false,
                    successMessage = "✓ ${items.size} kayıt güncellendi! Alan: $fieldName → $newValue"
                )
                // Listeyi yenile
                clearSearch()
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Güncelleme hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Mesajları temizle
     */
    fun clearMessages() {
        _state.value = _state.value.copy(
            errorMessage = null,
            successMessage = null
        )
    }

    /**
     * Duplicate (tekrarlanan) barkodları bul
     */
    fun findDuplicateBarcodes() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                isLoading = true,
                currentPage = 0
            )

            try {
                // Barkodları grupla ve birden fazla olan kayıtları bul
                val duplicateItems = _state.value.allItems
                    .groupBy { it.barkod }
                    .filter { (_, items) -> items.size > 1 }
                    .flatMap { (_, items) -> items }
                    .sortedBy { it.barkod }

                _state.value = _state.value.copy(
                    filteredItems = duplicateItems,
                    isFiltered = true,
                    isLoading = false,
                    successMessage = if (duplicateItems.isNotEmpty()) {
                        "${duplicateItems.size} adet tekrarlanan barkod bulundu!"
                    } else {
                        "Tekrarlanan barkod bulunamadı."
                    }
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Arama hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Sıralama yap
     */
    fun sortBy(field: SortField) {
        val currentField = _state.value.sortField
        val currentOrder = _state.value.sortOrder

        // Aynı alana tıklanırsa sıralama yönünü değiştir, farklı alana tıklanırsa artan sıralama yap
        val newOrder = if (currentField == field && currentOrder == SortOrder.ASCENDING) {
            SortOrder.DESCENDING
        } else {
            SortOrder.ASCENDING
        }

        val sortedItems = when (field) {
            SortField.KATEGORI -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.kategori.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.kategori.lowercase() }
                }
            }
            SortField.URUN_ADI -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.urunAdi.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.urunAdi.lowercase() }
                }
            }
            SortField.MARKA -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.marka.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.marka.lowercase() }
                }
            }
            SortField.MODEL -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.model.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.model.lowercase() }
                }
            }
            SortField.SERI_NO -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.seriNo.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.seriNo.lowercase() }
                }
            }
            SortField.BARKOD -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.barkod }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.barkod }
                }
            }
            SortField.LOKASYON_NO -> {
                if (newOrder == SortOrder.ASCENDING) {
                    _state.value.filteredItems.sortedBy { it.lokasyonNo.lowercase() }
                } else {
                    _state.value.filteredItems.sortedByDescending { it.lokasyonNo.lowercase() }
                }
            }
        }

        _state.value = _state.value.copy(
            filteredItems = sortedItems,
            sortField = field,
            sortOrder = newOrder,
            currentPage = 0  // Sıralama değişince ilk sayfaya dön
        )
    }
}

/**
 * ViewModel Factory
 */
class BulkManagementViewModelFactory(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(BulkManagementViewModel::class.java)) {
            return BulkManagementViewModel(itemRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
