package com.sanad.hadith.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sanad.hadith.AppContainer
import com.sanad.hadith.SanadApplication
import com.sanad.hadith.domain.model.DatasetStatus
import com.sanad.hadith.domain.repository.DatasetRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** Exposes whether a verified dataset is installed. `null` = still loading. */
class DatasetStatusViewModel(repository: DatasetRepository) : ViewModel() {
    val status: StateFlow<DatasetStatus?> =
        repository.status.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

@Composable
fun appContainer(): AppContainer = (LocalContext.current.applicationContext as SanadApplication).container

@Composable
fun datasetStatusViewModel(): DatasetStatusViewModel {
    val container = appContainer()
    return viewModel { DatasetStatusViewModel(container.datasetRepository) }
}
