package com.debloat.hyperos.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.debloat.hyperos.repository.DebloatRepository

class DebloatViewModelFactory(
    private val application: Application,
    private val repository: DebloatRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DebloatViewModel::class.java)) {
            return DebloatViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: $modelClass")
    }
}
