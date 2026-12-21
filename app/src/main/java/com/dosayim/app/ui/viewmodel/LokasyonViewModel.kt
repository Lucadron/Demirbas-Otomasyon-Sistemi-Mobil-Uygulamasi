package com.dosayim.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.LokasyonEntity
import com.dosayim.app.data.repository.LokasyonRepository
import com.dosayim.app.utils.ExcelExporter
import com.dosayim.app.utils.ExcelImporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LokasyonExcelState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class LokasyonViewModel(
    private val lokasyonRepository: LokasyonRepository,
    private val context: Context
) : ViewModel() {

    val allLokasyonlar: Flow<List<LokasyonEntity>> = lokasyonRepository.allLokasyonlar

    private val _excelState = MutableStateFlow(LokasyonExcelState())
    val excelState: StateFlow<LokasyonExcelState> = _excelState.asStateFlow()

    fun insertLokasyon(lokasyon: LokasyonEntity) {
        viewModelScope.launch {
            lokasyonRepository.insertLokasyon(lokasyon)
        }
    }

    fun updateLokasyon(lokasyon: LokasyonEntity) {
        viewModelScope.launch {
            lokasyonRepository.updateLokasyon(lokasyon)
        }
    }

    fun deleteLokasyon(lokasyon: LokasyonEntity) {
        viewModelScope.launch {
            lokasyonRepository.deleteLokasyon(lokasyon)
        }
    }

    /**
     * Lokasyonları Excel'e aktarır ve paylaşım Intent'ini döndürür.
     */
    fun exportToExcel(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            _excelState.value = LokasyonExcelState(isBusy = true)
            try {
                val list = lokasyonRepository.allLokasyonlar.first()
                if (list.isEmpty()) {
                    _excelState.value = LokasyonExcelState(
                        message = "Dışa aktarılacak lokasyon bulunamadı",
                        isError = true
                    )
                    return@launch
                }

                val intent = ExcelExporter.exportLokasyonlarAndGetIntent(context, list)
                if (intent != null) {
                    _excelState.value = LokasyonExcelState(
                        message = "✅ ${list.size} lokasyon dışa aktarıldı"
                    )
                    onShareIntent(intent)
                } else {
                    _excelState.value = LokasyonExcelState(
                        message = "Dosya oluşturulamadı",
                        isError = true
                    )
                }
            } catch (e: Exception) {
                _excelState.value = LokasyonExcelState(
                    message = "Dışa aktarma hatası: ${e.message}",
                    isError = true
                )
            }
        }
    }

    /**
     * Seçilen Excel dosyasından lokasyonları içe aktarır.
     */
    fun importFromExcel(uri: Uri) {
        viewModelScope.launch {
            _excelState.value = LokasyonExcelState(isBusy = true)
            try {
                val result = withContext(Dispatchers.IO) {
                    ExcelImporter.importLokasyonlarFromExcel(context, uri)
                }

                if (result.items.isEmpty()) {
                    _excelState.value = LokasyonExcelState(
                        message = "Hiç lokasyon okunamadı" +
                            if (result.errors.isNotEmpty()) "\n${result.errors.take(5).joinToString("\n")}" else "",
                        isError = true
                    )
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    result.items.forEach { lokasyon ->
                        try {
                            lokasyonRepository.insertLokasyon(lokasyon)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                val message = buildString {
                    append("✅ ${result.items.size} lokasyon içe aktarıldı")
                    if (result.errors.isNotEmpty()) {
                        append("\n\n⚠️ ${result.errors.size} satırda hata")
                    }
                }
                _excelState.value = LokasyonExcelState(message = message)
            } catch (e: Exception) {
                _excelState.value = LokasyonExcelState(
                    message = "İçe aktarma hatası: ${e.message}",
                    isError = true
                )
            }
        }
    }

    fun clearExcelMessage() {
        _excelState.value = LokasyonExcelState()
    }
}
