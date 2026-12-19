package io.mmaltsev.vkeducation.presentation.appdetails

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotViewerStateTest {

    private val screenshots = listOf("url-1", "url-2", "url-3", "url-4")

    @Test
    fun create_opensRequestedScreenshot() {
        val state = ScreenshotViewerState.create(screenshots, 1)!!

        assertEquals(1, state.selectedIndex)
        assertEquals("url-2", state.currentUrl)
        assertEquals(4, state.count)
    }

    @Test
    fun create_rejectsInvalidIndex() {
        assertNull(ScreenshotViewerState.create(screenshots, -1))
        assertNull(ScreenshotViewerState.create(screenshots, 4))
        assertNull(ScreenshotViewerState.create(emptyList(), 0))
    }

    @Test
    fun middleScreenshot_hasBothDirectionsEnabled() {
        val state = ScreenshotViewerState.create(screenshots, 1)!!

        assertTrue(state.canGoPrevious)
        assertTrue(state.canGoNext)
    }

    @Test
    fun firstScreenshot_previousDisabled_nextMovesForward() {
        val state = ScreenshotViewerState.create(screenshots, 0)!!

        assertFalse(state.canGoPrevious)
        assertTrue(state.canGoNext)
        assertEquals(state, state.previous())
        assertEquals(1, state.next().selectedIndex)
    }

    @Test
    fun lastScreenshot_nextDisabled_previousMovesBack() {
        val state = ScreenshotViewerState.create(screenshots, 3)!!

        assertTrue(state.canGoPrevious)
        assertFalse(state.canGoNext)
        assertEquals(state, state.next())
        assertEquals(2, state.previous().selectedIndex)
    }

    @Test
    fun singleScreenshot_bothDirectionsDisabled() {
        val state = ScreenshotViewerState.create(listOf("only"), 0)!!

        assertEquals(1, state.count)
        assertFalse(state.canGoPrevious)
        assertFalse(state.canGoNext)
        assertEquals(state, state.previous())
        assertEquals(state, state.next())
    }

    @Test
    fun transitions_walkThroughAllScreenshotsWithoutGoingOutOfBounds() {
        var state = ScreenshotViewerState.create(screenshots, 0)!!

        assertEquals("url-1", state.currentUrl)
        state = state.next()
        assertEquals("url-2", state.currentUrl)
        state = state.next()
        assertEquals("url-3", state.currentUrl)
        state = state.next()
        assertEquals("url-4", state.currentUrl)
        state = state.next()
        assertEquals("url-4", state.currentUrl)

        state = state.previous()
        assertEquals("url-3", state.currentUrl)
        state = state.previous()
        state = state.previous()
        state = state.previous()
        assertEquals("url-1", state.currentUrl)
    }
}
