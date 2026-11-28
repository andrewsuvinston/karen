package com.example.karen.domain.permissions

enum class PermissionStatus {
    GRANTED,
    NOT_GRANTED,
    SPECIAL_ACCESS_REQUIRED
}

data class PermissionItem(
    val id: String,
    val androidPermission: String?,
    val title: String,
    val reason: String,
    val phaseNote: String,
    val status: PermissionStatus
)
