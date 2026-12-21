 package com.dosayim.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.utils.ExcelImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsState(
    val isImporting: Boolean = false,
    val importSuccess: Boolean = false,
    val importMessage: String? = null,
    val templateUri: Uri? = null,
    val totalRecords: Int = 0,
    val isDeletingAll: Boolean = false
)

class SettingsViewModel(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        // Toplam kayıt sayısını izle (Tüm Kayıtları Sil onayında gösterilir)
        viewModelScope.launch {
            itemRepository.itemCount.collect { count ->
                _state.value = _state.value.copy(totalRecords = count)
            }
        }
    }

    /**
     * Tüm kayıtları veritabanından siler (tehlikeli işlem).
     */
    fun deleteAllRecords() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isDeletingAll = true)
            try {
                val deletedCount = _state.value.totalRecords
                withContext(Dispatchers.IO) {
                    itemRepository.deleteAllItems()
                }
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        context,
                        "✅ $deletedCount kayıt silindi",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Silme hatası: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                _state.value = _state.value.copy(isDeletingAll = false)
            }
        }
    }

    /**
     * Excel dosyası seçmek için file picker açar
     */
    fun openFilePicker() {
        // Bu fonksiyon Activity'den çağrılacak
        // UI tarafında ActivityResultLauncher kullanılmalı
    }

    /**
     * Seçilen Excel dosyasından verileri içe aktarır
     */
    fun importFromExcel(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isImporting = true, importMessage = null)

            try {
                val result = withContext(Dispatchers.IO) {
                    ExcelImporter.importFromExcel(context, uri)
                }

                if (result.items.isEmpty()) {
                    _state.value = _state.value.copy(
                        isImporting = false,
                        importSuccess = false,
                        importMessage = "Hiç kayıt okunamadı.\n\nHatalar:\n${result.errors.joinToString("\n")}"
                    )
                    return@launch
                }

                val added = withContext(Dispatchers.IO) {
                    result.items.count { item ->
                        try {
                            itemRepository.insertItem(item)
                            true
                        } catch (_: IllegalArgumentException) {
                            false
                        }
                    }
                }

                val message = buildString {
                    append("$added KAYIT İÇE AKTARILDI.")
                    if (added < result.items.size) append("\n${result.items.size - added} TEKRAR ATLANDI.")
                    if (result.errors.isNotEmpty()) {
                        append("\n\n⚠️ ${result.errors.size} satırda hata:\n")
                        append(result.errors.take(5).joinToString("\n"))
                        if (result.errors.size > 5) {
                            append("\n... ve ${result.errors.size - 5} hata daha")
                        }
                    }
                }

                _state.value = _state.value.copy(
                    isImporting = false,
                    importSuccess = added > 0,
                    importMessage = message
                )

            } catch (e: Exception) {
                e.printStackTrace()
                _state.value = _state.value.copy(
                    isImporting = false,
                    importSuccess = false,
                    importMessage = "İçe aktarma hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Excel şablonu oluşturur ve paylaşır
     */
    fun downloadTemplate() {
        viewModelScope.launch {
            try {
                val uri = withContext(Dispatchers.IO) {
                    ExcelImporter.createTemplate(context)
                }

                if (uri != null) {
                    _state.value = _state.value.copy(templateUri = uri)

                    // Dosyayı paylaş
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }

                    context.startActivity(Intent.createChooser(shareIntent, "Excel Şablonunu Kaydet").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    })

                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "✅ Şablon oluşturuldu!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "❌ Şablon oluşturulamadı", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    /**
     * İçe aktarma mesajını temizler
     */
    fun clearImportMessage() {
        _state.value = _state.value.copy(importMessage = null, importSuccess = false)
    }
}

class SettingsViewModelFactory(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(itemRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
