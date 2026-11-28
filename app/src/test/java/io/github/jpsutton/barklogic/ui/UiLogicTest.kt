package io.github.jpsutton.barklogic.ui

import io.github.jpsutton.barklogic.game.LevelBank
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLogicTest {
    @Test
    fun cellAtMapsInsideTouches() {
        assertEquals(0 to 0, BoardGeometry.cellAt(1f, 1f, 400f, 4))
        assertEquals(1 to 2, BoardGeometry.cellAt(250f, 150f, 400f, 4))
        assertEquals(3 to 3, BoardGeometry.cellAt(399f, 399f, 400f, 4))
    }

    @Test
    fun cellAtUsesSlopOutsideTheBoard() {
        assertNull(BoardGeometry.cellAt(-5f, 10f, 400f, 4))
        assertEquals(0 to 0, BoardGeometry.cellAt(-5f, 10f, 400f, 4, slopPx = 8f))
        assertEquals(3 to 3, BoardGeometry.cellAt(404f, 404f, 400f, 4, slopPx = 8f))
        assertNull(BoardGeometry.cellAt(-20f, 10f, 400f, 4, slopPx = 8f))
    }

    @Test
    fun thereIsOneGlyphPerPaletteColor() {
        assertEquals(RegionColors.PALETTE.size, PatternGlyphs.COUNT)
    }

    @Test
    fun everyRegionGetsItsOwnColor() {
        val bank = LevelBank.parse(File("../data/levels/bank.json").readText())
        for (size in bank.sizes) for (rank in bank.ranks(size)) for (level in bank.levels(size, rank).take(5)) {
            val colors = RegionColors.assign(level)
            assertEquals(size, colors.toSet().size)
            assertTrue(colors.all { it in RegionColors.PALETTE.indices })
        }
    }
}
