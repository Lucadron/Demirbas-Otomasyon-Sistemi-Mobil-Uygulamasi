package com.dosayim.app.ui.viewmodel

import android.content.Context
import com.dosayim.app.data.entity.matchingFields
import com.dosayim.app.data.entity.caps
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
    val duplicatesOnly: Boolean = false,
    val sortField: SortField? = null,
    val sortOrder: SortOrder = SortOrder.ASCENDING
)

internal fun BulkManagementState.resultsFor(rows: List<ItemEntity>): List<ItemEntity> {
    val filtered = when {
        duplicatesOnly -> {
            val counts = rows.groupingBy { it.barkod }.eachCount()
            rows.filter { counts.getValue(it.barkod) > 1 }
        }
        isFiltered -> rows.filter { matchesCriteria(it, searchCriteria) }
        else -> rows
    }
    val order: Comparator<ItemEntity> = when (sortField) {
        SortField.KATEGORI -> compareBy<ItemEntity> { it.kategori.lowercase() }
        SortField.URUN_ADI -> compareBy { it.urunAdi.lowercase() }
        SortField.MARKA -> compareBy { it.marka.lowercase() }
        SortField.MODEL -> compareBy { it.model.lowercase() }
        SortField.SERI_NO -> compareBy { it.seriNo.lowercase() }
        SortField.BARKOD -> compareBy { it.barkod }
        SortField.LOKASYON_NO -> compareBy { it.lokasyonNo.lowercase() }
        null -> return filtered
    }
    return filtered.sortedWith(if (sortOrder == SortOrder.ASCENDING) order else order.reversed())
}

internal fun locationCounts(items: List<ItemEntity>): Map<String, Int> =
    items.asSequence().map { it.lokasyonNo.trim().caps() }.filter { it.isNotEmpty() }
        .groupingBy { it }.eachCount().toSortedMap()

private fun matchesCriteria(item: ItemEntity, criteria: SearchCriteria): Boolean {
    // Match the full code so A-1 never includes A-10 or A-11.
    if (criteria.lokasyonNo.isNotBlank() &&
        !item.lokasyonNo.trim().equals(criteria.lokasyonNo.trim(), ignoreCase = true)) return false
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

    val matchesBarkodRange = if (criteria.ilkBarkod > 0 || criteria.sonBarkod > 0) {
        val ilk = if (criteria.ilkBarkod > 0) criteria.ilkBarkod else Long.MIN_VALUE
        val son = if (criteria.sonBarkod > 0) criteria.sonBarkod else Long.MAX_VALUE
        item.barkod in ilk..son
    } else {
        true
    }

    return matchesGenelArama && matchesUrunAdi && matchesMarka && matchesModel && matchesSeriNo &&
        matchesBarkodRange
}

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
                    val filtered = current.resultsFor(items)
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
                duplicatesOnly = false,
                isFiltered = filtered,
                currentPage = 0
            )

            try {
                val results = _state.value.resultsFor(_state.value.allItems)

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
        val reset = _state.value.copy(searchCriteria = SearchCriteria(), isFiltered = false,
            duplicatesOnly = false, currentPage = 0, successMessage = null)
        _state.value = reset.copy(filteredItems = reset.resultsFor(reset.allItems))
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

    fun findDuplicateBarcodes() {
        val state = _state.value.copy(
            currentPage = 0, searchCriteria = SearchCriteria(), isFiltered = true,
            duplicatesOnly = true, sortField = SortField.BARKOD, sortOrder = SortOrder.ASCENDING,
            successMessage = null
        )
        _state.value = state.copy(filteredItems = state.resultsFor(state.allItems))
    }

    fun sortBy(field: SortField) {
        val current = _state.value
        val order = if (field == current.sortField && current.sortOrder == SortOrder.ASCENDING)
            SortOrder.DESCENDING else SortOrder.ASCENDING
        val sorted = current.copy(sortField = field, sortOrder = order, currentPage = 0)
        _state.value = sorted.copy(filteredItems = sorted.resultsFor(sorted.allItems))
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
