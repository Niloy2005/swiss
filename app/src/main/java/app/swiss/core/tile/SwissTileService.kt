package app.swiss.core.tile

import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.swiss.MainActivity
import app.swiss.SwissApp
import app.swiss.core.navigation.Route
import app.swiss.core.settings.QuickTileAction

class SwissTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val container = (application as? SwissApp)?.container ?: return
        val action = container.settings.readSnapshot().quickTileAction
        val focusRunning = container.focusRepository.readState().running

        qsTile?.apply {
            label = action.label
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (action == QuickTileAction.FOCUS && focusRunning) "Running" else "Swiss"
            }
            state = if (action == QuickTileAction.FOCUS && focusRunning) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val container = (application as? SwissApp)?.container ?: return
        val action = container.settings.readSnapshot().quickTileAction
        val route: Route = when (action) {
            QuickTileAction.QUICK_SPEND -> Route.TxnEdit(null)
            QuickTileAction.FOCUS -> Route.Focus
            QuickTileAction.NEW_TASK -> Route.TaskEdit(null)
        }
        val intent = MainActivity.deepLinkIntent(this, route)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                action.ordinal + 700,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
