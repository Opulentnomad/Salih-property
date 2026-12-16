package com.sanad.hadith.feature.verification

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanad.hadith.domain.verification.VerificationRepository
import com.sanad.hadith.domain.verification.VerificationResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class VerificationViewModel(private val repository: VerificationRepository) : ViewModel() {
    var input by mutableStateOf(""); private set
    var running by mutableStateOf(false); private set

    /** The result for the text that is in the field now; cleared as soon as the text changes. */
    var result by mutableStateOf<VerificationResult?>(null); private set

    private var job: Job? = null

    fun onInputChange(value: String) {
        input = value
        job?.cancel()
        running = false
        result = null
    }

    fun verify() {
        if (input.isBlank() || running) return
        val text = input
        job = viewModelScope.launch {
            running = true
            result = repository.verify(text)
            running = false
        }
    }
}
