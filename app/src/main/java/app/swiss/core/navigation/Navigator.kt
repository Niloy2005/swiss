package app.swiss.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

class Navigator(initialStack: List<Route> = listOf(Route.Home)) {
    private val stack = mutableStateListOf<Route>().apply {
        addAll(initialStack.ifEmpty { listOf(Route.Home) })
    }

    var lastTransitionWasPop: Boolean by mutableStateOf(false)
        private set

    val current: Route
        get() = stack.last()

    val canPop: Boolean
        get() = stack.size > 1

    fun push(route: Route) {
        if (stack.lastOrNull() == route) return
        lastTransitionWasPop = false
        stack.add(route)
    }

    fun pop(): Boolean {
        if (stack.size <= 1) return false
        lastTransitionWasPop = true
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun snapshot(): List<Route> = stack.toList()

    companion object {
        val Saver: Saver<Navigator, List<String>> = Saver(
            save = { nav -> nav.snapshot().map(Route::encode) },
            restore = { encoded ->
                val routes = encoded.map(Route::decode).ifEmpty { listOf(Route.Home) }
                Navigator(routes)
            },
        )
    }
}

@Composable
fun rememberNavigator(initialRoute: Route = Route.Home): Navigator =
    rememberSaveable(saver = Navigator.Saver) { Navigator(listOf(initialRoute)) }
