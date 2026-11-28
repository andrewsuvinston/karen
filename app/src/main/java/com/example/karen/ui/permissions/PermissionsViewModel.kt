package com.example.karen.ui.permissions

import androidx.lifecycle.ViewModel
import com.example.karen.data.permissions.AndroidPermissionChecker
import com.example.karen.domain.permissions.PermissionItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PermissionsViewModel(
    private val permissionChecker: AndroidPermissionChecker
) : ViewModel() {

    private val _permissions = MutableStateFlow(permissionChecker.getAllPermissions())
    val permissions: StateFlow<List<PermissionItem>> = _permissions.asStateFlow()

    fun refresh() {
        _permissions.value = permissionChecker.getAllPermissions()
    }
}
