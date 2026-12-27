package com.tsungmn.handadeulbible.ui.screens.home

import androidx.compose.runtime.Immutable
import com.tsungmn.handadeulbible.domain.model.HomeDashboardData

@Immutable
sealed interface HomeUiState {
    data object Loading : HomeUiState

    data class Error(val message: String) : HomeUiState

    data class Success(val data: HomeDashboardData) : HomeUiState
}
