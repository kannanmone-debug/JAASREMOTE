package com.example

import android.content.Context
import android.view.KeyEvent
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.jaasremote.data.db.JaasDatabase
import com.example.jaasremote.data.preferences.JaasPreferencesStore
import com.example.jaasremote.data.repository.InputStudioRepository
import com.example.jaasremote.domain.connection.HardwareVolumeKeyHandler
import com.example.jaasremote.domain.connection.MacroExecutionResult
import com.example.jaasremote.domain.connection.MacroRunner
import com.example.jaasremote.domain.model.CommandResult
import com.example.jaasremote.domain.model.InputCustomAction
import com.example.jaasremote.domain.model.InputCustomButton
import com.example.jaasremote.domain.model.MacroStep
import com.example.jaasremote.domain.model.MacroStepAction
import com.example.jaasremote.domain.model.MacroTemplates
import com.example.jaasremote.domain.model.RemoteCommand
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VolumeKeysAndMacrosTest {

    private lateinit var context: Context
    private lateinit var prefs: JaasPreferencesStore
    private lateinit var db: JaasDatabase
    private lateinit var studioRepo: InputStudioRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prefs = JaasPreferencesStore(context)
        db = Room.inMemoryDatabaseBuilder(context, JaasDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        studioRepo = InputStudioRepository(db.inputStudioDao(), prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    // --- 1. Hardware Volume Key Interception ---

    @Test
    fun `hardware volume keys intercept and consume only when enabled, foreground, on Remote, and connected`() {
        // Active case: ACTION_DOWN dispatches command & consumes
        assertEquals(
            RemoteCommand.VOLUME_UP,
            HardwareVolumeKeyHandler.resolveCommand(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
        assertEquals(
            RemoteCommand.VOLUME_DOWN,
            HardwareVolumeKeyHandler.resolveCommand(
                keyCode = KeyEvent.KEYCODE_VOLUME_DOWN,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
        // ACTION_UP is consumed (no OS media bump) without dispatching a duplicate command
        assertNull(
            HardwareVolumeKeyHandler.resolveCommand(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_UP,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
        assertTrue(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_UP,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )

        // Toggle OFF -> pass through untouched
        assertFalse(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = false,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
        // Disconnected -> pass through untouched
        assertFalse(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_VOLUME_DOWN,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = false,
            ),
        )
        // Away from Remote screen (e.g. Settings) -> pass through untouched
        assertFalse(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = false,
                isTvConnected = true,
            ),
        )
        // Backgrounded -> pass through untouched
        assertFalse(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_VOLUME_UP,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = false,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
        // Non-volume key -> never intercepted
        assertFalse(
            HardwareVolumeKeyHandler.shouldConsumeEvent(
                keyCode = KeyEvent.KEYCODE_BACK,
                action = KeyEvent.ACTION_DOWN,
                usePhoneVolumeKeys = true,
                isAppForeground = true,
                isOnRemoteScreen = true,
                isTvConnected = true,
            ),
        )
    }

    // --- 2. Sequential Macro Execution, Bounds, Disconnect & Cancellation ---

    @Test
    fun `MacroRunner executes steps sequentially with clamped delays and supports Send Text`() = runBlocking {
        val events = mutableListOf<String>()
        val delays = mutableListOf<Long>()
        val steps = listOf(
            MacroStep(MacroStepAction.MUTE, delayAfterMs = 10L), // clamped to 100
            MacroStep(MacroStepAction.SEND_TEXT, text = "malayalam", delayAfterMs = 900L), // clamped to 500
            MacroStep(MacroStepAction.ENTER, delayAfterMs = 250L), // ignored after final step
        )

        val result = MacroRunner.execute(
            steps = steps,
            isStillConnected = { true },
            onCommand = { cmd ->
                events.add("CMD:${cmd.name}")
                CommandResult.Success()
            },
            onSendText = { txt ->
                events.add("TXT:$txt")
                CommandResult.Success()
            },
            delayFn = { ms ->
                delays.add(ms)
                events.add("DELAY:$ms")
            },
        )

        assertEquals(MacroExecutionResult.Completed(3), result)
        assertEquals(listOf("CMD:MUTE", "DELAY:100", "TXT:malayalam", "DELAY:500", "CMD:ENTER"), events)
        assertEquals(listOf(100L, 500L), delays)
    }

    @Test
    fun `MacroRunner rejects single-step macros and stops cleanly on disconnect`() = runBlocking {
        val invalid = MacroRunner.execute(
            steps = listOf(MacroStep(MacroStepAction.MUTE)),
            isStillConnected = { true },
            onCommand = { CommandResult.Success() },
            onSendText = { CommandResult.Success() },
            delayFn = {},
        )
        assertTrue(invalid is MacroExecutionResult.Invalid)

        var connected = true
        val executed = mutableListOf<RemoteCommand>()
        val cancelled = MacroRunner.execute(
            steps = MacroTemplates.HOME_THEN_BACK.steps,
            isStillConnected = { connected },
            onCommand = { cmd ->
                executed.add(cmd)
                connected = false // drop right after step 1
                CommandResult.Success()
            },
            onSendText = { CommandResult.Success() },
            delayFn = {},
        )
        assertTrue(cancelled is MacroExecutionResult.Cancelled)
        assertEquals(1, (cancelled as MacroExecutionResult.Cancelled).executedSteps)
        assertEquals(listOf(RemoteCommand.HOME), executed)
    }

    @Test
    fun `MacroRunner cancels cooperatively when coroutine is cancelled mid-delay`() = runBlocking {
        val enteredDelay = CompletableDeferred<Unit>()
        val executed = mutableListOf<RemoteCommand>()

        val job = launch {
            MacroRunner.execute(
                steps = listOf(
                    MacroStep(MacroStepAction.MUTE, delayAfterMs = 200L),
                    MacroStep(MacroStepAction.PLAY_PAUSE, delayAfterMs = 200L),
                ),
                isStillConnected = { true },
                onCommand = { cmd ->
                    executed.add(cmd)
                    CommandResult.Success()
                },
                onSendText = { CommandResult.Success() },
                delayFn = {
                    enteredDelay.complete(Unit)
                    CompletableDeferred<Unit>().await() // suspend until cancelled
                },
            )
        }

        enteredDelay.await()
        job.cancel(CancellationException("User navigated away"))
        job.join()

        assertTrue(job.isCancelled)
        assertEquals(listOf(RemoteCommand.MUTE), executed)
    }

    // --- 3. Non-destructive JSON persistence for Macros ---

    @Test
    fun `InputStudioRepository persists macro keys alongside legacy single-action keys`() = runBlocking {
        studioRepo.ensureBuiltInSeeded()
        val profile = studioRepo.activeProfileFlow.first()
        val macroBtn = InputCustomButton(
            id = "macro_mute_pause",
            label = MacroTemplates.MUTE_THEN_PAUSE.name,
            tapAction = InputCustomAction.MUTE,
            orderIndex = profile.customButtons.size,
            macroSteps = MacroTemplates.MUTE_THEN_PAUSE.steps,
        )
        studioRepo.saveProfile(profile.copy(customButtons = profile.customButtons + macroBtn))

        val reloaded = studioRepo.activeProfileFlow.first()
        val savedMacro = requireNotNull(reloaded.customButtons.firstOrNull { it.id == "macro_mute_pause" })
        assertTrue(savedMacro.isMacro)
        assertEquals(2, savedMacro.macroSteps.size)
        assertEquals(MacroStepAction.MUTE, savedMacro.macroSteps[0].action)
        assertEquals(MacroStepAction.PLAY_PAUSE, savedMacro.macroSteps[1].action)

        // Legacy buttons remain untouched and non-macro
        val legacy = requireNotNull(reloaded.customButtons.firstOrNull { it.id == "cbtn_back" })
        assertFalse(legacy.isMacro)
        assertEquals(InputCustomAction.BACK, legacy.tapAction)
    }
}
