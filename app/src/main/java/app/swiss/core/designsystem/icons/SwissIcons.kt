package app.swiss.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Hand-drawn monochrome stroke icons (1.5dp on a 24dp grid, round caps).
 * Keeps APK size tiny by avoiding material-icons-extended.
 */
object SwissIcons {

    private fun strokeIcon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    // Core UI icons
    val Back: ImageVector by lazy {
        strokeIcon("Back") {
            moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
        }
    }

    val Search: ImageVector by lazy {
        strokeIcon("Search") {
            moveTo(11f, 4f)
            arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
            moveTo(16.2f, 16.2f); lineTo(20f, 20f)
        }
    }

    val Settings: ImageVector by lazy {
        strokeIcon("Settings") {
            moveTo(4f, 7f); lineTo(20f, 7f)
            moveTo(4f, 12f); lineTo(20f, 12f)
            moveTo(4f, 17f); lineTo(20f, 17f)
            moveTo(9f, 5f); lineTo(9f, 9f)
            moveTo(15f, 10f); lineTo(15f, 14f)
            moveTo(11f, 15f); lineTo(11f, 19f)
        }
    }

    val Add: ImageVector by lazy {
        strokeIcon("Add") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(5f, 12f); lineTo(19f, 12f)
        }
    }

    val Close: ImageVector by lazy {
        strokeIcon("Close") {
            moveTo(6f, 6f); lineTo(18f, 18f)
            moveTo(18f, 6f); lineTo(6f, 18f)
        }
    }

    val Check: ImageVector by lazy {
        strokeIcon("Check") {
            moveTo(5f, 12.5f); lineTo(9.5f, 17f); lineTo(19f, 7.5f)
        }
    }

    val Pin: ImageVector by lazy {
        strokeIcon("Pin") {
            moveTo(9f, 4f); lineTo(15f, 4f); lineTo(14f, 10f); lineTo(17f, 13f)
            lineTo(7f, 13f); lineTo(10f, 10f); close()
            moveTo(12f, 13f); lineTo(12f, 20f)
        }
    }

    val Eye: ImageVector by lazy {
        strokeIcon("Eye") {
            moveTo(2.5f, 12f)
            quadTo(12f, 4.5f, 21.5f, 12f)
            quadTo(12f, 19.5f, 2.5f, 12f)
            moveTo(12f, 9.5f)
            arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 9.5f)
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("EyeOff") {
            moveTo(3f, 3f); lineTo(21f, 21f)
            moveTo(4f, 12f); quadTo(12f, 6f, 20f, 12f)
            moveTo(6f, 14.5f); quadTo(12f, 18.5f, 18f, 14.5f)
        }
    }

    val ChevronRight: ImageVector by lazy {
        strokeIcon("ChevronRight") {
            moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
        }
    }

    val ArrowUp: ImageVector by lazy {
        strokeIcon("ArrowUp") {
            moveTo(12f, 19f); lineTo(12f, 5f)
            moveTo(7f, 10f); lineTo(12f, 5f); lineTo(17f, 10f)
        }
    }

    val ArrowDown: ImageVector by lazy {
        strokeIcon("ArrowDown") {
            moveTo(12f, 5f); lineTo(12f, 19f)
            moveTo(7f, 14f); lineTo(12f, 19f); lineTo(17f, 14f)
        }
    }

    // 11 Tool icons
    val Tasks: ImageVector by lazy {
        strokeIcon("Tasks") {
            moveTo(5f, 5f); lineTo(19f, 5f); lineTo(19f, 19f); lineTo(5f, 19f); close()
            moveTo(8.5f, 12.2f); lineTo(11f, 14.7f); lineTo(15.8f, 9.5f)
        }
    }

    val Habits: ImageVector by lazy {
        strokeIcon("Habits") {
            moveTo(5f, 17f); lineTo(5f, 13f)
            moveTo(10f, 17f); lineTo(10f, 9f)
            moveTo(15f, 17f); lineTo(15f, 11f)
            moveTo(20f, 17f); lineTo(20f, 6f)
            moveTo(3f, 20f); lineTo(21f, 20f)
        }
    }

    val Focus: ImageVector by lazy {
        strokeIcon("Focus") {
            moveTo(12f, 4f)
            arcTo(8f, 8f, 0f, true, true, 11.99f, 4f)
            moveTo(12f, 8f); lineTo(12f, 12f); lineTo(15f, 14f)
        }
    }

    val Countdowns: ImageVector by lazy {
        strokeIcon("Countdowns") {
            moveTo(6f, 4f); lineTo(18f, 4f)
            moveTo(6f, 20f); lineTo(18f, 20f)
            moveTo(7f, 4f); lineTo(12f, 11.5f); lineTo(17f, 4f)
            moveTo(7f, 20f); lineTo(12f, 12.5f); lineTo(17f, 20f)
        }
    }

    val Spend: ImageVector by lazy {
        strokeIcon("Spend") {
            moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 18f); lineTo(4f, 18f); close()
            moveTo(4f, 10f); lineTo(20f, 10f)
            moveTo(8f, 14.5f); lineTo(11f, 14.5f)
        }
    }

    val Split: ImageVector by lazy {
        strokeIcon("Split") {
            moveTo(12f, 4f); lineTo(12f, 20f)
            moveTo(4f, 9f); lineTo(9f, 9f)
            moveTo(15f, 9f); lineTo(20f, 9f)
            moveTo(4f, 15f); lineTo(9f, 15f)
            moveTo(15f, 15f); lineTo(20f, 15f)
        }
    }

    val Subscriptions: ImageVector by lazy {
        strokeIcon("Subscriptions") {
            moveTo(6f, 9f); lineTo(18f, 9f)
            moveTo(15f, 6f); lineTo(18f, 9f); lineTo(15f, 12f)
            moveTo(18f, 15f); lineTo(6f, 15f)
            moveTo(9f, 12f); lineTo(6f, 15f); lineTo(9f, 18f)
        }
    }

    val Notes: ImageVector by lazy {
        strokeIcon("Notes") {
            moveTo(6f, 4f); lineTo(18f, 4f); lineTo(18f, 20f); lineTo(6f, 20f); close()
            moveTo(9f, 9f); lineTo(15f, 9f)
            moveTo(9f, 12.5f); lineTo(15f, 12.5f)
            moveTo(9f, 16f); lineTo(13f, 16f)
        }
    }

    val Qr: ImageVector by lazy {
        strokeIcon("Qr") {
            moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
            moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
            moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
            moveTo(14f, 14f); lineTo(17f, 14f); lineTo(17f, 17f)
            moveTo(20f, 17f); lineTo(20f, 20f); lineTo(14f, 20f)
        }
    }

    val Calculators: ImageVector by lazy {
        strokeIcon("Calculators") {
            moveTo(5f, 3.5f); lineTo(19f, 3.5f); lineTo(19f, 20.5f); lineTo(5f, 20.5f); close()
            moveTo(8f, 7f); lineTo(16f, 7f)
            moveTo(8.5f, 11.5f); lineTo(10.5f, 11.5f)
            moveTo(13.5f, 11.5f); lineTo(15.5f, 11.5f)
            moveTo(8.5f, 15.5f); lineTo(10.5f, 15.5f)
            moveTo(13.5f, 15.5f); lineTo(15.5f, 15.5f)
        }
    }

    val Vault: ImageVector by lazy {
        strokeIcon("Vault") {
            moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
            moveTo(8.5f, 11f); lineTo(8.5f, 8f)
            arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 8f)
            lineTo(15.5f, 11f)
            moveTo(12f, 14.5f); lineTo(12f, 16.8f)
        }
    }

    val Tally: ImageVector by lazy {
        strokeIcon("Tally") {
            moveTo(5.5f, 6f); lineTo(5.5f, 18f)
            moveTo(9.5f, 6f); lineTo(9.5f, 18f)
            moveTo(13.5f, 6f); lineTo(13.5f, 18f)
            moveTo(17.5f, 6f); lineTo(17.5f, 18f)
            moveTo(4f, 16f); lineTo(20f, 8f)
        }
    }
}
