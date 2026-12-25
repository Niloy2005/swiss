package app.swiss.core.settings

import app.swiss.feature.home.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {

    @Test
    fun decodeIgnoresUnknownCodesAndAppendsMissingTools() {
        val layout = HomeLayout.decode(
            orderCsv = "notes,bogus_tool,tasks",
            pinnedCsv = "notes,unknown",
            hiddenCsv = "qr,not_real",
        )
        assertEquals(ToolId.NOTES, layout.order[0])
        assertEquals(ToolId.TASKS, layout.order[1])
        assertEquals(ToolId.entries.size, layout.order.size)
        assertEquals(listOf(ToolId.NOTES), layout.pinned)
        assertEquals(setOf(ToolId.QR), layout.hidden)
    }

    @Test
    fun togglePinEnforcesMaxThreePinnedTools() {
        val initial = HomeLayout(
            pinned = listOf(ToolId.TASKS, ToolId.SPEND, ToolId.NOTES),
        )
        val (unchanged, allowed) = initial.togglePin(ToolId.HABITS)
        assertFalse(allowed)
        assertEquals(initial.pinned, unchanged.pinned)

        val (unpinned, okUnpin) = initial.togglePin(ToolId.NOTES)
        assertTrue(okUnpin)
        assertEquals(listOf(ToolId.TASKS, ToolId.SPEND), unpinned.pinned)

        val (repinned, okRepin) = unpinned.togglePin(ToolId.HABITS)
        assertTrue(okRepin)
        assertEquals(listOf(ToolId.TASKS, ToolId.SPEND, ToolId.HABITS), repinned.pinned)
    }

    @Test
    fun hidingPinnedToolRemovesItFromPinned() {
        val initial = HomeLayout(pinned = listOf(ToolId.TASKS, ToolId.SPEND))
        val updated = initial.toggleHidden(ToolId.TASKS)
        assertTrue(ToolId.TASKS in updated.hidden)
        assertFalse(ToolId.TASKS in updated.pinned)
    }
}
