package com.jarvis.ai.core.data.permissions

import android.Manifest
import android.os.Build
import com.jarvis.ai.core.model.PermissionSpec

/**
 * Central, auditable catalog of Android permissions JARVIS AI uses across phases.
 * No hidden or background-surveillance permissions are ever declared.
 */
object PermissionCatalog {

    val allSpecs: List<PermissionSpec> = buildList {
        add(
            PermissionSpec(
                permission = Manifest.permission.RECORD_AUDIO,
                title = "Microphone Access",
                rationale = "Required in Phase 2 so JARVIS can listen when you tap the microphone or use authorized wake-word mode.",
                introducedInPhase = 2,
                isCoreVoice = true
            )
        )
        add(
            PermissionSpec(
                permission = Manifest.permission.READ_CONTACTS,
                title = "Contacts Access",
                rationale = "Required in Phase 4 to look up contact names before confirming and initiating phone calls.",
                introducedInPhase = 4
            )
        )
        add(
            PermissionSpec(
                permission = Manifest.permission.CALL_PHONE,
                title = "Phone Call Initiation",
                rationale = "Used in Phase 4 only after your explicit confirmation to place a call via Android telephony APIs.",
                introducedInPhase = 4
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(
                PermissionSpec(
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Notifications",
                    rationale = "Used for active foreground voice service indicators, timers, and scheduled reminders.",
                    introducedInPhase = 2
                )
            )
        }
    }
}
