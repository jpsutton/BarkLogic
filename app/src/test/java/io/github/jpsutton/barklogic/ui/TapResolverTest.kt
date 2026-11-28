package io.github.jpsutton.barklogic.ui

import io.github.jpsutton.barklogic.ui.TapAction.DoubleTap
import io.github.jpsutton.barklogic.ui.TapAction.Tap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TapResolverTest {
    private val resolver = TapResolver(300)

    @Test
    fun aLoneTapIsSingleOnlyWhenTheTimerExpires() {
        assertEquals(emptyList<TapAction>(), resolver.tap(1, 2, 0))
        assertTrue(resolver.pending)
        assertEquals(Tap(1, 2), resolver.timeout(resolver.serial))
        assertFalse(resolver.pending)
    }

    @Test
    fun twoTapsOnTheSameCellWithinTheTimeoutAreADoubleTap() {
        resolver.tap(1, 2, 0)
        val actions = resolver.tap(1, 2, 200)
        assertEquals(listOf<TapAction>(DoubleTap(1, 2)), actions)
        assertFalse(resolver.pending)
    }

    @Test
    fun tapsOnTwoDifferentCellsAreTwoSingleTaps() {
        assertEquals(emptyList<TapAction>(), resolver.tap(0, 0, 0))
        // The second tap lands on another cell: the first settles at once as a single tap.
        assertEquals(listOf<TapAction>(Tap(0, 0)), resolver.tap(3, 3, 100))
        assertEquals(Tap(3, 3), resolver.timeout(resolver.serial))
    }

    @Test
    fun tapsOnNeighborCellsAreNotADoubleTap() {
        resolver.tap(2, 2, 0)
        assertEquals(listOf<TapAction>(Tap(2, 2)), resolver.tap(2, 3, 50))
    }

    @Test
    fun aSecondTapAfterTheTimeoutIsANewTap() {
        resolver.tap(1, 1, 0)
        assertEquals(listOf<TapAction>(Tap(1, 1)), resolver.tap(1, 1, 400))
        assertTrue(resolver.pending)
    }

    @Test
    fun aStaleTimerDoesNothing() {
        resolver.tap(0, 0, 0)
        val stale = resolver.serial
        resolver.tap(0, 0, 100)
        assertNull(resolver.timeout(stale))
    }

    @Test
    fun aTimerForAReplacedTapDoesNothing() {
        resolver.tap(0, 0, 0)
        val first = resolver.serial
        resolver.tap(4, 4, 100)
        assertNull(resolver.timeout(first))
        assertEquals(Tap(4, 4), resolver.timeout(resolver.serial))
    }

    @Test
    fun flushSettlesTheWaitingTap() {
        resolver.tap(2, 1, 0)
        assertEquals(Tap(2, 1), resolver.flush())
        assertNull(resolver.flush())
        assertFalse(resolver.pending)
    }

    @Test
    fun tripleTapOnOneCellIsDoubleThenNewTap() {
        resolver.tap(1, 1, 0)
        assertEquals(listOf<TapAction>(DoubleTap(1, 1)), resolver.tap(1, 1, 100))
        assertEquals(emptyList<TapAction>(), resolver.tap(1, 1, 200))
        assertTrue(resolver.pending)
    }
}
