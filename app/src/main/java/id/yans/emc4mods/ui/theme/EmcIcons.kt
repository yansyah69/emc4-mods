package id.yans.emc4mods.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object EmcIcons {

    val Home: ImageVector by lazy {
        ImageVector.Builder("Home", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(10f, 20f)
                verticalLineTo(14f)
                horizontalLineTo(14f)
                verticalLineTo(20f)
                horizontalLineTo(19f)
                verticalLineTo(12f)
                horizontalLineTo(22f)
                lineTo(12f, 3f)
                lineTo(2f, 12f)
                horizontalLineTo(5f)
                verticalLineTo(20f)
                close()
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder("Shield", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 2f)
                lineTo(4f, 5f)
                verticalLineTo(11f)
                curveTo(4f, 16.55f, 7.41f, 21.74f, 12f, 23f)
                curveTo(16.59f, 21.74f, 20f, 16.55f, 20f, 11f)
                verticalLineTo(5f)
                lineTo(12f, 2f)
                close()
                moveTo(10.5f, 16f)
                lineTo(7f, 12.5f)
                lineTo(8.41f, 11.09f)
                lineTo(10.5f, 13.17f)
                lineTo(15.59f, 8.09f)
                lineTo(17f, 9.5f)
                lineTo(10.5f, 16f)
                close()
            }
        }.build()
    }

    val Modules: ImageVector by lazy {
        ImageVector.Builder("Modules", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 3f)
                horizontalLineTo(11f)
                verticalLineTo(11f)
                horizontalLineTo(3f)
                close()
                moveTo(13f, 3f)
                horizontalLineTo(21f)
                verticalLineTo(11f)
                horizontalLineTo(13f)
                close()
                moveTo(3f, 13f)
                horizontalLineTo(11f)
                verticalLineTo(21f)
                horizontalLineTo(3f)
                close()
                moveTo(13f, 13f)
                horizontalLineTo(21f)
                verticalLineTo(21f)
                horizontalLineTo(13f)
                close()
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy {
        ImageVector.Builder("EyeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 6f)
                curveTo(15.79f, 6f, 19.17f, 8.13f, 20.82f, 11.5f)
                curveTo(20.23f, 12.72f, 19.4f, 13.77f, 18.41f, 14.62f)
                lineTo(19.82f, 16.03f)
                curveTo(21.21f, 14.82f, 22.31f, 13.26f, 23f, 11.5f)
                curveTo(21.27f, 7.11f, 17f, 4f, 12f, 4f)
                curveTo(10.73f, 4f, 9.51f, 4.2f, 8.36f, 4.57f)
                lineTo(10.01f, 6.22f)
                curveTo(10.66f, 6.08f, 11.32f, 6f, 12f, 6f)
                close()
                moveTo(2.71f, 3.16f)
                lineTo(1.29f, 4.58f)
                lineTo(4.02f, 7.31f)
                curveTo(2.58f, 8.43f, 1.46f, 9.88f, 1f, 11.5f)
                curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
                curveTo(13.52f, 19f, 14.97f, 18.7f, 16.29f, 18.18f)
                lineTo(19.42f, 21.31f)
                lineTo(20.84f, 19.89f)
                lineTo(2.71f, 3.16f)
                close()
            }
        }.build()
    }

    val Games: ImageVector by lazy {
        ImageVector.Builder("Games", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(21f, 6f)
                horizontalLineTo(3f)
                curveTo(1.9f, 6f, 1f, 6.9f, 1f, 8f)
                verticalLineTo(16f)
                curveTo(1f, 17.1f, 1.9f, 18f, 3f, 18f)
                horizontalLineTo(21f)
                curveTo(22.1f, 18f, 23f, 17.1f, 23f, 16f)
                verticalLineTo(8f)
                curveTo(23f, 6.9f, 22.1f, 6f, 21f, 6f)
                close()
                moveTo(11f, 13f)
                horizontalLineTo(8f)
                verticalLineTo(16f)
                horizontalLineTo(6f)
                verticalLineTo(13f)
                horizontalLineTo(3f)
                verticalLineTo(11f)
                horizontalLineTo(6f)
                verticalLineTo(8f)
                horizontalLineTo(8f)
                verticalLineTo(11f)
                horizontalLineTo(11f)
                verticalLineTo(13f)
                close()
                moveTo(15.5f, 15f)
                curveTo(14.67f, 15f, 14f, 14.33f, 14f, 13.5f)
                curveTo(14f, 12.67f, 14.67f, 12f, 15.5f, 12f)
                curveTo(16.33f, 12f, 17f, 12.67f, 17f, 13.5f)
                curveTo(17f, 14.33f, 16.33f, 15f, 15.5f, 15f)
                close()
                moveTo(19.5f, 12f)
                curveTo(18.67f, 12f, 18f, 11.33f, 18f, 10.5f)
                curveTo(18f, 9.67f, 18.67f, 9f, 19.5f, 9f)
                curveTo(20.33f, 9f, 21f, 9.67f, 21f, 10.5f)
                curveTo(21f, 11.33f, 20.33f, 12f, 19.5f, 12f)
                close()
            }
        }.build()
    }
}
