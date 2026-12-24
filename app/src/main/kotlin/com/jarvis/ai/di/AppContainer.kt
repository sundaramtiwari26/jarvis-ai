package com.jarvis.ai.di

import android.content.Context
import com.jarvis.ai.core.data.permissions.AndroidPermissionInspector
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.DataStoreUserPreferencesRepository
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository

interface AppContainer {
    val userPreferencesRepository: UserPreferencesRepository
    val permissionInspector: PermissionInspector
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext = context.applicationContext

    override val userPreferencesRepository: UserPreferencesRepository by lazy {
        DataStoreUserPreferencesRepository(appContext)
    }

    override val permissionInspector: PermissionInspector by lazy {
        AndroidPermissionInspector(appContext)
    }
}
