package io.github.jpsutton.barklogic.ui

import io.github.jpsutton.barklogic.ui.TapAction.DoubleTap
import io.github.jpsutton.barklogic.ui.TapAction.Tap
import org.junit.Assert.assertEquals
import org.junit.Test

class TapResolverTest {
    private val resolver = TapResolver(300)

    @Test
    fun aTapIsReportedAtOnce() {
        assertEquals(Tap(1, 2), resolver.tap(1, 2, 0))
    }

    @Test
    fun twoTapsOnTheSameCellWithinTheTimeoutAreADoubleTap() {
        resolver.tap(1, 2, 0)
        assertEquals(DoubleTap(1, 2), resolver.tap(1, 2, 200))
    }

    @Test
    fun tapsOnTwoDifferentCellsAreTwoSingleTaps() {
        assertEquals(Tap(0, 0), resolver.tap(0, 0, 0))
        assertEquals(Tap(3, 3), resolver.tap(3, 3, 100))
    }

    @Test
    fun tapsOnNeighborCellsAreNotADoubleTap() {
        resolver.tap(2, 2, 0)
        assertEquals(Tap(2, 3), resolver.tap(2, 3, 50))
    }

    @Test
    fun aSecondTapAfterTheTimeoutIsANewTap() {
        resolver.tap(1, 1, 0)
        assertEquals(Tap(1, 1), resolver.tap(1, 1, 400))
    }

    @Test
    fun tapsAwayAndBackAreNotADoubleTap() {
        resolver.tap(1, 1, 0)
        resolver.tap(2, 2, 100)
        assertEquals(Tap(1, 1), resolver.tap(1, 1, 200))
    }

    @Test
    fun resetForgetsTheLastTap() {
        resolver.tap(1, 1, 0)
        resolver.reset()
        assertEquals(Tap(1, 1), resolver.tap(1, 1, 100))
    }

    @Test
    fun tripleTapOnOneCellIsDoubleThenNewTap() {
        resolver.tap(1, 1, 0)
        assertEquals(DoubleTap(1, 1), resolver.tap(1, 1, 100))
        assertEquals(Tap(1, 1), resolver.tap(1, 1, 200))
    }
}
