package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dosayim.app.data.repository.ItemRepository
import kotlinx.coroutines.launch

/**
 * Uyuyakalma Arama Modu için ViewModel
 */
class QuickScanViewModel(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModel() {

    /**
     * Barkodu arar ve bulursa sayımNotu'nu "VAR" olarak günceller
     * @param barcode Aranan barkod
     * @param onResult Callback: (found: Boolean, itemName: String?)
     */
    fun searchAndUpdateItem(barcode: String, onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            try {
                // Barkoda göre kayıt ara
                val barkodLong = barcode.toLongOrNull() ?: 0L
                val item = itemRepository.getItemByBarkod(barkodLong)

                if (item != null) {
                    // Bulundu - sayımNotu'nu "VAR" olarak güncelle
                    val updatedItem = item.copy(
                        sayimNotu = "VAR"
                    )
                    itemRepository.updateItem(updatedItem)

                    // Callback: bulundu, ürün adı
                    onResult(true, item.urunAdi)
                } else {
                    // Bulunamadı
                    onResult(false, null)
                }
            } catch (e: Exception) {
                // Hata durumunda bulunamadı olarak işaretle
                onResult(false, null)
            }
        }
    }
}
