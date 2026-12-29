package com.example

import com.example.jaasremote.ui.screens.settings.SettingsBackStack
import com.example.jaasremote.ui.screens.settings.SettingsDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsNavigationTest {

    @Test
    fun rootPopReturnsNullToExitSettings() {
        val stack = SettingsBackStack()
        assertEquals(SettingsDestination.ROOT, stack.current)
        assertFalse(stack.canPopInsideSettings)
        assertNull(stack.popSingleStep())
        assertEquals(SettingsDestination.ROOT, stack.current)
    }

    @Test
    fun singleSubScreenPopsBackToSettingsRoot() {
        val stack = SettingsBackStack()
        stack.navigate(SettingsDestination.TV_CONNECTION)
        assertEquals(2, stack.depth)
        assertTrue(stack.canPopInsideSettings)

        val afterPop = stack.popSingleStep()
        assertEquals(SettingsDestination.ROOT, afterPop)
        assertEquals(SettingsDestination.ROOT, stack.current)
        assertFalse(stack.canPopInsideSettings)

        assertNull(stack.popSingleStep())
    }

    @Test
    fun nestedSubScreensPopExactlyOneLevelAtATime() {
        val stack = SettingsBackStack()
        stack.navigate(SettingsDestination.THEMES_BACKGROUND)
        stack.navigate(SettingsDestination.CONTROLS_HAPTICS)
        assertEquals(
            listOf(
                SettingsDestination.ROOT,
                SettingsDestination.THEMES_BACKGROUND,
                SettingsDestination.CONTROLS_HAPTICS,
            ),
            stack.entries(),
        )

        assertEquals(SettingsDestination.THEMES_BACKGROUND, stack.popSingleStep())
        assertEquals(SettingsDestination.ROOT, stack.popSingleStep())
        assertNull(stack.popSingleStep())
    }

    @Test
    fun duplicateConsecutiveNavigateDoesNotDoublePush() {
        val stack = SettingsBackStack()
        stack.navigate(SettingsDestination.BLUETOOTH_REMOTE)
        stack.navigate(SettingsDestination.BLUETOOTH_REMOTE)
        assertEquals(2, stack.depth)
        assertEquals(SettingsDestination.ROOT, stack.popSingleStep())
    }

    @Test
    fun navigatingToRootClearsNestedStack() {
        val stack = SettingsBackStack()
        stack.navigate(SettingsDestination.TV_CONNECTION)
        stack.navigate(SettingsDestination.CONTROLS_HAPTICS)
        stack.navigate(SettingsDestination.ROOT)
        assertEquals(1, stack.depth)
        assertEquals(SettingsDestination.ROOT, stack.current)
    }

    @Test
    fun allSettingsDestinationsHaveUniqueNonBlankRoutesAndTitles() {
        val destinations = SettingsDestination.entries
        assertEquals(5, destinations.size)
        val routes = destinations.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertTrue(routes.all { it.isNotBlank() })
        assertTrue(destinations.all { it.title.isNotBlank() })
    }
}
