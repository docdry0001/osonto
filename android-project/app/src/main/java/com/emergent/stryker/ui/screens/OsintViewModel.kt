package com.emergent.stryker.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emergent.stryker.data.repository.OsintRepository
import com.emergent.stryker.data.repository.ServiceLocator
import com.emergent.stryker.domain.OsintScan
import com.emergent.stryker.domain.OsintScanSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AgentStep { IDLE, PLAN, COLLECT, EXTRACT, REPORT, DONE, ERROR }

data class OsintUiState(
    val target: String = "",
    val isScanning: Boolean = false,
    val step: AgentStep = AgentStep.IDLE,
    val error: String? = null,
    val scan: OsintScan? = null,
    val history: List<OsintScanSummary> = emptyList(),
)

class OsintViewModel(
    private val repo: OsintRepository = ServiceLocator.osintRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OsintUiState())
    val state: StateFlow<OsintUiState> = _state.asStateFlow()

    fun onTargetChange(v: String) { _state.update { it.copy(target = v, error = null) } }

    fun scan() {
        val t = _state.value.target.trim()
        if (t.isEmpty()) {
            _state.update { it.copy(error = "Target cannot be empty") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true, step = AgentStep.PLAN, error = null, scan = null) }
            try {
                // Visual stepper – the actual pipeline runs on the backend,
                // but we animate the phases so the UX feels agentic.
                _state.update { it.copy(step = AgentStep.COLLECT) }
                val scan = repo.scan(t)
                _state.update { it.copy(step = AgentStep.EXTRACT, scan = scan) }
                _state.update { it.copy(step = AgentStep.REPORT, scan = scan) }
                _state.update { it.copy(step = AgentStep.DONE, scan = scan, isScanning = false) }
                refreshHistory()
            } catch (t: Throwable) {
                _state.update { it.copy(
                    isScanning = false,
                    step = AgentStep.ERROR,
                    error = t.message ?: t::class.java.simpleName,
                ) }
            }
        }
    }

    fun loadScan(id: String) {
        viewModelScope.launch {
            _state.update { it.copy(isScanning = true) }
            runCatching { repo.detail(id) }
                .onSuccess { s -> _state.update { it.copy(scan = s, isScanning = false, step = AgentStep.DONE, target = s.target) } }
                .onFailure { t -> _state.update { it.copy(isScanning = false, error = t.message) } }
        }
    }

    fun refreshHistory() {
        viewModelScope.launch {
            val list = runCatching { repo.history() }.getOrDefault(emptyList())
            _state.update { it.copy(history = list) }
        }
    }

    fun deleteHistory(id: String) {
        viewModelScope.launch {
            repo.delete(id)
            refreshHistory()
        }
    }

    fun clear() {
        _state.update { OsintUiState(history = it.history) }
    }
}
