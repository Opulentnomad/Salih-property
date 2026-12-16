package com.sanad.hadith.feature.datasets

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.dataset.DatasetCheckStep
import com.sanad.hadith.domain.dataset.DatasetManagementRepository
import com.sanad.hadith.domain.dataset.DatasetOverview
import com.sanad.hadith.domain.dataset.DatasetRejected
import com.sanad.hadith.domain.dataset.InstalledDatasetInfo
import com.sanad.hadith.domain.dataset.StagedDataset
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.FileNotFoundException

sealed interface DatasetAction {
    data object Idle : DatasetAction
    data object Checking : DatasetAction
    data class Rejected(val step: DatasetCheckStep, val detail: String) : DatasetAction
    data class Staged(val staged: StagedDataset) : DatasetAction
    data object Switching : DatasetAction
    data class Activated(val info: InstalledDatasetInfo) : DatasetAction
    data class RolledBack(val info: InstalledDatasetInfo) : DatasetAction
    data class RollbackRefused(val step: DatasetCheckStep, val detail: String) : DatasetAction
    data class Failed(val detail: String) : DatasetAction
}

class DatasetsViewModel(private val repo: DatasetManagementRepository) : ViewModel() {
    val overview: StateFlow<DatasetOverview?> = repo.overview.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var action by mutableStateOf<DatasetAction>(DatasetAction.Idle); private set
    var confirmRollback by mutableStateOf(false)

    val busy get() = action == DatasetAction.Checking || action == DatasetAction.Switching

    /** Copies and checks the chosen package. Nothing installed changes until [activate]. */
    fun check(resolver: ContentResolver, uri: Uri) {
        if (busy) return
        discardStaged()
        action = DatasetAction.Checking
        viewModelScope.launch {
            action = try {
                DatasetAction.Staged(repo.stage { resolver.openInputStream(uri) ?: throw FileNotFoundException("cannot open the file") })
            } catch (e: DatasetRejected) {
                DatasetAction.Rejected(e.step, e.detail)
            } catch (e: Exception) {
                DatasetAction.Rejected(DatasetCheckStep.FILE, e.message ?: e.javaClass.simpleName)
            }
        }
    }

    fun activate() {
        val staged = (action as? DatasetAction.Staged)?.staged ?: return
        action = DatasetAction.Switching
        viewModelScope.launch {
            action = try { DatasetAction.Activated(repo.activate(staged.token)) } catch (e: Exception) { DatasetAction.Failed(e.message ?: e.javaClass.simpleName) }
        }
    }

    fun cancelStaged() {
        discardStaged()
        action = DatasetAction.Idle
    }

    fun rollback() {
        confirmRollback = false
        if (busy) return
        discardStaged()
        action = DatasetAction.Switching
        viewModelScope.launch {
            action = try {
                DatasetAction.RolledBack(repo.rollback())
            } catch (e: DatasetRejected) {
                DatasetAction.RollbackRefused(e.step, e.detail)
            } catch (e: Exception) {
                DatasetAction.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    private fun discardStaged() {
        val staged = (action as? DatasetAction.Staged)?.staged ?: return
        viewModelScope.launch { runCatching { repo.discard(staged.token) } }
    }
}
