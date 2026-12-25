package app.swiss.core.link

import java.time.Instant

interface TaskSink {
    suspend fun createTask(
        title: String,
        notes: String? = null,
        dueAt: Instant? = null,
    ): Long
}
