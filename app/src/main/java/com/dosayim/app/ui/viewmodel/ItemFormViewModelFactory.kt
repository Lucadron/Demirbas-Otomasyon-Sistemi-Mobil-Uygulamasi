package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dosayim.app.data.repository.CustomerDataRepository
import com.dosayim.app.data.repository.ItemRepository

/**
 * ItemFormViewModel için Factory sınıfı
 * Repository ve Context bağımlılıklarını enjekte eder
 */
class ItemFormViewModelFactory(
    private val itemRepository: ItemRepository,
    private val context: Context,
    private val customerDataRepository: CustomerDataRepository? = null,
    private val customerId: Int = -1,
    private val itemId: Int = -1
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ItemFormViewModel::class.java)) {
            return ItemFormViewModel(itemRepository, context, customerDataRepository, customerId, itemId) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
