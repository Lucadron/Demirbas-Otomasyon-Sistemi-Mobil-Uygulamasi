package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dosayim.app.data.repository.KategoriRepository

class KategoriViewModelFactory(
    private val kategoriRepository: KategoriRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(KategoriViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return KategoriViewModel(kategoriRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
