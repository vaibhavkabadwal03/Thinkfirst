package com.neighborly.thinkfirst.feature.permissions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.neighborly.thinkfirst.domain.usecase.SetAccessibilitySetupPendingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PermissionViewModel @Inject constructor(private val setAccessibilitySetupPending: SetAccessibilitySetupPendingUseCase) : ViewModel() {

    fun markAccessibilitySetupPending(onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            setAccessibilitySetupPending(true)
            onSaved()
        }
    }
}