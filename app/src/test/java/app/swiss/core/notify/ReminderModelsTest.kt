package app.swiss.core.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderModelsTest {

    @Test
    fun encodesAndDecodesReminderKey() {
        val keys = listOf(
            ReminderKey(ReminderSource.TASK, 42L),
            ReminderKey(ReminderSource.SUBSCRIPTION, 7L),
            ReminderKey(ReminderSource.FOCUS, 1L),
        )
        keys.forEach { key ->
            assertEquals(key, ReminderKey.decode(key.encode()))
            assertTrue(key.requestCode() >= 0)
            assertNotEquals(key.requestCode(), key.autoSilenceRequestCode())
        }
        assertNull(ReminderKey.decode("invalid"))
        assertNull(ReminderKey.decode("unknown:12"))
        assertNull(ReminderKey.decode("task:abc"))
    }

    @Test
    fun distinctSourcesWithSameIdProduceDistinctRequestCodes() {
        val taskKey = ReminderKey(ReminderSource.TASK, 1L)
        val subKey = ReminderKey(ReminderSource.SUBSCRIPTION, 1L)
        val focusKey = ReminderKey(ReminderSource.FOCUS, 1L)

        assertNotEquals(taskKey.requestCode(), subKey.requestCode())
        assertNotEquals(taskKey.requestCode(), focusKey.requestCode())
        assertNotEquals(subKey.requestCode(), focusKey.requestCode())
    }

    @Test
    fun calculatesNextSnoozeMillisPerSource() {
        val now = 1_700_000_000_000L
        assertEquals(
            now + 15L * 60_000L,
            ReminderSnoozeMath.nextSnoozeMillis(now, ReminderSource.TASK, defaultSnoozeMinutes = 15),
        )
        assertEquals(
            now + 24L * 60L * 60_000L,
            ReminderSnoozeMath.nextSnoozeMillis(now, ReminderSource.SUBSCRIPTION, defaultSnoozeMinutes = 15),
        )
        assertEquals(
            now + 5L * 60_000L,
            ReminderSnoozeMath.nextSnoozeMillis(now, ReminderSource.FOCUS, defaultSnoozeMinutes = 5),
        )
    }
}
