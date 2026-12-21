package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dosayim.app.data.repository.ItemRepository

class ExportViewModelFactory(
    private val itemRepository: ItemRepository,
    private val context: Context
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ExportViewModel::class.java)) {
            return ExportViewModel(itemRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
