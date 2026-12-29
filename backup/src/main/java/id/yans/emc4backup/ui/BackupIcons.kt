package id.yans.emc4backup.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object BackupIcons {
    val Home: ImageVector by lazy {
        ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 3.2f)
                lineTo(3.5f, 10.4f)
                verticalLineTo(20.2f)
                horizontalLineTo(9.4f)
                verticalLineTo(14.2f)
                horizontalLineTo(14.6f)
                verticalLineTo(20.2f)
                horizontalLineTo(20.5f)
                verticalLineTo(10.4f)
                close()
            }
        }.build()
    }

    val Apps: ImageVector by lazy {
        ImageVector.Builder("Apps", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
                moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
                moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
                moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
            }
        }.build()
    }

    val Archive: ImageVector by lazy {
        ImageVector.Builder("Archive", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4f, 4.5f)
                horizontalLineTo(20f)
                verticalLineTo(8.2f)
                horizontalLineTo(4f)
                close()
                moveTo(5.2f, 9.4f)
                horizontalLineTo(18.8f)
                verticalLineTo(19.5f)
                horizontalLineTo(5.2f)
                close()
                moveTo(9.2f, 12.2f)
                horizontalLineTo(14.8f)
                verticalLineTo(14.1f)
                horizontalLineTo(9.2f)
                close()
            }
        }.build()
    }

    val Log: ImageVector by lazy {
        ImageVector.Builder("Log", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(5f, 4.2f)
                horizontalLineTo(19f)
                verticalLineTo(6.4f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 10.9f)
                horizontalLineTo(19f)
                verticalLineTo(13.1f)
                horizontalLineTo(5f)
                close()
                moveTo(5f, 17.6f)
                horizontalLineTo(14.5f)
                verticalLineTo(19.8f)
                horizontalLineTo(5f)
                close()
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(10.2f, 2.8f)
                horizontalLineTo(13.8f)
                lineTo(14.3f, 5.4f)
                curveTo(14.9f, 5.6f, 15.5f, 5.9f, 16f, 6.3f)
                lineTo(18.5f, 5.3f)
                lineTo(20.3f, 8.4f)
                lineTo(18.3f, 10.1f)
                curveTo(18.4f, 10.7f, 18.5f, 11.3f, 18.5f, 12f)
                curveTo(18.5f, 12.7f, 18.4f, 13.3f, 18.3f, 13.9f)
                lineTo(20.3f, 15.6f)
                lineTo(18.5f, 18.7f)
                lineTo(16f, 17.7f)
                curveTo(15.5f, 18.1f, 14.9f, 18.4f, 14.3f, 18.6f)
                lineTo(13.8f, 21.2f)
                horizontalLineTo(10.2f)
                lineTo(9.7f, 18.6f)
                curveTo(9.1f, 18.4f, 8.5f, 18.1f, 8f, 17.7f)
                lineTo(5.5f, 18.7f)
                lineTo(3.7f, 15.6f)
                lineTo(5.7f, 13.9f)
                curveTo(5.6f, 13.3f, 5.5f, 12.7f, 5.5f, 12f)
                curveTo(5.5f, 11.3f, 5.6f, 10.7f, 5.7f, 10.1f)
                lineTo(3.7f, 8.4f)
                lineTo(5.5f, 5.3f)
                lineTo(8f, 6.3f)
                curveTo(8.5f, 5.9f, 9.1f, 5.6f, 9.7f, 5.4f)
                close()
                moveTo(12f, 9.2f)
                curveTo(10.5f, 9.2f, 9.2f, 10.5f, 9.2f, 12f)
                curveTo(9.2f, 13.5f, 10.5f, 14.8f, 12f, 14.8f)
                curveTo(13.5f, 14.8f, 14.8f, 13.5f, 14.8f, 12f)
                curveTo(14.8f, 10.5f, 13.5f, 9.2f, 12f, 9.2f)
                close()
            }
        }.build()
    }
}
