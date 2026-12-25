package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight bundled Material-style vector icons replacing the ~15 MB
 * material-icons-extended dependency for minimal APK size and low RAM usage.
 */
object ArenaIcons {

    val Shield: ImageVector by lazy {
        icon("Shield") {
            moveTo(12f, 2f)
            lineTo(4f, 5.5f)
            verticalLineTo(11f)
            curveTo(4f, 16.05f, 7.41f, 20.74f, 12f, 22f)
            curveTo(16.59f, 20.74f, 20f, 16.05f, 20f, 11f)
            verticalLineTo(5.5f)
            close()
        }
    }

    val ShieldOutlined: ImageVector by lazy {
        outlinedIcon("ShieldOutlined") {
            moveTo(12f, 2.5f)
            lineTo(4.5f, 5.8f)
            verticalLineTo(11f)
            curveTo(4.5f, 15.6f, 7.7f, 19.9f, 12f, 21.2f)
            curveTo(16.3f, 19.9f, 19.5f, 15.6f, 19.5f, 11f)
            verticalLineTo(5.8f)
            close()
        }
    }

    val Dns: ImageVector by lazy {
        icon("Dns") {
            // Top bar
            moveTo(4f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(7f, 6f); horizontalLineTo(9f); verticalLineTo(8f); horizontalLineTo(7f); close()
            // Bottom bar
            moveTo(4f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(7f, 16f); horizontalLineTo(9f); verticalLineTo(18f); horizontalLineTo(7f); close()
        }
    }

    val DnsOutlined: ImageVector by lazy {
        outlinedIcon("DnsOutlined") {
            moveTo(4f, 4.5f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(4f); close()
            moveTo(4f, 14f); horizontalLineTo(20f); verticalLineTo(19.5f); horizontalLineTo(4f); close()
            moveTo(7.5f, 7.25f); lineTo(8.5f, 7.25f)
            moveTo(7.5f, 16.75f); lineTo(8.5f, 16.75f)
        }
    }

    val NetworkCheck: ImageVector by lazy {
        outlinedIcon("NetworkCheck") {
            moveTo(3f, 16f); lineTo(8f, 11f); lineTo(12f, 14.5f); lineTo(17f, 8.5f); lineTo(21f, 11f)
            moveTo(4f, 20f); horizontalLineTo(20f)
        }
    }

    val Power: ImageVector by lazy {
        outlinedIcon("Power", strokeWidth = 2.4f) {
            moveTo(12f, 3f); verticalLineTo(11f)
            moveTo(17.5f, 6.2f)
            arcTo(7.5f, 7.5f, 0f, true, true, 6.5f, 6.2f)
        }
    }

    val Sparkle: ImageVector by lazy {
        icon("Sparkle") {
            moveTo(12f, 2f)
            lineTo(14.6f, 9.4f)
            lineTo(22f, 12f)
            lineTo(14.6f, 14.6f)
            lineTo(12f, 22f)
            lineTo(9.4f, 14.6f)
            lineTo(2f, 12f)
            lineTo(9.4f, 9.4f)
            close()
        }
    }

    val Gamepad: ImageVector by lazy {
        outlinedIcon("Gamepad") {
            moveTo(6.5f, 7f)
            horizontalLineTo(17.5f)
            curveTo(19.8f, 7f, 21.5f, 9.2f, 21.2f, 12f)
            lineTo(20.6f, 16.5f)
            curveTo(20.3f, 18.2f, 18.6f, 19f, 17f, 17.8f)
            lineTo(14.8f, 16f)
            horizontalLineTo(9.2f)
            lineTo(7f, 17.8f)
            curveTo(5.4f, 19f, 3.7f, 18.2f, 3.4f, 16.5f)
            lineTo(2.8f, 12f)
            curveTo(2.5f, 9.2f, 4.2f, 7f, 6.5f, 7f)
            close()
            moveTo(7f, 11.5f); horizontalLineTo(10f)
            moveTo(8.5f, 10f); verticalLineTo(13f)
            moveTo(15.5f, 10.7f); lineTo(15.6f, 10.7f)
            moveTo(17.2f, 12.3f); lineTo(17.3f, 12.3f)
        }
    }

    val Speed: ImageVector by lazy {
        outlinedIcon("Speed") {
            moveTo(4.5f, 17f)
            arcTo(8f, 8f, 0f, true, true, 19.5f, 17f)
            moveTo(12f, 14f)
            lineTo(16.2f, 9.8f)
        }
    }

    val Error: ImageVector by lazy {
        outlinedIcon("Error") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
            moveTo(12f, 8f); verticalLineTo(12.5f)
            moveTo(12f, 16f); lineTo(12.01f, 16f)
        }
    }

    val Wifi: ImageVector by lazy {
        outlinedIcon("Wifi") {
            moveTo(2.5f, 9f)
            curveTo(8f, 4f, 16f, 4f, 21.5f, 9f)
            moveTo(5.8f, 12.5f)
            curveTo(9.4f, 9.2f, 14.6f, 9.2f, 18.2f, 12.5f)
            moveTo(9.2f, 16f)
            curveTo(10.8f, 14.5f, 13.2f, 14.5f, 14.8f, 16f)
            moveTo(12f, 19f); lineTo(12.01f, 19f)
        }
    }

    val Globe: ImageVector by lazy {
        outlinedIcon("Globe") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
            moveTo(3.5f, 12f); horizontalLineTo(20.5f)
            moveTo(12f, 3f)
            curveTo(15f, 6.2f, 15f, 17.8f, 12f, 21f)
            moveTo(12f, 3f)
            curveTo(9f, 6.2f, 9f, 17.8f, 12f, 21f)
        }
    }

    val History: ImageVector by lazy {
        outlinedIcon("History") {
            moveTo(4f, 12f)
            arcTo(8f, 8f, 0f, true, true, 12f, 20f)
            moveTo(4f, 12f); lineTo(2.5f, 9.5f)
            moveTo(4f, 12f); lineTo(6.5f, 10f)
            moveTo(12f, 7.5f); verticalLineTo(12f); lineTo(15f, 14f)
        }
    }

    val Router: ImageVector by lazy {
        outlinedIcon("Router") {
            moveTo(3.5f, 13f); horizontalLineTo(20.5f); verticalLineTo(19f); horizontalLineTo(3.5f); close()
            moveTo(7f, 16f); lineTo(7.05f, 16f)
            moveTo(11f, 16f); lineTo(11.05f, 16f)
            moveTo(16.5f, 13f); verticalLineTo(7f)
            moveTo(13f, 8f); curveTo(15f, 6f, 18f, 6f, 20f, 8f)
        }
    }

    val Apps: ImageVector by lazy {
        icon("Apps") {
            moveTo(4f, 4f); horizontalLineTo(9f); verticalLineTo(9f); horizontalLineTo(4f); close()
            moveTo(10f, 4f); horizontalLineTo(15f); verticalLineTo(9f); horizontalLineTo(10f); close()
            moveTo(16f, 4f); horizontalLineTo(20f); verticalLineTo(9f); horizontalLineTo(16f); close()
            moveTo(4f, 10f); horizontalLineTo(9f); verticalLineTo(15f); horizontalLineTo(4f); close()
            moveTo(10f, 10f); horizontalLineTo(15f); verticalLineTo(15f); horizontalLineTo(10f); close()
            moveTo(16f, 10f); horizontalLineTo(20f); verticalLineTo(15f); horizontalLineTo(16f); close()
            moveTo(4f, 16f); horizontalLineTo(9f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(10f, 16f); horizontalLineTo(15f); verticalLineTo(20f); horizontalLineTo(10f); close()
            moveTo(16f, 16f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(16f); close()
        }
    }

    val Sync: ImageVector by lazy {
        outlinedIcon("Sync") {
            moveTo(19f, 8f); arcTo(7f, 7f, 0f, false, false, 6f, 7f)
            moveTo(19f, 4.5f); verticalLineTo(8f); horizontalLineTo(15.5f)
            moveTo(5f, 16f); arcTo(7f, 7f, 0f, false, false, 18f, 17f)
            moveTo(5f, 19.5f); verticalLineTo(16f); horizontalLineTo(8.5f)
        }
    }

    val Help: ImageVector by lazy {
        outlinedIcon("Help") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
            moveTo(9.5f, 9.2f)
            curveTo(9.5f, 7.6f, 10.6f, 6.8f, 12f, 6.8f)
            curveTo(13.5f, 6.8f, 14.5f, 7.7f, 14.5f, 9f)
            curveTo(14.5f, 10.5f, 12f, 10.8f, 12f, 12.8f)
            moveTo(12f, 16.5f); lineTo(12.01f, 16.5f)
        }
    }

    val Privacy: ImageVector by lazy {
        outlinedIcon("Privacy") {
            moveTo(12f, 2.5f)
            lineTo(4.5f, 5.8f)
            verticalLineTo(11f)
            curveTo(4.5f, 15.6f, 7.7f, 19.9f, 12f, 21.2f)
            curveTo(16.3f, 19.9f, 19.5f, 15.6f, 19.5f, 11f)
            verticalLineTo(5.8f)
            close()
            moveTo(9f, 12f); lineTo(11.2f, 14.2f); lineTo(15.2f, 9.8f)
        }
    }

    val ExpandMore: ImageVector by lazy {
        outlinedIcon("ExpandMore") {
            moveTo(6f, 9.5f); lineTo(12f, 15.5f); lineTo(18f, 9.5f)
        }
    }

    val ExpandLess: ImageVector by lazy {
        outlinedIcon("ExpandLess") {
            moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f)
        }
    }

    val RadioChecked: ImageVector by lazy {
        outlinedIcon("RadioChecked") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
            moveTo(12f, 8.2f)
            arcTo(3.8f, 3.8f, 0f, true, true, 11.99f, 8.2f)
            close()
        }
    }

    val RadioUnchecked: ImageVector by lazy {
        outlinedIcon("RadioUnchecked") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
        }
    }

    val Info: ImageVector by lazy {
        outlinedIcon("Info") {
            moveTo(12f, 3f)
            arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
            close()
            moveTo(12f, 11f); verticalLineTo(16f)
            moveTo(12f, 7.6f); lineTo(12.01f, 7.6f)
        }
    }

    /** Crisp paper-plane icon matching the official Telegram mark. */
    val TelegramPlane: ImageVector by lazy {
        icon("TelegramPlane") {
            moveTo(20.66f, 4.38f)
            lineTo(3.48f, 11.01f)
            curveTo(2.31f, 11.48f, 2.32f, 12.14f, 3.27f, 12.43f)
            lineTo(7.68f, 13.81f)
            lineTo(17.88f, 7.37f)
            curveTo(18.36f, 7.08f, 18.80f, 7.24f, 18.44f, 7.56f)
            lineTo(10.17f, 15.03f)
            lineTo(9.87f, 19.55f)
            curveTo(10.31f, 19.55f, 10.50f, 19.35f, 10.74f, 19.11f)
            lineTo(12.85f, 17.06f)
            lineTo(17.24f, 20.30f)
            curveTo(18.05f, 20.75f, 18.63f, 20.52f, 18.83f, 19.55f)
            lineTo(21.71f, 5.96f)
            curveTo(22.01f, 4.78f, 21.26f, 4.24f, 20.66f, 4.38f)
            close()
        }
    }

    val ArrowBack: ImageVector by lazy {
        outlinedIcon("ArrowBack") {
            moveTo(5f, 12f); horizontalLineTo(19f)
            moveTo(12f, 5f); lineTo(19f, 12f); lineTo(12f, 19f)
        }
    }

    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) { block() }
        }.build()
    }

    private fun outlinedIcon(
        name: String,
        strokeWidth: Float = 2f,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) { block() }
        }.build()
    }
}
