package app.swiss

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.navigation.Route
import app.swiss.core.navigation.SwissNavHost
import app.swiss.core.navigation.rememberNavigator
import app.swiss.core.security.BiometricGate
import app.swiss.feature.notes.data.NoteEntity
import app.swiss.feature.notes.data.NoteTint
import app.swiss.feature.notes.data.NoteType
import app.swiss.feature.widgets.WidgetUpdater
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var locked by mutableStateOf(false)
    private var backgroundedAtMillis: Long = 0L
    private var pendingDeepLinkRoute by mutableStateOf<Route?>(null)
    private var pendingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        val container = (application as SwissApp).container
        val initialSettings = container.settings.readSnapshot()
        if (initialSettings.appLockEnabled && BiometricGate.canAuthenticate(this)) {
            locked = true
            promptUnlock()
        }

        setContent {
            val snapshot by container.settings.snapshotFlow.collectAsStateWithLifecycle(
                initialValue = initialSettings,
            )
            val scope = rememberCoroutineScope()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setRecentsScreenshotEnabled(!snapshot.appLockEnabled)
            }

            SwissTheme(
                palette = snapshot.palette,
                mode = snapshot.themeMode,
            ) {
                val isDark = SwissTheme.colors.isDark
                LaunchedEffect(isDark) {
                    val style = if (isDark) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                LaunchedEffect(locked) {
                    if (locked) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                if (locked) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SwissTheme.colors.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyState(
                            icon = SwissIcons.Vault,
                            title = "Swiss is locked",
                            subtitle = "Authenticate to unlock your workspace.",
                            actionLabel = "Unlock",
                            onAction = { promptUnlock() },
                        )
                    }
                } else {
                    val navigator = rememberNavigator()

                    // Consume queued deep-link route only after App Lock is cleared
                    val targetRoute = pendingDeepLinkRoute
                    LaunchedEffect(targetRoute) {
                        if (targetRoute != null) {
                            navigator.push(targetRoute)
                            pendingDeepLinkRoute = null
                        }
                    }

                    SwissNavHost(
                        container = container,
                        navigator = navigator,
                    )

                    val shared = pendingSharedText
                    if (shared != null) {
                        val colors = SwissTheme.colors
                        AlertDialog(
                            onDismissRequest = { pendingSharedText = null },
                            containerColor = colors.surface,
                            titleContentColor = colors.ink,
                            textContentColor = colors.inkMuted,
                            title = { Text("Share to Swiss", style = SwissTheme.typography.headline) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = shared,
                                        style = SwissTheme.typography.bodySmall,
                                        color = colors.inkMuted,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    InkButton(
                                        text = "Save as Note",
                                        onClick = {
                                            pendingSharedText = null
                                            scope.launch {
                                                val now = container.clock.millis()
                                                val id = container.notesRepository.saveNote(
                                                    NoteEntity(
                                                        title = shared.lineSequence().firstOrNull().orEmpty().take(48),
                                                        body = shared,
                                                        typeCode = NoteType.NOTE.code,
                                                        tintCode = NoteTint.NONE.code,
                                                        createdAt = now,
                                                        updatedAt = now,
                                                    ),
                                                )
                                                navigator.push(Route.NoteEdit(id, false))
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    InkButton(
                                        text = "Add as Task",
                                        style = InkButtonStyle.OUTLINE,
                                        onClick = {
                                            pendingSharedText = null
                                            scope.launch {
                                                val firstLine = shared.lineSequence().firstOrNull().orEmpty().take(80).ifBlank { "Shared task" }
                                                val rest = if (shared.length > firstLine.length) shared else null
                                                container.taskRepository.createTask(firstLine, rest, null)
                                                navigator.push(Route.Tasks)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    InkButton(
                                        text = "Generate QR",
                                        style = InkButtonStyle.OUTLINE,
                                        onClick = {
                                            pendingSharedText = null
                                            container.pendingQrPayload = shared
                                            navigator.push(Route.Qr)
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                InkButton("Cancel", onClick = { pendingSharedText = null }, style = InkButtonStyle.TEXT)
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_DEEP_LINK -> {
                val raw = intent.getStringExtra(EXTRA_ROUTE)
                if (!raw.isNullOrBlank()) {
                    pendingDeepLinkRoute = Route.decode(raw)
                }
            }
            Intent.ACTION_SEND -> {
                if (intent.type == "text/plain") {
                    val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                    if (!shared.isNullOrEmpty()) {
                        pendingSharedText = shared
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMillis = System.currentTimeMillis()
        WidgetUpdater.refreshAll(this)
    }

    override fun onStart() {
        super.onStart()
        val container = (application as SwissApp).container
        val snap = container.settings.readSnapshot()
        if (snap.appLockEnabled && backgroundedAtMillis > 0L && BiometricGate.canAuthenticate(this)) {
            val elapsedSec = (System.currentTimeMillis() - backgroundedAtMillis) / 1000L
            if (elapsedSec >= snap.appLockTimeoutSec) {
                locked = true
                promptUnlock()
            }
        }
        backgroundedAtMillis = 0L
    }

    private fun promptUnlock() {
        BiometricGate.authenticate(
            activity = this,
            title = "Unlock Swiss",
            subtitle = "Verify your identity",
            onSuccess = { locked = false },
            onError = { /* Keep locked; user can tap Unlock */ },
        )
    }

    companion object {
        const val ACTION_DEEP_LINK = "app.swiss.action.DEEP_LINK"
        const val EXTRA_ROUTE = "extra_route"

        fun deepLinkIntent(context: Context, route: Route): Intent =
            Intent(context, MainActivity::class.java).apply {
                action = ACTION_DEEP_LINK
                putExtra(EXTRA_ROUTE, Route.encode(route))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
    }
}
