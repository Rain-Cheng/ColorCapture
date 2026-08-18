package com.colortell.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 本地图标集：仅包含底部导航用到的 4 个图标，
 * path 数据提取自 material-icons-extended 1.7.4（Material Design 标准 24dp viewport）。
 * 目的：避免为 4 个图标引入约 35MB 的 material-icons-extended 依赖。
 * MenuBook 使用 AutoMirrored 变体的路径数据。
 */

val ColorizeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Colorize", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(20.71f, 5.63f)
            lineToRelative(-2.34f, -2.34f)
            curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0.0f)
            lineToRelative(-3.12f, 3.12f)
            lineToRelative(-1.93f, -1.91f)
            lineToRelative(-1.41f, 1.41f)
            lineToRelative(1.42f, 1.42f)
            lineTo(3.0f, 16.25f)
            verticalLineTo(21.0f)
            horizontalLineToRelative(4.75f)
            lineToRelative(8.92f, -8.92f)
            lineToRelative(1.42f, 1.42f)
            lineToRelative(1.41f, -1.41f)
            lineToRelative(-1.92f, -1.92f)
            lineToRelative(3.12f, -3.12f)
            curveToRelative(0.4f, -0.4f, 0.4f, -1.03f, 0.01f, -1.42f)
            close()
            moveTo(6.92f, 19.0f)
            lineTo(5.0f, 17.08f)
            lineToRelative(8.06f, -8.06f)
            lineToRelative(1.92f, 1.92f)
            lineTo(6.92f, 19.0f)
            close()
        }
    }.build()
}

val PaletteIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Palette", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(12.0f, 2.0f)
            curveTo(6.49f, 2.0f, 2.0f, 6.49f, 2.0f, 12.0f)
            reflectiveCurveToRelative(4.49f, 10.0f, 10.0f, 10.0f)
            curveToRelative(1.38f, 0.0f, 2.5f, -1.12f, 2.5f, -2.5f)
            curveToRelative(0.0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
            curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
            curveToRelative(0.0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
            horizontalLineTo(16.0f)
            curveToRelative(3.31f, 0.0f, 6.0f, -2.69f, 6.0f, -6.0f)
            curveTo(22.0f, 6.04f, 17.51f, 2.0f, 12.0f, 2.0f)
            close()
            moveTo(17.5f, 13.0f)
            curveToRelative(-0.83f, 0.0f, -1.5f, -0.67f, -1.5f, -1.5f)
            curveToRelative(0.0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
            curveTo(19.0f, 12.33f, 18.33f, 13.0f, 17.5f, 13.0f)
            close()
            moveTo(14.5f, 9.0f)
            curveTo(13.67f, 9.0f, 13.0f, 8.33f, 13.0f, 7.5f)
            curveTo(13.0f, 6.67f, 13.67f, 6.0f, 14.5f, 6.0f)
            reflectiveCurveTo(16.0f, 6.67f, 16.0f, 7.5f)
            curveTo(16.0f, 8.33f, 15.33f, 9.0f, 14.5f, 9.0f)
            close()
            moveTo(5.0f, 11.5f)
            curveTo(5.0f, 10.67f, 5.67f, 10.0f, 6.5f, 10.0f)
            reflectiveCurveTo(8.0f, 10.67f, 8.0f, 11.5f)
            curveTo(8.0f, 12.33f, 7.33f, 13.0f, 6.5f, 13.0f)
            reflectiveCurveTo(5.0f, 12.33f, 5.0f, 11.5f)
            close()
            moveTo(11.0f, 7.5f)
            curveTo(11.0f, 8.33f, 10.33f, 9.0f, 9.5f, 9.0f)
            reflectiveCurveTo(8.0f, 8.33f, 8.0f, 7.5f)
            curveTo(8.0f, 6.67f, 8.67f, 6.0f, 9.5f, 6.0f)
            reflectiveCurveTo(11.0f, 6.67f, 11.0f, 7.5f)
            close()
        }
    }.build()
}

val CalculateIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Calculate", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(19.0f, 3.0f)
            horizontalLineTo(5.0f)
            curveTo(3.9f, 3.0f, 3.0f, 3.9f, 3.0f, 5.0f)
            verticalLineToRelative(14.0f)
            curveToRelative(0.0f, 1.1f, 0.9f, 2.0f, 2.0f, 2.0f)
            horizontalLineToRelative(14.0f)
            curveToRelative(1.1f, 0.0f, 2.0f, -0.9f, 2.0f, -2.0f)
            verticalLineTo(5.0f)
            curveTo(21.0f, 3.9f, 20.1f, 3.0f, 19.0f, 3.0f)
            close()
            moveTo(13.03f, 7.06f)
            lineTo(14.09f, 6.0f)
            lineToRelative(1.41f, 1.41f)
            lineTo(16.91f, 6.0f)
            lineToRelative(1.06f, 1.06f)
            lineToRelative(-1.41f, 1.41f)
            lineToRelative(1.41f, 1.41f)
            lineToRelative(-1.06f, 1.06f)
            lineTo(15.5f, 9.54f)
            lineToRelative(-1.41f, 1.41f)
            lineToRelative(-1.06f, -1.06f)
            lineToRelative(1.41f, -1.41f)
            lineTo(13.03f, 7.06f)
            close()
            moveTo(6.25f, 7.72f)
            horizontalLineToRelative(5.0f)
            verticalLineToRelative(1.5f)
            horizontalLineToRelative(-5.0f)
            verticalLineTo(7.72f)
            close()
            moveTo(11.5f, 16.0f)
            horizontalLineToRelative(-2.0f)
            verticalLineToRelative(2.0f)
            horizontalLineTo(8.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineTo(6.0f)
            verticalLineToRelative(-1.5f)
            horizontalLineToRelative(2.0f)
            verticalLineToRelative(-2.0f)
            horizontalLineToRelative(1.5f)
            verticalLineToRelative(2.0f)
            horizontalLineToRelative(2.0f)
            verticalLineTo(16.0f)
            close()
            moveTo(18.0f, 17.25f)
            horizontalLineToRelative(-5.0f)
            verticalLineToRelative(-1.5f)
            horizontalLineToRelative(5.0f)
            verticalLineTo(17.25f)
            close()
            moveTo(18.0f, 14.75f)
            horizontalLineToRelative(-5.0f)
            verticalLineToRelative(-1.5f)
            horizontalLineToRelative(5.0f)
            verticalLineTo(14.75f)
            close()
        }
    }.build()
}

val MenuBookIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MenuBook", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(21.0f, 5.0f)
            curveToRelative(-1.11f, -0.35f, -2.33f, -0.5f, -3.5f, -0.5f)
            curveToRelative(-1.95f, 0.0f, -4.05f, 0.4f, -5.5f, 1.5f)
            curveToRelative(-1.45f, -1.1f, -3.55f, -1.5f, -5.5f, -1.5f)
            reflectiveCurveTo(2.45f, 4.9f, 1.0f, 6.0f)
            verticalLineToRelative(14.65f)
            curveToRelative(0.0f, 0.25f, 0.25f, 0.5f, 0.5f, 0.5f)
            curveToRelative(0.1f, 0.0f, 0.15f, -0.05f, 0.25f, -0.05f)
            curveTo(3.1f, 20.45f, 5.05f, 20.0f, 6.5f, 20.0f)
            curveToRelative(1.95f, 0.0f, 4.05f, 0.4f, 5.5f, 1.5f)
            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
            curveToRelative(1.65f, 0.0f, 3.35f, 0.3f, 4.75f, 1.05f)
            curveToRelative(0.1f, 0.05f, 0.15f, 0.05f, 0.25f, 0.05f)
            curveToRelative(0.25f, 0.0f, 0.5f, -0.25f, 0.5f, -0.5f)
            verticalLineTo(6.0f)
            curveTo(22.4f, 5.55f, 21.75f, 5.25f, 21.0f, 5.0f)
            close()
            moveTo(21.0f, 18.5f)
            curveToRelative(-1.1f, -0.35f, -2.3f, -0.5f, -3.5f, -0.5f)
            curveToRelative(-1.7f, 0.0f, -4.15f, 0.65f, -5.5f, 1.5f)
            verticalLineTo(8.0f)
            curveToRelative(1.35f, -0.85f, 3.8f, -1.5f, 5.5f, -1.5f)
            curveToRelative(1.2f, 0.0f, 2.4f, 0.15f, 3.5f, 0.5f)
            verticalLineTo(18.5f)
            close()
        }
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(17.5f, 10.5f)
            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
            verticalLineTo(9.24f)
            curveTo(19.21f, 9.09f, 18.36f, 9.0f, 17.5f, 9.0f)
            curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
            verticalLineToRelative(1.66f)
            curveTo(14.13f, 10.85f, 15.7f, 10.5f, 17.5f, 10.5f)
            close()
        }
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(13.0f, 12.49f)
            verticalLineToRelative(1.66f)
            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
            verticalLineTo(11.9f)
            curveToRelative(-0.79f, -0.15f, -1.64f, -0.24f, -2.5f, -0.24f)
            curveTo(15.8f, 11.66f, 14.26f, 11.96f, 13.0f, 12.49f)
            close()
        }
        path(fill = SolidColor(Color(0xFF000000))) {
            moveTo(17.5f, 14.33f)
            curveToRelative(-1.7f, 0.0f, -3.24f, 0.29f, -4.5f, 0.83f)
            verticalLineToRelative(1.66f)
            curveToRelative(1.13f, -0.64f, 2.7f, -0.99f, 4.5f, -0.99f)
            curveToRelative(0.88f, 0.0f, 1.73f, 0.09f, 2.5f, 0.26f)
            verticalLineToRelative(-1.52f)
            curveTo(19.21f, 14.41f, 18.36f, 14.33f, 17.5f, 14.33f)
            close()
        }
    }.build()
}
