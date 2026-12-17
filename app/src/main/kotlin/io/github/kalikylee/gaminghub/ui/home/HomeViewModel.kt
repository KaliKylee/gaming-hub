package io.github.kalikylee.gaminghub.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.usecase.LibrarySummary
import io.github.kalikylee.gaminghub.domain.usecase.ObserveLibrarySummary
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeLibrarySummary: ObserveLibrarySummary,
) : ViewModel() {

    val summary: StateFlow<LibrarySummary?> = observeLibrarySummary()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
