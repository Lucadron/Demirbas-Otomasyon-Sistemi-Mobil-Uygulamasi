package com.dosayim.app.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.KategoriEntity
import com.dosayim.app.data.repository.KategoriRepository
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

data class KategoriExcelState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false
)

class KategoriViewModel(
    private val kategoriRepository: KategoriRepository,
    private val context: Context
) : ViewModel() {

    val allKategoriler: Flow<List<KategoriEntity>> = kategoriRepository.allKategoriler

    private val _excelState = MutableStateFlow(KategoriExcelState())
    val excelState: StateFlow<KategoriExcelState> = _excelState.asStateFlow()

    fun insertKategori(kategori: KategoriEntity) {
        viewModelScope.launch {
            kategoriRepository.insertKategori(kategori)
        }
    }

    fun updateKategori(kategori: KategoriEntity) {
        viewModelScope.launch {
            kategoriRepository.updateKategori(kategori)
        }
    }

    fun deleteKategori(kategori: KategoriEntity) {
        viewModelScope.launch {
            kategoriRepository.deleteKategori(kategori)
        }
    }

    /**
     * Kategorileri Excel'e aktarır ve paylaşım Intent'ini döndürür.
     */
    fun exportToExcel(onShareIntent: (Intent) -> Unit) {
        viewModelScope.launch {
            _excelState.value = KategoriExcelState(isBusy = true)
            try {
                val list = kategoriRepository.allKategoriler.first()
                if (list.isEmpty()) {
                    _excelState.value = KategoriExcelState(
                        message = "Dışa aktarılacak kategori bulunamadı",
                        isError = true
                    )
                    return@launch
                }

                val intent = ExcelExporter.exportKategorilerAndGetIntent(context, list)
                if (intent != null) {
                    _excelState.value = KategoriExcelState(
                        message = "✅ ${list.size} kategori dışa aktarıldı"
                    )
                    onShareIntent(intent)
                } else {
                    _excelState.value = KategoriExcelState(
                        message = "Dosya oluşturulamadı",
                        isError = true
                    )
                }
            } catch (e: Exception) {
                _excelState.value = KategoriExcelState(
                    message = "Dışa aktarma hatası: ${e.message}",
                    isError = true
                )
            }
        }
    }

    /**
     * Seçilen Excel dosyasından kategorileri içe aktarır.
     */
    fun importFromExcel(uri: Uri) {
        viewModelScope.launch {
            _excelState.value = KategoriExcelState(isBusy = true)
            try {
                val result = withContext(Dispatchers.IO) {
                    ExcelImporter.importKategorilerFromExcel(context, uri)
                }

                if (result.items.isEmpty()) {
                    _excelState.value = KategoriExcelState(
                        message = "Hiç kategori okunamadı" +
                            if (result.errors.isNotEmpty()) "\n${result.errors.take(5).joinToString("\n")}" else "",
                        isError = true
                    )
                    return@launch
                }

                withContext(Dispatchers.IO) {
                    result.items.forEach { kategori ->
                        try {
                            kategoriRepository.insertKategori(kategori)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                val message = buildString {
                    append("✅ ${result.items.size} kategori içe aktarıldı")
                    if (result.errors.isNotEmpty()) {
                        append("\n\n⚠️ ${result.errors.size} satırda hata")
                    }
                }
                _excelState.value = KategoriExcelState(message = message)
            } catch (e: Exception) {
                _excelState.value = KategoriExcelState(
                    message = "İçe aktarma hatası: ${e.message}",
                    isError = true
                )
            }
        }
    }

    fun clearExcelMessage() {
        _excelState.value = KategoriExcelState()
    }
}
