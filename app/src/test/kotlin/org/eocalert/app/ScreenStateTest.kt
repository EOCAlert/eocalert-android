package org.eocalert.app

import org.eocalert.app.ScreenState.Companion.LONG_ABSENCE
import org.eocalert.app.ScreenState.Screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenStateTest {
    private val home = "https://alerts.yourmunicipality.example/"
    private val state = ScreenState(home)

    @Test
    fun `shows the splash until there is a page`() {
        assertEquals(Screen.SPLASH, state.screen)
        state.pageShown(home)
        assertEquals(Screen.PAGE, state.screen)
    }

    @Test
    fun `a page that fails can be tried again`() {
        assertFalse(state.pageFailed("${home}eoc/", isForm = false))
        assertEquals(Screen.OFFLINE, state.screen)
        assertEquals("${home}eoc/", state.retryAddress)
    }

    @Test
    fun `a form that fails is never sent again, and the person is warned`() {
        state.pageShown("${home}eoc/")
        assertTrue(state.pageFailed("${home}eoc/send/", isForm = true))
        assertEquals(Screen.OFFLINE, state.screen)
        assertEquals("${home}eoc/", state.retryAddress)
    }

    @Test
    fun `keeps the page after a short absence`() {
        state.pageShown(home)
        state.appLeft(now = 1_000)
        assertFalse(state.appReturned(now = 1_000 + LONG_ABSENCE - 1))
        assertEquals(Screen.PAGE, state.screen)
    }

    @Test
    fun `starts again after a long absence`() {
        state.pageShown(home)
        state.appLeft(now = 1_000)
        assertTrue(state.appReturned(now = 1_000 + LONG_ABSENCE))
        assertEquals(Screen.SPLASH, state.screen)
    }

    @Test
    fun `counts each absence separately`() {
        state.pageShown(home)
        state.appLeft(now = 0)
        state.appReturned(now = 1)
        assertFalse(state.appReturned(now = LONG_ABSENCE * 2))
    }
}
