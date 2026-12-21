package com.dosayim.app.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.dosayim.app.data.repository.LokasyonRepository

class LokasyonViewModelFactory(
    private val lokasyonRepository: LokasyonRepository,
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LokasyonViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return LokasyonViewModel(lokasyonRepository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
