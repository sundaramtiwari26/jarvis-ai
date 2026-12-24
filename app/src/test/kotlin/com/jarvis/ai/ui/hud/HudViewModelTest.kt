package com.jarvis.ai.ui.hud

import android.Manifest
import com.jarvis.ai.core.data.permissions.PermissionInspector
import com.jarvis.ai.core.data.preferences.UserPreferencesRepository
import com.jarvis.ai.core.model.AssistantLanguage
import com.jarvis.ai.core.model.AssistantStatus
import com.jarvis.ai.core.model.MessageRole
import com.jarvis.ai.core.model.PermissionSpec
import com.jarvis.ai.core.model.PermissionState
import com.jarvis.ai.core.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HudViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `emergencyStop resets status to IDLE and logs system entry`() = runTest {
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(granted = emptySet()),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.previewHudStatus(AssistantStatus.EXECUTING)
        testDispatcher.scheduler.advanceUntilIdle()
        assertEquals(AssistantStatus.EXECUTING, viewModel.uiState.value.status)

        viewModel.emergencyStop()
        testDispatcher.scheduler.advanceUntilIdle()

        assertEquals(AssistantStatus.IDLE, viewModel.uiState.value.status)
        val lastMessage = viewModel.uiState.value.messages.last()
        assertEquals(MessageRole.SYSTEM, lastMessage.role)
        assertEquals("EMERGENCY STOP", lastMessage.tag)
    }

    @Test
    fun `microphone tap requests RECORD_AUDIO when permission missing`() = runTest {
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(granted = emptySet()),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        var requested = false
        viewModel.onMicrophoneButtonTapped { requested = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(requested)
        assertEquals("PERMISSION", viewModel.uiState.value.messages.last().tag)
    }

    @Test
    fun `microphone tap verifies readiness without prompting when RECORD_AUDIO granted`() = runTest {
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        var requested = false
        viewModel.onMicrophoneButtonTapped { requested = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(requested)
        assertEquals("AUDIO READY", viewModel.uiState.value.messages.last().tag)
    }

    @Test
    fun `submitTextInput handles status diagnostic accurately`() = runTest {
        val viewModel = HudViewModel(
            preferencesRepository = FakeUserPreferencesRepository(),
            permissionInspector = FakePermissionInspector(setOf(Manifest.permission.RECORD_AUDIO)),
            clock = { 1_700_000_000_000L }
        )

        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.submitTextInput("status")
        testDispatcher.scheduler.advanceUntilIdle()

        val last = viewModel.uiState.value.messages.last()
        assertEquals(MessageRole.JARVIS, last.role)
        assertTrue(last.content.contains("1/2 optional permissions"))
    }
}

private class FakeUserPreferencesRepository : UserPreferencesRepository {
    private val state = MutableStateFlow(UserPreferences())
    override val preferences: Flow<UserPreferences> = state

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun setPreferredLanguage(language: AssistantLanguage) {
        state.value = state.value.copy(preferredLanguage = language)
    }

    override suspend fun setSpeechSpeed(speed: Float) {
        state.value = state.value.copy(speechSpeed = speed)
    }

    override suspend fun setHudGridEnabled(enabled: Boolean) {
        state.value = state.value.copy(hudGridEnabled = enabled)
    }
}

private class FakePermissionInspector(
    private val granted: Set<String>
) : PermissionInspector {
    private val specs = listOf(
        PermissionSpec(
            permission = Manifest.permission.RECORD_AUDIO,
            title = "Microphone Access",
            rationale = "Voice recognition",
            introducedInPhase = 2
        ),
        PermissionSpec(
            permission = Manifest.permission.READ_CONTACTS,
            title = "Contacts Access",
            rationale = "Contact lookup",
            introducedInPhase = 4
        )
    )

    override fun inspectAll(): List<PermissionState> =
        specs.map { PermissionState(it, it.permission in granted) }

    override fun isGranted(permission: String): Boolean = permission in granted
}
