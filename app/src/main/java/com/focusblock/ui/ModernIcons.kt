package com.focusblock.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Minimalist rounded-stroke icons (Lucide/SF-style) used in the Home header
 * and bottom navigation bar for a cleaner modern look than default Material outlines.
 */
object ModernIcons {

    val Bell: ImageVector by lazy {
        strokeIcon("ModernBell", strokeWidth = 1.9f) {
            // Top crown loop
            moveTo(12f, 2.2f)
            verticalLineTo(3.6f)
            // Sculpted bell dome + flared rim
            moveTo(17.6f, 9.2f)
            curveTo(17.6f, 6.0f, 15.1f, 3.7f, 12f, 3.7f)
            curveTo(8.9f, 3.7f, 6.4f, 6.0f, 6.4f, 9.2f)
            curveTo(6.4f, 12.6f, 5.2f, 14.6f, 4.1f, 15.8f)
            curveTo(3.7f, 16.3f, 4.0f, 17.0f, 4.7f, 17.0f)
            horizontalLineTo(19.3f)
            curveTo(20.0f, 17.0f, 20.3f, 16.3f, 19.9f, 15.8f)
            curveTo(18.8f, 14.6f, 17.6f, 12.6f, 17.6f, 9.2f)
            close()
            // Clapper
            moveTo(10.0f, 19.4f)
            curveTo(10.4f, 20.4f, 11.2f, 21.0f, 12.0f, 21.0f)
            curveTo(12.8f, 21.0f, 13.6f, 20.4f, 14.0f, 19.4f)
        }
    }

    val HomeOutline: ImageVector by lazy { homeIcon(strokeWidth = 1.9f) }
    val HomeFilled: ImageVector by lazy { homeIcon(strokeWidth = 2.3f) }

    val BlockOutline: ImageVector by lazy { blockIcon(strokeWidth = 1.9f) }
    val BlockFilled: ImageVector by lazy { blockIcon(strokeWidth = 2.3f) }

    val StatsOutline: ImageVector by lazy { statsIcon(strokeWidth = 2.1f) }
    val StatsFilled: ImageVector by lazy { statsIcon(strokeWidth = 2.6f) }

    val SettingsOutline: ImageVector by lazy { settingsIcon(strokeWidth = 1.9f) }
    val SettingsFilled: ImageVector by lazy { settingsIcon(strokeWidth = 2.3f) }

    val DetoxSocial: ImageVector by lazy {
        strokeIcon("ModernDetoxSocial", strokeWidth = 1.9f) {
            // Closed rounded chat/feed bubble with tail
            moveTo(6.5f, 3.5f)
            horizontalLineTo(17.5f)
            curveTo(19.16f, 3.5f, 20.5f, 4.84f, 20.5f, 6.5f)
            verticalLineTo(13.5f)
            curveTo(20.5f, 15.16f, 19.16f, 16.5f, 17.5f, 16.5f)
            horizontalLineTo(9.8f)
            lineTo(5.0f, 20.2f)
            lineTo(6.1f, 16.5f)
            curveTo(4.65f, 16.3f, 3.5f, 15.04f, 3.5f, 13.5f)
            verticalLineTo(6.5f)
            curveTo(3.5f, 4.84f, 4.84f, 3.5f, 6.5f, 3.5f)
            close()
            // Two inner message/feed lines
            moveTo(8.0f, 8.6f)
            horizontalLineTo(16.0f)
            moveTo(8.0f, 12.2f)
            horizontalLineTo(13.2f)
        }
    }

    val DetoxGaming: ImageVector by lazy {
        strokeIcon("ModernDetoxGaming", strokeWidth = 1.9f) {
            // Closed rounded gamepad silhouette
            moveTo(6.8f, 6.5f)
            horizontalLineTo(17.2f)
            curveTo(19.4f, 6.5f, 20.9f, 8.1f, 21.1f, 10.6f)
            lineTo(21.4f, 14.2f)
            curveTo(21.6f, 16.8f, 19.8f, 18.4f, 17.9f, 18.4f)
            curveTo(16.9f, 18.4f, 16.0f, 17.8f, 15.3f, 16.7f)
            lineTo(14.3f, 15.2f)
            horizontalLineTo(9.7f)
            lineTo(8.7f, 16.7f)
            curveTo(8.0f, 17.8f, 7.1f, 18.4f, 6.1f, 18.4f)
            curveTo(4.2f, 18.4f, 2.4f, 16.8f, 2.6f, 14.2f)
            lineTo(2.9f, 10.6f)
            curveTo(3.1f, 8.1f, 4.6f, 6.5f, 6.8f, 6.5f)
            close()
            // Left D-pad cross
            moveTo(8.0f, 9.1f)
            verticalLineTo(12.7f)
            moveTo(6.2f, 10.9f)
            horizontalLineTo(9.8f)
            // Right action buttons
            moveTo(15.2f, 11.9f)
            lineTo(15.21f, 11.9f)
            moveTo(17.6f, 9.9f)
            lineTo(17.61f, 9.9f)
        }
    }

    val DetoxGambling: ImageVector by lazy {
        strokeIcon("ModernDetoxGambling", strokeWidth = 1.9f) {
            // Closed rounded square die
            moveTo(7.0f, 3.5f)
            horizontalLineTo(17.0f)
            curveTo(18.93f, 3.5f, 20.5f, 5.07f, 20.5f, 7.0f)
            verticalLineTo(17.0f)
            curveTo(20.5f, 18.93f, 18.93f, 20.5f, 17.0f, 20.5f)
            horizontalLineTo(7.0f)
            curveTo(5.07f, 20.5f, 3.5f, 18.93f, 3.5f, 17.0f)
            verticalLineTo(7.0f)
            curveTo(3.5f, 5.07f, 5.07f, 3.5f, 7.0f, 3.5f)
            close()
            // 5 balanced pips
            moveTo(8.2f, 8.2f)
            lineTo(8.21f, 8.2f)
            moveTo(15.8f, 8.2f)
            lineTo(15.81f, 8.2f)
            moveTo(12.0f, 12.0f)
            lineTo(12.01f, 12.0f)
            moveTo(8.2f, 15.8f)
            lineTo(8.21f, 15.8f)
            moveTo(15.8f, 15.8f)
            lineTo(15.81f, 15.8f)
        }
    }

    val EyeOff: ImageVector by lazy {
        strokeIcon("ModernEyeOff", strokeWidth = 1.9f) {
            moveTo(3f, 12f)
            curveTo(5.2f, 7.6f, 8.4f, 5.5f, 12f, 5.5f)
            curveTo(15.6f, 5.5f, 18.8f, 7.6f, 21f, 12f)
            curveTo(18.8f, 16.4f, 15.6f, 18.5f, 12f, 18.5f)
            curveTo(8.4f, 18.5f, 5.2f, 16.4f, 3f, 12f)
            close()
            moveTo(4.5f, 4.5f)
            lineTo(19.5f, 19.5f)
        }
    }

    val AdBlock: ImageVector by lazy {
        strokeIcon("ModernAdBlock", strokeWidth = 1.9f) {
            moveTo(12f, 3f)
            curveTo(17f, 3f, 21f, 7f, 21f, 12f)
            curveTo(21f, 17f, 17f, 21f, 12f, 21f)
            curveTo(7f, 21f, 3f, 17f, 3f, 12f)
            curveTo(3f, 7f, 7f, 3f, 12f, 3f)
            close()
            moveTo(5.8f, 5.8f)
            lineTo(18.2f, 18.2f)
        }
    }

    val Social: ImageVector by lazy {
        strokeIcon("ModernSocial", strokeWidth = 1.9f) {
            // Primary user head & shoulders
            moveTo(9.5f, 11f)
            curveTo(11.4f, 11f, 13f, 9.4f, 13f, 7.5f)
            curveTo(13f, 5.6f, 11.4f, 4f, 9.5f, 4f)
            curveTo(7.6f, 4f, 6f, 5.6f, 6f, 7.5f)
            curveTo(6f, 9.4f, 7.6f, 11f, 9.5f, 11f)
            close()
            moveTo(3.5f, 19.5f)
            curveTo(3.5f, 16.5f, 6.2f, 14.5f, 9.5f, 14.5f)
            curveTo(12.8f, 14.5f, 15.5f, 16.5f, 15.5f, 19.5f)
            // Secondary user
            moveTo(16.5f, 5.2f)
            curveTo(18.0f, 5.5f, 19f, 6.8f, 19f, 8.3f)
            curveTo(19f, 9.8f, 18.0f, 11.0f, 16.5f, 11.3f)
            moveTo(18f, 14.8f)
            curveTo(19.8f, 15.3f, 21f, 16.9f, 21f, 19.2f)
        }
    }

    val Gaming: ImageVector by lazy {
        strokeIcon("ModernGaming", strokeWidth = 1.9f) {
            moveTo(6.5f, 7f)
            horizontalLineTo(17.5f)
            curveTo(19.8f, 7f, 21.5f, 9.2f, 21f, 12.2f)
            lineTo(20.2f, 16.8f)
            curveTo(19.9f, 18.4f, 18.3f, 19.2f, 17f, 18.2f)
            lineTo(14.8f, 16.2f)
            horizontalLineTo(9.2f)
            lineTo(7f, 18.2f)
            curveTo(5.7f, 19.2f, 4.1f, 18.4f, 3.8f, 16.8f)
            lineTo(3f, 12.2f)
            curveTo(2.5f, 9.2f, 4.2f, 7f, 6.5f, 7f)
            close()
            moveTo(7.5f, 11.5f)
            horizontalLineTo(10.5f)
            moveTo(9f, 10f)
            verticalLineTo(13f)
            moveTo(15.2f, 10.8f)
            horizontalLineTo(15.3f)
            moveTo(16.8f, 12.4f)
            horizontalLineTo(16.9f)
        }
    }

    val Gambling: ImageVector by lazy {
        strokeIcon("ModernGambling", strokeWidth = 1.9f) {
            moveTo(5.5f, 4f)
            horizontalLineTo(18.5f)
            curveTo(19.6f, 4f, 20.5f, 4.9f, 20.5f, 6f)
            verticalLineTo(18f)
            curveTo(20.5f, 19.1f, 19.6f, 20f, 18.5f, 20f)
            horizontalLineTo(5.5f)
            curveTo(4.4f, 20f, 3.5f, 19.1f, 3.5f, 18f)
            verticalLineTo(6f)
            curveTo(3.5f, 4.9f, 4.4f, 4f, 5.5f, 4f)
            close()
            moveTo(8.5f, 8.5f)
            horizontalLineTo(8.6f)
            moveTo(15.5f, 8.5f)
            horizontalLineTo(15.6f)
            moveTo(12f, 12f)
            horizontalLineTo(12.1f)
            moveTo(8.5f, 15.5f)
            horizontalLineTo(8.6f)
            moveTo(15.5f, 15.5f)
            horizontalLineTo(15.6f)
        }
    }

    val AppsGrid: ImageVector by lazy {
        strokeIcon("ModernApps", strokeWidth = 1.9f) {
            moveTo(4.5f, 4.5f)
            horizontalLineTo(9.5f)
            verticalLineTo(9.5f)
            horizontalLineTo(4.5f)
            close()
            moveTo(14.5f, 4.5f)
            horizontalLineTo(19.5f)
            verticalLineTo(9.5f)
            horizontalLineTo(14.5f)
            close()
            moveTo(4.5f, 14.5f)
            horizontalLineTo(9.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(4.5f)
            close()
            moveTo(14.5f, 14.5f)
            horizontalLineTo(19.5f)
            verticalLineTo(19.5f)
            horizontalLineTo(14.5f)
            close()
        }
    }

    val Link: ImageVector by lazy {
        strokeIcon("ModernLink", strokeWidth = 1.9f) {
            moveTo(10f, 14f)
            curveTo(8.5f, 15.5f, 6.2f, 15.5f, 4.8f, 14f)
            curveTo(3.4f, 12.6f, 3.4f, 10.3f, 4.8f, 8.8f)
            lineTo(7.8f, 5.8f)
            curveTo(9.2f, 4.4f, 11.5f, 4.4f, 13f, 5.8f)
            moveTo(14f, 10f)
            curveTo(15.5f, 8.5f, 17.8f, 8.5f, 19.2f, 10f)
            curveTo(20.6f, 11.4f, 20.6f, 13.7f, 19.2f, 15.2f)
            lineTo(16.2f, 18.2f)
            curveTo(14.8f, 19.6f, 12.5f, 19.6f, 11f, 18.2f)
            moveTo(8.5f, 15.5f)
            lineTo(15.5f, 8.5f)
        }
    }

    val Dns: ImageVector by lazy {
        strokeIcon("ModernDns", strokeWidth = 1.9f) {
            moveTo(4f, 5f)
            horizontalLineTo(20f)
            verticalLineTo(10.5f)
            horizontalLineTo(4f)
            close()
            moveTo(4f, 13.5f)
            horizontalLineTo(20f)
            verticalLineTo(19f)
            horizontalLineTo(4f)
            close()
            moveTo(7.5f, 7.8f)
            horizontalLineTo(7.6f)
            moveTo(7.5f, 16.2f)
            horizontalLineTo(7.6f)
        }
    }

    val Shield: ImageVector by lazy {
        strokeIcon("ModernShield", strokeWidth = 1.9f) {
            moveTo(12f, 3.2f)
            lineTo(19.2f, 6.2f)
            verticalLineTo(11.6f)
            curveTo(19.2f, 16.1f, 16.1f, 19.7f, 12f, 21f)
            curveTo(7.9f, 19.7f, 4.8f, 16.1f, 4.8f, 11.6f)
            verticalLineTo(6.2f)
            close()
        }
    }

    val Lock: ImageVector by lazy {
        strokeIcon("ModernLock", strokeWidth = 1.9f) {
            moveTo(5.5f, 11f)
            horizontalLineTo(18.5f)
            verticalLineTo(20f)
            horizontalLineTo(5.5f)
            close()
            moveTo(8f, 11f)
            verticalLineTo(7.8f)
            curveTo(8f, 5.5f, 9.8f, 3.8f, 12f, 3.8f)
            curveTo(14.2f, 3.8f, 16f, 5.5f, 16f, 7.8f)
            verticalLineTo(11f)
        }
    }

    val Restart: ImageVector by lazy {
        strokeIcon("ModernRestart", strokeWidth = 1.9f) {
            moveTo(4.5f, 12f)
            curveTo(4.5f, 7.9f, 7.9f, 4.5f, 12f, 4.5f)
            curveTo(14.8f, 4.5f, 17.3f, 6.1f, 18.6f, 8.5f)
            moveTo(19.5f, 12f)
            curveTo(19.5f, 16.1f, 16.1f, 19.5f, 12f, 19.5f)
            curveTo(9.2f, 19.5f, 6.7f, 17.9f, 5.4f, 15.5f)
            moveTo(19.2f, 5.2f)
            verticalLineTo(8.8f)
            horizontalLineTo(15.6f)
        }
    }

    val History: ImageVector by lazy {
        strokeIcon("ModernHistory", strokeWidth = 1.9f) {
            moveTo(4.5f, 12f)
            curveTo(4.5f, 16.1f, 7.9f, 19.5f, 12f, 19.5f)
            curveTo(16.1f, 19.5f, 19.5f, 16.1f, 19.5f, 12f)
            curveTo(19.5f, 7.9f, 16.1f, 4.5f, 12f, 4.5f)
            curveTo(9.4f, 4.5f, 7.1f, 5.9f, 5.8f, 8f)
            moveTo(4.5f, 4.8f)
            verticalLineTo(8.5f)
            horizontalLineTo(8.2f)
            moveTo(12f, 8f)
            verticalLineTo(12.2f)
            lineTo(14.8f, 13.8f)
        }
    }

    val Appearance: ImageVector by lazy {
        strokeIcon("ModernAppearance", strokeWidth = 1.9f) {
            moveTo(19.2f, 14.5f)
            curveTo(18.0f, 17.5f, 15.1f, 19.5f, 11.7f, 19.5f)
            curveTo(7.3f, 19.5f, 3.8f, 16.0f, 3.8f, 11.6f)
            curveTo(3.8f, 8.2f, 5.8f, 5.3f, 8.8f, 4.1f)
            curveTo(8.3f, 5.2f, 8.0f, 6.4f, 8.0f, 7.7f)
            curveTo(8.0f, 12.1f, 11.6f, 15.7f, 16.0f, 15.7f)
            curveTo(17.1f, 15.7f, 18.2f, 15.3f, 19.2f, 14.5f)
            close()
        }
    }

    val Sun: ImageVector by lazy {
        strokeIcon("ModernSun", strokeWidth = 1.9f) {
            moveTo(12f, 8f)
            curveTo(14.2f, 8f, 16f, 9.8f, 16f, 12f)
            curveTo(16f, 14.2f, 14.2f, 16f, 12f, 16f)
            curveTo(9.8f, 16f, 8f, 14.2f, 8f, 12f)
            curveTo(8f, 9.8f, 9.8f, 8f, 12f, 8f)
            close()
            moveTo(12f, 2.8f)
            verticalLineTo(4.8f)
            moveTo(12f, 19.2f)
            verticalLineTo(21.2f)
            moveTo(2.8f, 12f)
            horizontalLineTo(4.8f)
            moveTo(19.2f, 12f)
            horizontalLineTo(21.2f)
            moveTo(5.5f, 5.5f)
            lineTo(6.9f, 6.9f)
            moveTo(17.1f, 17.1f)
            lineTo(18.5f, 18.5f)
            moveTo(18.5f, 5.5f)
            lineTo(17.1f, 6.9f)
            moveTo(6.9f, 17.1f)
            lineTo(5.5f, 18.5f)
        }
    }

    val Database: ImageVector by lazy {
        strokeIcon("ModernDatabase", strokeWidth = 1.9f) {
            moveTo(5f, 6.5f)
            curveTo(5f, 5.1f, 8.1f, 4f, 12f, 4f)
            curveTo(15.9f, 4f, 19f, 5.1f, 19f, 6.5f)
            curveTo(19f, 7.9f, 15.9f, 9f, 12f, 9f)
            curveTo(8.1f, 9f, 5f, 7.9f, 5f, 6.5f)
            close()
            moveTo(5f, 6.5f)
            verticalLineTo(17.5f)
            curveTo(5f, 18.9f, 8.1f, 20f, 12f, 20f)
            curveTo(15.9f, 20f, 19f, 18.9f, 19f, 17.5f)
            verticalLineTo(6.5f)
            moveTo(5f, 12f)
            curveTo(5f, 13.4f, 8.1f, 14.5f, 12f, 14.5f)
            curveTo(15.9f, 14.5f, 19f, 13.4f, 19f, 12f)
        }
    }

    val Info: ImageVector by lazy {
        strokeIcon("ModernInfo", strokeWidth = 1.9f) {
            moveTo(12f, 3.5f)
            curveTo(16.7f, 3.5f, 20.5f, 7.3f, 20.5f, 12f)
            curveTo(20.5f, 16.7f, 16.7f, 20.5f, 12f, 20.5f)
            curveTo(7.3f, 20.5f, 3.5f, 16.7f, 3.5f, 12f)
            curveTo(3.5f, 7.3f, 7.3f, 3.5f, 12f, 3.5f)
            close()
            moveTo(12f, 11.2f)
            verticalLineTo(16.2f)
            moveTo(12f, 8.2f)
            horizontalLineTo(12.1f)
        }
    }

    val BlockedAttempts: ImageVector by lazy {
        strokeIcon("ModernBlockedAttempts", strokeWidth = 1.9f) {
            moveTo(12f, 3.8f)
            curveTo(16.5f, 3.8f, 20.2f, 7.5f, 20.2f, 12f)
            curveTo(20.2f, 16.5f, 16.5f, 20.2f, 12f, 20.2f)
            curveTo(7.5f, 20.2f, 3.8f, 16.5f, 3.8f, 12f)
            curveTo(3.8f, 7.5f, 7.5f, 3.8f, 12f, 3.8f)
            close()
            moveTo(6.3f, 6.3f)
            lineTo(17.7f, 17.7f)
        }
    }

    val Trackers: ImageVector by lazy {
        strokeIcon("ModernTrackers", strokeWidth = 1.85f) {
            // Outer ridge
            moveTo(6.5f, 18.2f)
            curveTo(4.9f, 16.6f, 4.0f, 14.4f, 4.0f, 12.0f)
            curveTo(4.0f, 7.6f, 7.6f, 4.0f, 12.0f, 4.0f)
            curveTo(16.4f, 4.0f, 20.0f, 7.6f, 20.0f, 12.0f)
            curveTo(20.0f, 13.8f, 19.4f, 15.5f, 18.4f, 16.8f)
            // Middle ridge
            moveTo(8.8f, 19.6f)
            curveTo(7.6f, 17.6f, 7.2f, 14.9f, 7.2f, 12.0f)
            curveTo(7.2f, 9.3f, 9.3f, 7.2f, 12.0f, 7.2f)
            curveTo(14.7f, 7.2f, 16.8f, 9.3f, 16.8f, 12.0f)
            curveTo(16.8f, 14.4f, 16.2f, 16.6f, 15.0f, 18.6f)
            // Inner ridge
            moveTo(12.0f, 10.4f)
            curveTo(12.9f, 10.4f, 13.6f, 11.1f, 13.6f, 12.0f)
            curveTo(13.6f, 14.8f, 12.9f, 17.6f, 11.6f, 20.2f)
            // Core line
            moveTo(10.5f, 12.2f)
            curveTo(10.5f, 14.5f, 10.0f, 16.8f, 9.2f, 18.6f)
        }
    }

    val DataSaved: ImageVector by lazy {
        strokeIcon("ModernDataSaved", strokeWidth = 1.9f) {
            moveTo(13.2f, 2.8f)
            lineTo(5.2f, 13.4f)
            horizontalLineTo(11.6f)
            lineTo(10.8f, 21.2f)
            lineTo(18.8f, 10.6f)
            horizontalLineTo(12.4f)
            close()
        }
    }

    private fun homeIcon(strokeWidth: Float): ImageVector =
        strokeIcon("ModernHome", strokeWidth = strokeWidth) {
            moveTo(3.5f, 10.2f)
            lineTo(12f, 3.2f)
            lineTo(20.5f, 10.2f)
            verticalLineTo(19.2f)
            curveTo(20.5f, 20.1f, 19.8f, 20.8f, 18.9f, 20.8f)
            horizontalLineTo(5.1f)
            curveTo(4.2f, 20.8f, 3.5f, 20.1f, 3.5f, 19.2f)
            close()
            moveTo(9.5f, 20.8f)
            verticalLineTo(14.5f)
            curveTo(9.5f, 13.7f, 10.2f, 13f, 11f, 13f)
            horizontalLineTo(13f)
            curveTo(13.8f, 13f, 14.5f, 13.7f, 14.5f, 14.5f)
            verticalLineTo(20.8f)
        }

    private fun blockIcon(strokeWidth: Float): ImageVector =
        strokeIcon("ModernBlock", strokeWidth = strokeWidth) {
            // Upper shield-like diamond
            moveTo(12f, 3.2f)
            lineTo(20.5f, 8.2f)
            lineTo(12f, 13.2f)
            lineTo(3.5f, 8.2f)
            close()
            // Middle layer
            moveTo(3.5f, 12.6f)
            lineTo(12f, 17.6f)
            lineTo(20.5f, 12.6f)
            // Lower layer
            moveTo(3.5f, 16.8f)
            lineTo(12f, 21.3f)
            lineTo(20.5f, 16.8f)
        }

    private fun statsIcon(strokeWidth: Float): ImageVector =
        strokeIcon("ModernStats", strokeWidth = strokeWidth) {
            moveTo(6.5f, 19.5f)
            verticalLineTo(13.5f)
            moveTo(12f, 19.5f)
            verticalLineTo(5.5f)
            moveTo(17.5f, 19.5f)
            verticalLineTo(10.0f)
        }

    private fun settingsIcon(strokeWidth: Float): ImageVector =
        strokeIcon("ModernSettings", strokeWidth = strokeWidth) {
            // Clean 3-slider control icon (modern settings glyph)
            moveTo(4f, 6.5f)
            horizontalLineTo(14f)
            moveTo(18f, 6.5f)
            horizontalLineTo(20f)
            moveTo(16f, 4.5f)
            curveTo(17.1f, 4.5f, 18f, 5.4f, 18f, 6.5f)
            curveTo(18f, 7.6f, 17.1f, 8.5f, 16f, 8.5f)
            curveTo(14.9f, 8.5f, 14f, 7.6f, 14f, 6.5f)
            curveTo(14f, 5.4f, 14.9f, 4.5f, 16f, 4.5f)

            moveTo(4f, 12f)
            horizontalLineTo(6f)
            moveTo(10f, 12f)
            horizontalLineTo(20f)
            moveTo(8f, 10f)
            curveTo(9.1f, 10f, 10f, 10.9f, 10f, 12f)
            curveTo(10f, 13.1f, 9.1f, 14f, 8f, 14f)
            curveTo(6.9f, 14f, 6f, 13.1f, 6f, 12f)
            curveTo(6f, 10.9f, 6.9f, 10f, 8f, 10f)

            moveTo(4f, 17.5f)
            horizontalLineTo(13f)
            moveTo(17f, 17.5f)
            horizontalLineTo(20f)
            moveTo(15f, 15.5f)
            curveTo(16.1f, 15.5f, 17f, 16.4f, 17f, 17.5f)
            curveTo(17f, 18.6f, 16.1f, 19.5f, 15f, 19.5f)
            curveTo(13.9f, 19.5f, 13f, 18.6f, 13f, 17.5f)
            curveTo(13f, 16.4f, 13.9f, 15.5f, 15f, 15.5f)
        }

    private inline fun strokeIcon(
        name: String,
        strokeWidth: Float,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit,
    ): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()
}
