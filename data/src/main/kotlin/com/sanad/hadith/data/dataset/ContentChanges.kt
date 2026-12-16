package com.sanad.hadith.data.dataset

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Increases every time a different content database becomes active (install or rollback). */
class ContentChanges {
    private val value = MutableStateFlow(0)
    val generation: StateFlow<Int> = value.asStateFlow()
    fun bump() = value.update { it + 1 }
}
