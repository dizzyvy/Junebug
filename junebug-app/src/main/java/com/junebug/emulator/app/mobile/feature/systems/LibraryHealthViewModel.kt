package com.junebug.emulator.app.mobile.feature.systems

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.junebug.emulator.lib.library.db.JunebugDatabase

class LibraryHealthViewModel(database: JunebugDatabase) : ViewModel() {
    class Factory(private val database: JunebugDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryHealthViewModel(database) as T
    }

    val counts = database.gameDao().observeLibraryHealth()
}
