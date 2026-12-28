package com.dosayim.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.CustomerDataEntity
import com.dosayim.app.data.entity.CustomerCountRow
import com.dosayim.app.data.entity.customerCountRows
import com.dosayim.app.data.repository.ItemRepository
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.distinctUntilChanged
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.utils.ExcelExporter
import com.dosayim.app.utils.ExcelImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CustomerDataState(
    val items: List<CustomerCountRow> = emptyList(),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class CustomerDataViewModel(
    private val repository: CustomerDataRepository,
    private val inventory: ItemRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(CustomerDataState())
    val state: StateFlow<CustomerDataState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.allCustomers, inventory.recordedPlates.distinctUntilChanged()) { customers, plates ->
                customerCountRows(customers, plates)
            }.flowOn(Dispatchers.Default).collect { rows ->
                _state.value = _state.value.copy(items = rows, isLoading = false)
            }
        }
    }

    fun addCustomer(item: CustomerDataEntity) {
        viewModelScope.launch {
            try {
                repository.insertCustomer(item)
                _state.value = _state.value.copy(message = "✓ Kayıt eklendi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Ekleme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun updateCustomer(item: CustomerDataEntity) {
        viewModelScope.launch {
            try {
                repository.updateCustomer(item)
                _state.value = _state.value.copy(message = "✓ Kayıt güncellendi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Güncelleme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun deleteCustomer(item: CustomerDataEntity) {
        viewModelScope.launch {
            try {
                repository.deleteCustomer(item)
                _state.value = _state.value.copy(message = "✓ Kayıt silindi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Silme hatası: ${e.message}", isError = true)
            }
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            try {
                repository.deleteAllCustomers()
                _state.value = _state.value.copy(message = "✓ Tüm kayıtlar silindi", isError = false)
            } catch (e: Exception) {
                _state.value = _state.value.copy(message = "Silme hatası: ${e.message}", isError = true)
            }
        }
    }

    /**
     * Excel Aktar: dış Excel dosyasındaki satırları okuyup toplu kayıt ekler.
     */
    fun importFromExcel(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val result = withContext(Dispatchers.IO) {
                    ExcelImporter.importCustomerDataFromExcel(context, uri)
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

                val changes = withContext(Dispatchers.IO) {
                    repository.insertCustomers(result.items)
                }

                val msg = buildString {
                    append("$changes KAYIT EKLENDİ VEYA GÜNCELLENDİ.")
                    if (changes < result.items.size) append("\n${result.items.size - changes} TEKRAR ATLANDI.")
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
     * Excel'e Al: mevcut kayıtları Excel formatında dışa aktarır.
     */
    fun exportToExcel(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val list = repository.allCustomers.first()
                if (list.isEmpty()) {
                    _state.value = _state.value.copy(
                        isBusy = false,
                        isError = true,
                        message = "Dışa aktarılacak kayıt bulunamadı"
                    )
                    return@launch
                }
                val intent = ExcelExporter.exportCustomerDataAndGetIntent(context, list)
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

    /**
     * Boş Excel şablonunu dışa aktarır.
     */
    fun exportTemplate(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isBusy = true, message = null)
            try {
                val intent = ExcelExporter.exportCustomerDataTemplateAndGetIntent(context)
                if (intent != null) {
                    _state.value = _state.value.copy(isBusy = false, isError = false, message = "✅ Şablon oluşturuldu")
                    onShareIntent(intent)
                } else {
                    _state.value = _state.value.copy(isBusy = false, isError = true, message = "Şablon oluşturulamadı")
                }
            } catch (e: Exception) {
                _state.value = _state.value.copy(isBusy = false, isError = true, message = "Şablon hatası: ${e.message}")
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null, isError = false)
    }
}

class CustomerDataViewModelFactory(
    private val repository: CustomerDataRepository,
    private val inventory: ItemRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CustomerDataViewModel::class.java)) {
            return CustomerDataViewModel(repository, inventory, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
