package app.swiss.feature.tasks.domain

import app.swiss.core.time.DeadlinePresets
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneOffset

class TaskBucketsTest {
    private val zone = ZoneOffset.ofHours(6)
    private val now = LocalDateTime.of(2027, 1, 10, 20, 30).toInstant(zone)

    @Test
    fun assignsTasksToCorrectBuckets() {
        val overdue = LocalDateTime.of(2027, 1, 10, 20, 0).toInstant(zone).toEpochMilli()
        val laterToday = LocalDateTime.of(2027, 1, 10, 23, 0).toInstant(zone).toEpochMilli()
        val tomorrow = LocalDateTime.of(2027, 1, 11, 9, 0).toInstant(zone).toEpochMilli()

        assertEquals(TaskBucket.OVERDUE, TaskBuckets.bucketOf(TaskBucketInput(false, overdue), now, zone))
        assertEquals(TaskBucket.TODAY, TaskBuckets.bucketOf(TaskBucketInput(false, laterToday), now, zone))
        assertEquals(TaskBucket.UPCOMING, TaskBuckets.bucketOf(TaskBucketInput(false, tomorrow), now, zone))
        assertEquals(TaskBucket.UPCOMING, TaskBuckets.bucketOf(TaskBucketInput(false, null), now, zone))
        assertEquals(TaskBucket.DONE, TaskBuckets.bucketOf(TaskBucketInput(true, overdue), now, zone))
    }

    @Test
    fun deadlinePresetsMatchWorkedExamples() {
        assertEquals(
            LocalDateTime.of(2027, 1, 10, 21, 30).toInstant(zone),
            DeadlinePresets.plusOneHour(now, zone),
        )
        val at2031 = LocalDateTime.of(2027, 1, 10, 20, 31).toInstant(zone)
        assertEquals(
            LocalDateTime.of(2027, 1, 10, 21, 35).toInstant(zone),
            DeadlinePresets.plusOneHour(at2031, zone),
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 10, 21, 0).toInstant(zone),
            DeadlinePresets.tonight(now, zone),
        )
        val at2115 = LocalDateTime.of(2027, 1, 10, 21, 15).toInstant(zone)
        assertEquals(
            LocalDateTime.of(2027, 1, 11, 21, 0).toInstant(zone),
            DeadlinePresets.tonight(at2115, zone),
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 11, 9, 0).toInstant(zone),
            DeadlinePresets.tomorrowMorning(now, zone),
        )
    }
}
