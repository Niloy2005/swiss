package app.swiss.feature.tasks.domain

import java.time.Instant
import java.time.ZoneId

enum class TaskPriority(val code: String, val label: String, val rank: Int) {
    LOW("low", "Low", 1),
    MEDIUM("med", "Med", 2),
    HIGH("high", "High", 3);

    companion object {
        fun fromCode(code: String?): TaskPriority =
            entries.firstOrNull { it.code == code } ?: MEDIUM
    }
}

enum class TaskBucket(val label: String) {
    OVERDUE("Overdue"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    DONE("Done"),
}

data class TaskBucketInput(
    val done: Boolean,
    val dueAtMillis: Long?,
)

object TaskBuckets {

    fun bucketOf(
        task: TaskBucketInput,
        now: Instant,
        zone: ZoneId,
    ): TaskBucket {
        if (task.done) return TaskBucket.DONE
        val dueMillis = task.dueAtMillis ?: return TaskBucket.UPCOMING
        val dueInstant = Instant.ofEpochMilli(dueMillis)
        if (dueInstant.isBefore(now)) return TaskBucket.OVERDUE

        val today = now.atZone(zone).toLocalDate()
        val dueDate = dueInstant.atZone(zone).toLocalDate()
        return if (dueDate == today) TaskBucket.TODAY else TaskBucket.UPCOMING
    }
}
