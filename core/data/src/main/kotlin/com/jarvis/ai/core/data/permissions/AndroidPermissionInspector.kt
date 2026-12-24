package com.jarvis.ai.core.data.permissions

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.jarvis.ai.core.model.PermissionState

interface PermissionInspector {
    fun inspectAll(): List<PermissionState>
    fun isGranted(permission: String): Boolean
}

class AndroidPermissionInspector(
    private val context: Context
) : PermissionInspector {

    override fun inspectAll(): List<PermissionState> {
        return PermissionCatalog.allSpecs.map { spec ->
            PermissionState(
                spec = spec,
                isGranted = isGranted(spec.permission)
            )
        }
    }

    override fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }
}
