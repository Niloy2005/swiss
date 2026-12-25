package app.swiss

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.EmptyState
import app.swiss.core.designsystem.icons.SwissIcons
import app.swiss.core.navigation.SwissNavHost
import app.swiss.core.navigation.rememberNavigator
import app.swiss.core.security.BiometricGate

class MainActivity : FragmentActivity() {

    private var locked by mutableStateOf(false)
    private var backgroundedAtMillis: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
                    SwissNavHost(
                        container = container,
                        navigator = navigator,
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMillis = System.currentTimeMillis()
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
}
