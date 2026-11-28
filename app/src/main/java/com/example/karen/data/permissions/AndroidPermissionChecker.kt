package com.example.karen.data.permissions

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.karen.domain.permissions.PermissionItem
import com.example.karen.domain.permissions.PermissionStatus

/**
 * Evaluates runtime and special Android permissions with plain-language explanations.
 */
class AndroidPermissionChecker(private val context: Context) {

    fun getAllPermissions(): List<PermissionItem> {
        val items = mutableListOf(
            runtimePermission(
                id = "mic",
                permission = Manifest.permission.RECORD_AUDIO,
                title = "Microphone",
                reason = "Needed for push-to-talk voice commands and wake-word listening.",
                phaseNote = "Used in Phase 3 & 4"
            ),
            runtimePermission(
                id = "contacts",
                permission = Manifest.permission.READ_CONTACTS,
                title = "Contacts",
                reason = "Needed to look up a person's phone number when you ask Karen to call someone.",
                phaseNote = "Used in Phase 2"
            ),
            runtimePermission(
                id = "call",
                permission = Manifest.permission.CALL_PHONE,
                title = "Phone Calls",
                reason = "Needed to place calls after you confirm the contact and number.",
                phaseNote = "Used in Phase 2"
            ),
            runtimePermission(
                id = "calendar_read",
                permission = Manifest.permission.READ_CALENDAR,
                title = "Read Calendar",
                reason = "Needed to answer questions about your upcoming events.",
                phaseNote = "Used in Phase 9"
            ),
            runtimePermission(
                id = "calendar_write",
                permission = Manifest.permission.WRITE_CALENDAR,
                title = "Write Calendar",
                reason = "Needed to add events to your calendar when you ask.",
                phaseNote = "Used in Phase 9"
            ),
            runtimePermission(
                id = "camera",
                permission = Manifest.permission.CAMERA,
                title = "Camera",
                reason = "Needed for on-device text recognition, image labelling, and barcode scanning.",
                phaseNote = "Used in Phase 8"
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            items.add(
                1,
                runtimePermission(
                    id = "notifications",
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Post Notifications",
                    reason = "Needed for the foreground wake-word notification and reminders.",
                    phaseNote = "Used in Phase 4 & 9"
                )
            )
        }

        items.add(
            PermissionItem(
                id = "notification_listener",
                androidPermission = null,
                title = "Notification Access (Opt-in)",
                reason = "Optional: allows Karen to read incoming notifications aloud when you ask.",
                phaseNote = "Used in Phase 9",
                status = if (isNotificationListenerEnabled()) {
                    PermissionStatus.GRANTED
                } else {
                    PermissionStatus.SPECIAL_ACCESS_REQUIRED
                }
            )
        )

        return items
    }

    private fun runtimePermission(
        id: String,
        permission: String,
        title: String,
        reason: String,
        phaseNote: String
    ): PermissionItem {
        val granted = ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
        return PermissionItem(
            id = id,
            androidPermission = permission,
            title = title,
            reason = reason,
            phaseNote = phaseNote,
            status = if (granted) PermissionStatus.GRANTED else PermissionStatus.NOT_GRANTED
        )
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, "${context.packageName}.NotificationReaderService")
        return flat.split(":").any {
            it.equals(expected.flattenToString(), ignoreCase = true) ||
                it.contains(context.packageName, ignoreCase = true)
        }
    }
}
