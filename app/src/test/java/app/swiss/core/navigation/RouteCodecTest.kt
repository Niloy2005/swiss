package app.swiss.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteCodecTest {

    @Test
    fun encodesAndDecodesAllRoutes() {
        val routes = listOf(
            Route.Home,
            Route.Search,
            Route.Settings,
            Route.CustomizeHome,
            Route.Tasks,
            Route.TaskEdit(42L),
            Route.TaskEdit(null),
            Route.SplitGroup(7L),
            Route.SplitExpenseEdit(7L, 9L),
            Route.NoteEdit(3L, checklist = true),
            Route.AlarmRing("task:15"),
        )
        routes.forEach { route ->
            assertEquals(route, Route.decode(Route.encode(route)))
        }
    }
}
