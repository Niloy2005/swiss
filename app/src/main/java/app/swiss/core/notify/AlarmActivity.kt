package app.swiss.core.notify

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.swiss.SwissApp
import app.swiss.core.designsystem.SwissTheme
import app.swiss.core.designsystem.components.InkButton
import app.swiss.core.designsystem.components.InkButtonStyle
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenWindow()
        enableEdgeToEdge()

        val key = ReminderKey.decode(intent.getStringExtra(ReminderReceiver.EXTRA_KEY))
        val title = intent.getStringExtra(ReminderReceiver.EXTRA_TITLE).orEmpty().ifBlank { "Alarm" }
        val text = intent.getStringExtra(ReminderReceiver.EXTRA_TEXT).orEmpty()

        val container = (application as SwissApp).container
        val snapshot = container.settings.readSnapshot()

        setContent {
            SwissTheme(
                palette = snapshot.palette,
                mode = snapshot.themeMode,
            ) {
                BackHandler(enabled = true) {
                    // Require explicit Dismiss or Snooze while alarm is ringing
                }
                AlarmRingContent(
                    title = title,
                    subtitle = text,
                    snoozeMinutes = snapshot.snoozeMinutes,
                    isSubscription = key?.source == ReminderSource.SUBSCRIPTION,
                    onDismiss = {
                        AlarmRinger.stop()
                        if (key != null) {
                            sendBroadcast(ReminderReceiver.dismissIntent(this, key, title, text))
                        }
                        finish()
                    },
                    onSnooze = {
                        AlarmRinger.stop()
                        if (key != null) {
                            sendBroadcast(ReminderReceiver.snoozeIntent(this, key, title, text))
                        }
                        finish()
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            AlarmRinger.stop()
        }
        super.onDestroy()
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    companion object {
        fun createIntent(
            context: Context,
            key: ReminderKey,
            title: String,
            text: String,
        ): Intent = Intent(context, AlarmActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
            putExtra(ReminderReceiver.EXTRA_KEY, key.encode())
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_TEXT, text)
        }
    }
}

@Composable
private fun AlarmRingContent(
    title: String,
    subtitle: String,
    snoozeMinutes: Int,
    isSubscription: Boolean,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit,
) {
    val colors = SwissTheme.colors
    val timeText = remember {
        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
    }
    val snoozeLabel = if (isSubscription) "Snooze 1 day" else "Snooze ${snoozeMinutes}m"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "SWISS ALARM",
            style = SwissTheme.typography.label,
            color = colors.inkMuted,
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timeText,
                style = SwissTheme.typography.numeralLarge,
                color = colors.ink,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = SwissTheme.typography.display,
                color = colors.ink,
                textAlign = TextAlign.Center,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = SwissTheme.typography.body,
                    color = colors.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            InkButton(
                text = "Dismiss",
                onClick = onDismiss,
                style = InkButtonStyle.FILLED,
                modifier = Modifier.fillMaxWidth(),
            )
            InkButton(
                text = snoozeLabel,
                onClick = onSnooze,
                style = InkButtonStyle.OUTLINE,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
