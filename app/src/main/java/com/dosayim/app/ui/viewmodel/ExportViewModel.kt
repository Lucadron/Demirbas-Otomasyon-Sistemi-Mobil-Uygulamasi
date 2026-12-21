package com.dosayim.app.ui.viewmodel

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.entity.ItemEntity
import com.dosayim.app.data.repository.ItemRepository
import com.dosayim.app.utils.ExcelExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

data class ExportState(
    val isExporting: Boolean = false,
    val isCompressingImages: Boolean = false,
    val exportProgress: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null
)

class ExportViewModel(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModel() {

    private val _exportState = MutableStateFlow(ExportState())
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    /**
     * Barkod aralığına göre kayıtları filtreler.
     * Her iki sınır da null ise tüm kayıtlar döner.
     */
    private fun filterByBarkod(
        items: List<ItemEntity>,
        minBarkod: Long?,
        maxBarkod: Long?
    ): List<ItemEntity> {
        if (minBarkod == null && maxBarkod == null) return items
        val lower = minBarkod ?: Long.MIN_VALUE
        val upper = maxBarkod ?: Long.MAX_VALUE
        return items.filter { it.barkod in lower..upper }
    }

    /**
     * Verileri Excel'e aktarır ve paylaşım intent'i döndürür
     */
    fun exportAndShare(
        minBarkod: Long? = null,
        maxBarkod: Long? = null,
        onShareIntent: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            _exportState.value = ExportState(
                isExporting = true,
                exportProgress = "Excel dosyası oluşturuluyor..."
            )

            try {
                // Kayıtları al ve barkod aralığına göre filtrele
                val items = withContext(Dispatchers.IO) {
                    filterByBarkod(itemRepository.allItems.first(), minBarkod, maxBarkod)
                }

                if (items.isEmpty()) {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = "Dışa aktarılacak veri bulunamadı"
                    )
                    return@launch
                }

                // Excel dosyası oluştur ve intent al
                val intent = withContext(Dispatchers.IO) {
                    ExcelExporter.exportToExcelAndGetIntent(context, items)
                }

                if (intent != null) {
                    _exportState.value = ExportState(
                        isExporting = false,
                        successMessage = "${items.size} kayıt başarıyla dışa aktarıldı"
                    )
                    withContext(Dispatchers.Main) {
                        onShareIntent(intent)
                    }
                } else {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = "Dosya oluşturulamadı"
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace() // Logcat'e detaylı hata yazdır
                _exportState.value = ExportState(
                    isExporting = false,
                    errorMessage = "Dışa aktarma hatası: ${e.message ?: e.javaClass.simpleName}"
                )
            }
        }
    }

    /**
     * Excel ve resimleri birlikte dışa aktarır
     */
    fun exportWithImages(
        minBarkod: Long? = null,
        maxBarkod: Long? = null,
        onShareIntent: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            _exportState.value = ExportState(
                isExporting = true,
                exportProgress = "Excel dosyası oluşturuluyor..."
            )

            try {
                // Kayıtları al ve barkod aralığına göre filtrele
                val items = filterByBarkod(itemRepository.allItems.first(), minBarkod, maxBarkod)

                if (items.isEmpty()) {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = "Dışa aktarılacak veri bulunamadı"
                    )
                    return@launch
                }

                // Önce Excel dosyası oluştur (internal kullanım için)
                _exportState.value = _exportState.value.copy(
                    exportProgress = "Excel dosyası oluşturuluyor..."
                )

                val exportDir = File(context.getExternalFilesDir(null), "exports")
                if (!exportDir.exists()) {
                    exportDir.mkdirs()
                }

                // Excel oluştur
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val excelFileName = "DOSayim_Export_$timestamp.xlsx"
                val excelFile = File(exportDir, excelFileName)

                // Excel içeriği oluştur (ExcelExporter'dan kopyala)
                createExcelFileInternal(excelFile, items)

                // Resimleri sıkıştır
                _exportState.value = ExportState(
                    isCompressingImages = true,
                    exportProgress = "Resimler sıkıştırılıyor..."
                )

                val zipFile = ExcelExporter.compressImagesToZip(context, items)

                // Paylaşım intent'i oluştur
                val intent = if (zipFile != null) {
                    ExcelExporter.createMultiFileShareIntent(context, excelFile, zipFile)
                } else {
                    // ZIP oluşturulamadıysa sadece Excel'i paylaş
                    ExcelExporter.createShareIntent(context, excelFile)
                }

                val message = if (zipFile != null) {
                    val imageCount = items.count { it.resimDosyaYolu.isNotEmpty() }
                    "${items.size} kayıt ve $imageCount resim dışa aktarıldı"
                } else {
                    "${items.size} kayıt dışa aktarıldı (resim bulunamadı)"
                }

                _exportState.value = ExportState(
                    isExporting = false,
                    isCompressingImages = false,
                    successMessage = message
                )

                onShareIntent(intent)

            } catch (e: Exception) {
                _exportState.value = ExportState(
                    isExporting = false,
                    isCompressingImages = false,
                    errorMessage = "Dışa aktarma hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * Excel dosyasını internal olarak oluşturur
     */
    private suspend fun createExcelFileInternal(file: File, items: List<ItemEntity>) =
        withContext(Dispatchers.IO) {
            file.outputStream().buffered().use {
                com.dosayim.app.utils.CustomerWorkbook.writeInventory(it, items)
            }
        }

    /**
     * Sadece resimleri ZIP olarak dışa aktarır
     */
    fun exportOnlyImages(
        minBarkod: Long? = null,
        maxBarkod: Long? = null,
        onShareIntent: (Intent) -> Unit
    ) {
        viewModelScope.launch {
            _exportState.value = ExportState(
                isCompressingImages = true,
                exportProgress = "Resimler sıkıştırılıyor..."
            )

            try {
                val items = filterByBarkod(itemRepository.allItems.first(), minBarkod, maxBarkod)

                val zipFile = ExcelExporter.compressImagesToZip(context, items)

                if (zipFile != null) {
                    val intent = ExcelExporter.createShareIntent(context, zipFile)
                    val imageCount = items.count { it.resimDosyaYolu.isNotEmpty() }

                    _exportState.value = ExportState(
                        isCompressingImages = false,
                        successMessage = "$imageCount resim dışa aktarıldı"
                    )

                    onShareIntent(intent)
                } else {
                    _exportState.value = ExportState(
                        isCompressingImages = false,
                        errorMessage = "Dışa aktarılacak resim bulunamadı"
                    )
                }
            } catch (e: Exception) {
                _exportState.value = ExportState(
                    isCompressingImages = false,
                    errorMessage = "Resim sıkıştırma hatası: ${e.message}"
                )
            }
        }
    }

    /**
     * WhatsApp'a direkt paylaş
     */
    fun exportAndShareToWhatsApp(onShareIntent: (Intent) -> Unit, onWhatsAppNotFound: () -> Unit) {
        viewModelScope.launch {
            _exportState.value = ExportState(isExporting = true)

            try {
                val items = itemRepository.allItems.first()

                if (items.isEmpty()) {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = "Dışa aktarılacak veri bulunamadı"
                    )
                    return@launch
                }

                // Excel dosyası oluştur
                val intent = ExcelExporter.exportToExcelAndGetIntent(context, items)

                if (intent != null) {
                    _exportState.value = ExportState(
                        isExporting = false,
                        successMessage = "${items.size} kayıt dışa aktarıldı"
                    )
                    onShareIntent(intent)
                } else {
                    _exportState.value = ExportState(
                        isExporting = false,
                        errorMessage = "Dosya oluşturulamadı"
                    )
                }
            } catch (e: Exception) {
                _exportState.value = ExportState(
                    isExporting = false,
                    errorMessage = "Hata: ${e.message}"
                )
            }
        }
    }

    /**
     * İzin kontrolü yapar
     */
    fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 11+
            android.os.Environment.isExternalStorageManager()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android 13+
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 10 ve altı
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Hata mesajı set eder
     */
    fun setError(message: String) {
        _exportState.value = _exportState.value.copy(errorMessage = message)
    }

    /**
     * Hata/başarı mesajını temizle
     */
    fun clearMessage() {
        _exportState.value = _exportState.value.copy(
            errorMessage = null,
            successMessage = null
        )
    }
}
