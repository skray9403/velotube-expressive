package com.velotube.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object VeloIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
                pathBuilder = block
            )
        }.build()

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            moveTo(20f, 11f); horizontalLineTo(7.83f); lineToRelative(5.59f, -5.59f)
            lineTo(12f, 4f); lineToRelative(-8f, 8f); lineToRelative(8f, 8f)
            lineToRelative(1.41f, -1.41f); lineTo(7.83f, 13f); horizontalLineTo(20f); verticalLineToRelative(-2f); close()
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") {
            moveTo(10f, 6f); lineTo(8.59f, 7.41f); lineTo(13.17f, 12f)
            lineToRelative(-4.58f, 4.59f); lineTo(10f, 18f); lineToRelative(6f, -6f); close()
        }
    }

    val KeyboardArrowDown: ImageVector by lazy {
        icon("KeyboardArrowDown") {
            moveTo(7.41f, 8.59f); lineTo(12f, 13.17f); lineToRelative(4.59f, -4.58f)
            lineTo(18f, 10f); lineToRelative(-6f, 6f); lineToRelative(-6f, -6f); close()
        }
    }

    val PlayArrow: ImageVector by lazy {
        icon("PlayArrow") {
            moveTo(8f, 5f); verticalLineToRelative(14f); lineToRelative(11f, -7f); close()
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            moveTo(6f, 19f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineTo(6f); verticalLineToRelative(14f); close()
            moveTo(14f, 5f); verticalLineToRelative(14f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineToRelative(-4f); close()
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            moveTo(15.5f, 14f); horizontalLineToRelative(-0.79f); lineToRelative(-0.28f, -0.27f)
            curveTo(15.41f, 12.59f, 16f, 11.11f, 16f, 9.5f)
            curveTo(16f, 5.91f, 13.09f, 3f, 9.5f, 3f)
            reflectiveCurveTo(3f, 5.91f, 3f, 9.5f)
            reflectiveCurveTo(5.91f, 16f, 9.5f, 16f)
            curveToRelative(1.61f, 0f, 3.09f, -0.59f, 4.23f, -1.57f)
            lineToRelative(0.27f, 0.28f); verticalLineToRelative(0.79f)
            lineToRelative(5f, 4.99f); lineTo(20.49f, 19f); lineToRelative(-4.99f, -5f); close()
            moveTo(9.5f, 14f); curveTo(7.01f, 14f, 5f, 11.99f, 5f, 9.5f)
            reflectiveCurveTo(7.01f, 5f, 9.5f, 5f)
            reflectiveCurveTo(14f, 7.01f, 14f, 9.5f)
            reflectiveCurveTo(11.99f, 14f, 9.5f, 14f); close()
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            moveTo(19f, 6.41f); lineTo(17.59f, 5f); lineTo(12f, 10.59f)
            lineTo(6.41f, 5f); lineTo(5f, 6.41f); lineTo(10.59f, 12f)
            lineTo(5f, 17.59f); lineTo(6.41f, 19f); lineTo(12f, 13.41f)
            lineTo(17.59f, 19f); lineTo(19f, 17.59f); lineTo(13.41f, 12f); close()
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            moveTo(9f, 16.17f); lineTo(4.83f, 12f); lineToRelative(-1.42f, 1.41f)
            lineTo(9f, 19f); lineTo(21f, 7f); lineToRelative(-1.41f, -1.41f); close()
        }
    }

    val MoreVert: ImageVector by lazy {
        icon("MoreVert") {
            moveTo(12f, 8f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f)
            reflectiveCurveToRelative(-2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f); close()
            moveTo(12f, 10f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
            moveTo(12f, 16f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
            reflectiveCurveToRelative(2f, -0.9f, 2f, -2f); reflectiveCurveToRelative(-0.9f, -2f, -2f, -2f); close()
        }
    }

    val Subscriptions: ImageVector by lazy {
        icon("Subscriptions") {
            moveTo(20f, 8f); horizontalLineTo(4f); verticalLineTo(6f); horizontalLineToRelative(16f); verticalLineToRelative(2f); close()
            moveTo(18f, 2f); horizontalLineTo(6f); verticalLineToRelative(2f); horizontalLineToRelative(12f); verticalLineTo(2f); close()
            moveTo(22f, 12f); verticalLineToRelative(8f); curveToRelative(0f, 1.1f, -0.9f, 2f, -2f, 2f)
            horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f); verticalLineToRelative(-8f)
            curveToRelative(0f, -1.1f, 0.9f, -2f, 2f, -2f); horizontalLineToRelative(16f); curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f); close()
            moveTo(10f, 12.73f); verticalLineToRelative(6.53f); lineToRelative(6f, -3.26f); lineToRelative(-6f, -3.27f); close()
        }
    }

    val VideoLibrary: ImageVector by lazy {
        icon("VideoLibrary") {
            moveTo(4f, 6f); horizontalLineTo(2f); verticalLineToRelative(14f); curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(14f); verticalLineToRelative(-2f); horizontalLineTo(4f); verticalLineTo(6f); close()
            moveTo(20f, 2f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(4f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(12f, 14.5f); verticalLineToRelative(-9f); lineToRelative(6f, 4.5f); lineToRelative(-6f, 4.5f); close()
        }
    }

    val Sync: ImageVector by lazy {
        icon("Sync") {
            moveTo(12f, 4f); verticalLineTo(1f); lineTo(8f, 5f); lineToRelative(4f, 4f); verticalLineTo(6f)
            curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f); curveToRelative(0f, 1.01f, -0.25f, 1.97f, -0.7f, 2.8f)
            lineToRelative(1.46f, 1.46f); curveTo(19.54f, 15.03f, 20f, 13.57f, 20f, 12f)
            curveToRelative(0f, -4.42f, -3.58f, -8f, -8f, -8f); close()
            moveTo(12f, 18f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f); curveToRelative(0f, -1.01f, 0.25f, -1.97f, 0.7f, -2.8f)
            lineTo(5.24f, 7.74f); curveTo(4.46f, 8.97f, 4f, 10.43f, 4f, 12f)
            curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f); verticalLineToRelative(3f); lineToRelative(4f, -4f); lineToRelative(-4f, -4f); verticalLineToRelative(3f); close()
        }
    }

    val Schedule: ImageVector by lazy {
        icon("Schedule") {
            moveTo(11.99f, 2f); curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.47f, 10f, 9.99f, 10f)
            curveTo(17.52f, 22f, 22f, 17.52f, 22f, 12f); reflectiveCurveTo(17.52f, 2f, 11.99f, 2f); close()
            moveTo(12f, 20f); curveToRelative(-4.42f, 0f, -8f, -3.58f, -8f, -8f); reflectiveCurveToRelative(3.58f, -8f, 8f, -8f)
            reflectiveCurveToRelative(8f, 3.58f, 8f, 8f); reflectiveCurveToRelative(-3.58f, 8f, -8f, 8f); close()
            moveTo(12.5f, 7f); horizontalLineTo(11f); verticalLineToRelative(6f); lineToRelative(5.25f, 3.15f)
            lineToRelative(0.75f, -1.23f); lineToRelative(-4.5f, -2.67f); close()
        }
    }

    val PlaylistAdd: ImageVector by lazy {
        icon("PlaylistAdd") {
            moveTo(14f, 10f); horizontalLineTo(2f); verticalLineToRelative(2f); horizontalLineToRelative(12f); verticalLineToRelative(-2f); close()
            moveTo(14f, 6f); horizontalLineTo(2f); verticalLineToRelative(2f); horizontalLineToRelative(12f); verticalLineTo(6f); close()
            moveTo(18f, 14f); verticalLineToRelative(-4f); horizontalLineToRelative(-2f); verticalLineToRelative(4f); horizontalLineToRelative(-4f)
            verticalLineToRelative(2f); horizontalLineToRelative(4f); verticalLineToRelative(4f); horizontalLineToRelative(2f); verticalLineToRelative(-4f)
            horizontalLineToRelative(4f); verticalLineToRelative(-2f); horizontalLineToRelative(-4f); close()
            moveTo(2f, 16f); horizontalLineToRelative(8f); verticalLineToRelative(-2f); horizontalLineTo(2f); verticalLineToRelative(2f); close()
        }
    }

    val Person: ImageVector by lazy {
        icon("Person") {
            moveTo(12f, 12f); curveToRelative(2.21f, 0f, 4f, -1.79f, 4f, -4f); reflectiveCurveToRelative(-1.79f, -4f, -4f, -4f)
            reflectiveCurveToRelative(-4f, 1.79f, -4f, 4f); reflectiveCurveToRelative(1.79f, 4f, 4f, 4f); close()
            moveTo(12f, 14f); curveToRelative(-2.67f, 0f, -8f, 1.34f, -8f, 4f); verticalLineToRelative(2f); horizontalLineToRelative(16f)
            verticalLineToRelative(-2f); curveToRelative(0f, -2.66f, -5.33f, -4f, -8f, -4f); close()
        }
    }

    val ContentCopy: ImageVector by lazy {
        icon("ContentCopy") {
            moveTo(16f, 1f); horizontalLineTo(4f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
            horizontalLineToRelative(2f); verticalLineTo(3f); horizontalLineToRelative(12f); verticalLineTo(1f); close()
            moveTo(19f, 5f); horizontalLineTo(8f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(14f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(11f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(7f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(19f, 21f); horizontalLineTo(8f); verticalLineTo(7f); horizontalLineToRelative(11f); verticalLineToRelative(14f); close()
        }
    }

    val NotInterested: ImageVector by lazy {
        icon("NotInterested") {
            moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f); reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f); reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
            moveTo(4f, 12f); curveToRelative(0f, -4.42f, 3.58f, -8f, 8f, -8f); curveToRelative(1.85f, 0f, 3.55f, 0.63f, 4.9f, 1.69f)
            lineTo(5.69f, 16.9f); curveTo(4.63f, 15.55f, 4f, 13.85f, 4f, 12f); close()
            moveTo(12f, 20f); curveToRelative(-1.85f, 0f, -3.55f, -0.63f, -4.9f, -1.69f)
            lineTo(18.31f, 7.1f); curveTo(19.37f, 8.45f, 20f, 10.15f, 20f, 12f)
            curveToRelative(0f, 4.42f, -3.58f, 8f, -8f, 8f); close()
        }
    }

    val Bookmark: ImageVector by lazy {
        icon("Bookmark") {
            moveTo(17f, 3f); horizontalLineTo(7f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(16f)
            lineToRelative(7f, -3f); lineToRelative(7f, 3f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
        }
    }

    val BookmarkBorder: ImageVector by lazy {
        icon("BookmarkBorder") {
            moveTo(17f, 3f); horizontalLineTo(7f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(16f)
            lineToRelative(7f, -3f); lineToRelative(7f, 3f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(17f, 18f); lineToRelative(-5f, -2.18f); lineTo(7f, 18f); verticalLineTo(5f); horizontalLineToRelative(10f); verticalLineToRelative(13f); close()
        }
    }

    val ThumbUp: ImageVector by lazy {
        icon("ThumbUp") {
            moveTo(1f, 21f); horizontalLineToRelative(4f); verticalLineTo(9f); horizontalLineTo(1f); verticalLineToRelative(12f); close()
            moveTo(23f, 10f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); horizontalLineToRelative(-6.31f)
            lineToRelative(0.95f, -4.57f); lineToRelative(0.03f, -0.32f); curveToRelative(0f, -0.41f, -0.17f, -0.79f, -0.44f, -1.06f)
            lineTo(14.17f, 1f); lineTo(7.59f, 7.59f); curveTo(7.22f, 7.95f, 7f, 8.45f, 7f, 9f); verticalLineToRelative(10f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(9f); curveToRelative(0.83f, 0f, 1.54f, -0.5f, 1.84f, -1.22f)
            lineToRelative(3.02f, -7.05f); curveToRelative(0.09f, -0.23f, 0.14f, -0.47f, 0.14f, -0.73f); verticalLineToRelative(-2f); close()
        }
    }

    val ThumbDown: ImageVector by lazy {
        icon("ThumbDown") {
            moveTo(15f, 3f); horizontalLineTo(6f); curveToRelative(-0.83f, 0f, -1.54f, 0.5f, -1.84f, 1.22f)
            lineToRelative(-3.02f, 7.05f); curveToRelative(-0.09f, 0.23f, -0.14f, 0.47f, -0.14f, 0.73f); verticalLineToRelative(2f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(6.31f); lineToRelative(-0.95f, 4.57f)
            lineToRelative(-0.03f, 0.32f); curveToRelative(0f, 0.41f, 0.17f, 0.79f, 0.44f, 1.06f); lineTo(9.83f, 23f)
            lineToRelative(6.59f, -6.59f); curveToRelative(0.36f, -0.36f, 0.58f, -0.86f, 0.58f, -1.41f); verticalLineTo(5f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(19f, 3f); verticalLineToRelative(12f); horizontalLineToRelative(4f); verticalLineTo(3f); horizontalLineToRelative(-4f); close()
        }
    }

    val Share: ImageVector by lazy {
        icon("Share") {
            moveTo(18f, 16.08f); curveToRelative(-0.76f, 0f, -1.44f, 0.3f, -1.96f, 0.77f); lineTo(8.91f, 12.7f)
            curveToRelative(0.05f, -0.23f, 0.09f, -0.46f, 0.09f, -0.7f); reflectiveCurveToRelative(-0.04f, -0.47f, -0.09f, -0.7f)
            lineToRelative(7.05f, -4.11f); curveToRelative(0.54f, 0.5f, 1.25f, 0.81f, 2.04f, 0.81f)
            curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f); reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f)
            reflectiveCurveToRelative(-3f, 1.34f, -3f, 3f); curveToRelative(0f, 0.24f, 0.04f, 0.47f, 0.09f, 0.7f)
            lineTo(8.04f, 9.81f); curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f); curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
            reflectiveCurveToRelative(1.34f, 3f, 3f, 3f); curveToRelative(0.79f, 0f, 1.5f, -0.31f, 2.04f, -0.81f)
            lineToRelative(7.12f, 4.16f); curveToRelative(-0.05f, 0.21f, -0.08f, 0.43f, -0.08f, 0.65f)
            curveToRelative(0f, 1.61f, 1.31f, 2.92f, 2.92f, 2.92f); reflectiveCurveToRelative(2.92f, -1.31f, 2.92f, -2.92f)
            reflectiveCurveToRelative(-1.31f, -2.92f, -2.92f, -2.92f); close()
        }
    }

    val Cast: ImageVector by lazy {
        icon("Cast") {
            moveTo(21f, 3f); horizontalLineTo(3f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(3f)
            horizontalLineToRelative(2f); verticalLineTo(5f); horizontalLineToRelative(18f); verticalLineToRelative(14f)
            horizontalLineToRelative(-7f); verticalLineToRelative(2f); horizontalLineToRelative(7f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(5f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(1f, 18f); verticalLineToRelative(3f); horizontalLineToRelative(3f); curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f); close()
            moveTo(1f, 14f); verticalLineToRelative(2f); curveToRelative(2.76f, 0f, 5f, 2.24f, 5f, 5f); horizontalLineToRelative(2f)
            curveToRelative(0f, -3.87f, -3.13f, -7f, -7f, -7f); close()
            moveTo(1f, 10f); verticalLineToRelative(2f); curveToRelative(4.97f, 0f, 9f, 4.03f, 9f, 9f); horizontalLineToRelative(2f)
            curveToRelative(0f, -6.08f, -4.93f, -11f, -11f, -11f); close()
        }
    }

    val ClosedCaption: ImageVector by lazy {
        icon("ClosedCaption") {
            moveTo(19f, 4f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(6f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(11f, 11f); horizontalLineTo(9.5f); verticalLineToRelative(-0.5f); horizontalLineToRelative(-2f)
            verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineTo(13f); horizontalLineTo(11f); verticalLineToRelative(1f)
            curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f); horizontalLineTo(7f); curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
            verticalLineToRelative(-4f); curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f); horizontalLineToRelative(3f)
            curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f); verticalLineToRelative(1f); close()
            moveTo(18f, 11f); horizontalLineToRelative(-1.5f); verticalLineToRelative(-0.5f); horizontalLineToRelative(-2f)
            verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineTo(13f); horizontalLineTo(18f); verticalLineToRelative(1f)
            curveToRelative(0f, 0.55f, -0.45f, 1f, -1f, 1f); horizontalLineToRelative(-3f); curveToRelative(-0.55f, 0f, -1f, -0.45f, -1f, -1f)
            verticalLineToRelative(-4f); curveToRelative(0f, -0.55f, 0.45f, -1f, 1f, -1f); horizontalLineToRelative(3f)
            curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f); verticalLineToRelative(1f); close()
        }
    }

    val ClosedCaptionOff: ImageVector by lazy {
        icon("ClosedCaptionOff") {
            moveTo(19f, 4f); horizontalLineTo(5f); curveToRelative(-1.11f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f); horizontalLineToRelative(14f); curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(6f); curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(19f, 18f); horizontalLineTo(5f); verticalLineTo(6f); horizontalLineToRelative(14f); verticalLineToRelative(12f); close()
            moveTo(7f, 15f); horizontalLineToRelative(3f); curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f); verticalLineToRelative(-1f)
            horizontalLineTo(9.5f); verticalLineToRelative(0.5f); horizontalLineToRelative(-2f); verticalLineToRelative(-3f)
            horizontalLineToRelative(2f); verticalLineToRelative(0.5f); horizontalLineTo(11f); verticalLineToRelative(-1f)
            curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f); horizontalLineTo(7f); curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
            verticalLineToRelative(4f); curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f); close()
            moveTo(14f, 15f); horizontalLineToRelative(3f); curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f); verticalLineToRelative(-1f)
            horizontalLineToRelative(-1.5f); verticalLineToRelative(0.5f); horizontalLineToRelative(-2f); verticalLineToRelative(-3f)
            horizontalLineToRelative(2f); verticalLineToRelative(0.5f); horizontalLineTo(18f); verticalLineToRelative(-1f)
            curveToRelative(0f, -0.55f, -0.45f, -1f, -1f, -1f); horizontalLineToRelative(-3f); curveToRelative(-0.55f, 0f, -1f, 0.45f, -1f, 1f)
            verticalLineToRelative(4f); curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f); close()
        }
    }

    val Fullscreen: ImageVector by lazy {
        icon("Fullscreen") {
            moveTo(7f, 14f); horizontalLineTo(5f); verticalLineToRelative(5f); horizontalLineToRelative(5f); verticalLineToRelative(-2f); horizontalLineTo(7f); verticalLineToRelative(-3f); close()
            moveTo(5f, 10f); horizontalLineToRelative(2f); verticalLineTo(7f); horizontalLineToRelative(3f); verticalLineTo(5f); horizontalLineTo(5f); verticalLineToRelative(5f); close()
            moveTo(17f, 17f); horizontalLineToRelative(-3f); verticalLineToRelative(2f); horizontalLineToRelative(5f); verticalLineToRelative(-5f); horizontalLineToRelative(-2f); verticalLineToRelative(3f); close()
            moveTo(14f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineTo(5f); horizontalLineToRelative(-5f); close()
        }
    }

    val FullscreenExit: ImageVector by lazy {
        icon("FullscreenExit") {
            moveTo(5f, 16f); horizontalLineToRelative(3f); verticalLineToRelative(3f); horizontalLineToRelative(2f); verticalLineToRelative(-5f); horizontalLineTo(5f); verticalLineToRelative(2f); close()
            moveTo(8f, 8f); horizontalLineTo(5f); verticalLineToRelative(2f); horizontalLineToRelative(5f); verticalLineTo(5f); horizontalLineTo(8f); verticalLineToRelative(3f); close()
            moveTo(14f, 19f); horizontalLineToRelative(2f); verticalLineToRelative(-3f); horizontalLineToRelative(3f); verticalLineToRelative(-2f); horizontalLineToRelative(-5f); verticalLineToRelative(5f); close()
            moveTo(16f, 8f); verticalLineTo(5f); horizontalLineToRelative(-2f); verticalLineToRelative(5f); horizontalLineToRelative(5f); verticalLineTo(8f); horizontalLineToRelative(-3f); close()
        }
    }

    val Replay10: ImageVector by lazy {
        icon("Replay10") {
            moveTo(11.99f, 5f); verticalLineTo(1f); lineToRelative(-5f, 5f); lineToRelative(5f, 5f); verticalLineTo(7f)
            curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f); reflectiveCurveToRelative(-2.69f, 6f, -6f, 6f)
            reflectiveCurveToRelative(-6f, -2.69f, -6f, -6f); horizontalLineToRelative(-2f)
            curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f); reflectiveCurveToRelative(8f, -3.58f, 8f, -8f)
            reflectiveCurveToRelative(-3.58f, -8f, -8f, -8f); close()
        }
    }

    val Forward10: ImageVector by lazy {
        icon("Forward10") {
            moveTo(18f, 13f); curveToRelative(0f, 3.31f, -2.69f, 6f, -6f, 6f); reflectiveCurveToRelative(-6f, -2.69f, -6f, -6f)
            reflectiveCurveToRelative(2.69f, -6f, 6f, -6f); verticalLineToRelative(4f); lineToRelative(5f, -5f); lineToRelative(-5f, -5f); verticalLineToRelative(4f)
            curveToRelative(-4.42f, 0f, -8f, 3.58f, -8f, 8f); reflectiveCurveToRelative(3.58f, 8f, 8f, 8f)
            reflectiveCurveToRelative(8f, -3.58f, 8f, -8f); horizontalLineToRelative(-2f); close()
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            moveTo(19.14f, 12.94f)
            curveToRelative(0.04f, -0.3f, 0.06f, -0.61f, 0.06f, -0.94f)
            curveToRelative(0f, -0.32f, -0.02f, -0.64f, -0.07f, -0.94f)
            lineToRelative(2.03f, -1.58f)
            curveToRelative(0.18f, -0.14f, 0.23f, -0.41f, 0.12f, -0.61f)
            lineToRelative(-1.92f, -3.32f)
            curveToRelative(-0.12f, -0.22f, -0.37f, -0.29f, -0.59f, -0.22f)
            lineToRelative(-2.39f, 0.96f)
            curveToRelative(-0.5f, -0.38f, -1.03f, -0.7f, -1.62f, -0.94f)
            lineTo(14.4f, 2.81f)
            curveToRelative(-0.04f, -0.24f, -0.24f, -0.41f, -0.48f, -0.41f)
            horizontalLineToRelative(-3.84f)
            curveToRelative(-0.24f, 0f, -0.43f, 0.17f, -0.47f, 0.41f)
            lineTo(9.25f, 5.35f)
            curveToRelative(-0.59f, 0.24f, -1.13f, 0.57f, -1.62f, 0.94f)
            lineToRelative(-2.39f, -0.96f)
            curveToRelative(-0.22f, -0.08f, -0.47f, 0f, -0.59f, 0.22f)
            lineTo(2.74f, 8.87f)
            curveToRelative(-0.12f, 0.21f, -0.08f, 0.47f, 0.12f, 0.61f)
            lineToRelative(2.03f, 1.58f)
            curveToRelative(-0.05f, 0.3f, -0.09f, 0.63f, -0.09f, 0.94f)
            reflectiveCurveToRelative(0.02f, 0.64f, 0.07f, 0.94f)
            lineToRelative(-2.03f, 1.58f)
            curveToRelative(-0.18f, 0.14f, -0.23f, 0.41f, -0.12f, 0.61f)
            lineToRelative(1.92f, 3.32f)
            curveToRelative(0.12f, 0.22f, 0.37f, 0.29f, 0.59f, 0.22f)
            lineToRelative(2.39f, -0.96f)
            curveToRelative(0.5f, 0.38f, 1.03f, 0.7f, 1.62f, 0.94f)
            lineToRelative(0.36f, 2.54f)
            curveToRelative(0.05f, 0.24f, 0.24f, 0.41f, 0.48f, 0.41f)
            horizontalLineToRelative(3.84f)
            curveToRelative(0.24f, 0f, 0.44f, -0.17f, 0.47f, -0.41f)
            lineToRelative(0.36f, -2.54f)
            curveToRelative(0.59f, -0.24f, 1.13f, -0.56f, 1.62f, -0.94f)
            lineToRelative(2.39f, 0.96f)
            curveToRelative(0.22f, 0.08f, 0.47f, 0f, 0.59f, -0.22f)
            lineToRelative(1.92f, -3.32f)
            curveToRelative(0.12f, -0.22f, 0.07f, -0.47f, -0.12f, -0.61f)
            lineTo(19.14f, 12.94f); close()
            moveTo(12f, 15.6f)
            curveToRelative(-1.98f, 0f, -3.6f, -1.62f, -3.6f, -3.6f)
            reflectiveCurveToRelative(1.62f, -3.6f, 3.6f, -3.6f)
            reflectiveCurveToRelative(3.6f, 1.62f, 3.6f, 3.6f)
            reflectiveCurveToRelative(-1.62f, 3.6f, -3.6f, 3.6f); close()
        }
    }

    val Tune: ImageVector by lazy {
        icon("Tune") {
            moveTo(3f, 17f); verticalLineToRelative(2f); horizontalLineToRelative(6f); verticalLineToRelative(-2f); horizontalLineTo(3f); close()
            moveTo(3f, 5f); verticalLineToRelative(2f); horizontalLineToRelative(10f); verticalLineTo(5f); horizontalLineTo(3f); close()
            moveTo(13f, 21f); verticalLineToRelative(-2f); horizontalLineToRelative(8f); verticalLineToRelative(-2f); horizontalLineToRelative(-8f); verticalLineToRelative(-2f); horizontalLineToRelative(-2f); verticalLineToRelative(6f); horizontalLineToRelative(2f); close()
            moveTo(7f, 9f); verticalLineToRelative(2f); horizontalLineTo(3f); verticalLineToRelative(2f); horizontalLineToRelative(4f); verticalLineToRelative(2f); horizontalLineToRelative(2f); verticalLineTo(9f); horizontalLineTo(7f); close()
            moveTo(21f, 13f); verticalLineToRelative(-2f); horizontalLineTo(11f); verticalLineToRelative(2f); horizontalLineToRelative(10f); close()
            moveTo(15f, 9f); horizontalLineToRelative(2f); verticalLineTo(7f); horizontalLineToRelative(4f); verticalLineTo(5f); horizontalLineToRelative(-4f); verticalLineTo(3f); horizontalLineToRelative(-2f); verticalLineToRelative(6f); close()
        }
    }

    val Speed: ImageVector by lazy {
        icon("Speed") {
            moveTo(20.38f, 8.57f); lineToRelative(-1.23f, 1.85f); curveToRelative(0.47f, 1.24f, 0.52f, 2.61f, 0.12f, 3.92f)
            lineToRelative(-0.42f, 1.38f); horizontalLineTo(5.15f); lineToRelative(-0.42f, -1.38f)
            curveToRelative(-0.4f, -1.31f, -0.35f, -2.68f, 0.12f, -3.92f); lineToRelative(-1.23f, -1.85f)
            curveToRelative(-0.77f, 1.54f, -1.03f, 3.31f, -0.68f, 5.06f); lineToRelative(0.62f, 2.04f)
            curveToRelative(0.18f, 0.59f, 0.72f, 0.99f, 1.34f, 0.99f); horizontalLineToRelative(14.2f)
            curveToRelative(0.62f, 0f, 1.16f, -0.4f, 1.34f, -0.99f); lineToRelative(0.62f, -2.04f)
            curveToRelative(0.35f, -1.75f, 0.09f, -3.52f, -0.68f, -5.06f); close()
            moveTo(10.59f, 15.41f); curveToRelative(0.78f, 0.78f, 2.05f, 0.78f, 2.83f, 0f)
            lineToRelative(5.66f, -8.49f); lineToRelative(-8.49f, 5.66f)
            curveToRelative(-0.78f, 0.78f, -0.78f, 2.05f, 0f, 2.83f); close()
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            moveTo(18f, 8f); horizontalLineToRelative(-1f); verticalLineTo(6f)
            curveToRelative(0f, -2.76f, -2.24f, -5f, -5f, -5f); reflectiveCurveTo(7f, 3.24f, 7f, 6f); verticalLineToRelative(2f)
            horizontalLineTo(6f); curveToRelative(-1.1f, 0f, -2f, 0.9f, -2f, 2f); verticalLineToRelative(10f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f); horizontalLineToRelative(12f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f); verticalLineTo(10f)
            curveToRelative(0f, -1.1f, -0.9f, -2f, -2f, -2f); close()
            moveTo(12f, 17f); curveToRelative(-1.1f, 0f, -2f, -0.9f, -2f, -2f)
            reflectiveCurveToRelative(0.9f, -2f, 2f, -2f); reflectiveCurveToRelative(2f, 0.9f, 2f, 2f)
            reflectiveCurveToRelative(-0.9f, 2f, -2f, 2f); close()
            moveTo(15.1f, 8f); horizontalLineTo(8.9f); verticalLineTo(6f)
            curveToRelative(0f, -1.71f, 1.39f, -3.1f, 3.1f, -3.1f); reflectiveCurveToRelative(3.1f, 1.39f, 3.1f, 3.1f)
            verticalLineToRelative(2f); close()
        }
    }

    val Loop: ImageVector by lazy {
        icon("Loop") {
            moveTo(12f, 4f); verticalLineTo(1f); lineTo(8f, 5f); lineToRelative(4f, 4f); verticalLineTo(6f)
            curveToRelative(3.31f, 0f, 6f, 2.69f, 6f, 6f); curveToRelative(0f, 1.01f, -0.25f, 1.97f, -0.7f, 2.8f)
            lineToRelative(1.46f, 1.46f); curveTo(19.54f, 15.03f, 20f, 13.57f, 20f, 12f)
            curveToRelative(0f, -4.42f, -3.58f, -8f, -8f, -8f); close()
            moveTo(12f, 18f); curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
            curveToRelative(0f, -1.01f, 0.25f, -1.97f, 0.7f, -2.8f); lineTo(5.24f, 7.74f)
            curveTo(4.46f, 8.97f, 4f, 10.43f, 4f, 12f); curveToRelative(0f, 4.42f, 3.58f, 8f, 8f, 8f)
            verticalLineToRelative(3f); lineToRelative(4f, -4f); lineToRelative(-4f, -4f); verticalLineToRelative(3f); close()
        }
    }

    val Timer: ImageVector by lazy {
        icon("Timer") {
            moveTo(15f, 1f); horizontalLineTo(9f); verticalLineToRelative(2f); horizontalLineToRelative(6f); verticalLineTo(1f); close()
            moveTo(11f, 14f); horizontalLineToRelative(2f); verticalLineTo(8f); horizontalLineToRelative(-2f); verticalLineToRelative(6f); close()
            moveTo(19.03f, 7.39f); lineToRelative(1.42f, -1.42f); curveToRelative(-0.43f, -0.51f, -0.9f, -0.99f, -1.41f, -1.41f)
            lineToRelative(-1.42f, 1.42f); curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
            curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f); reflectiveCurveToRelative(4.02f, 9f, 9f, 9f)
            reflectiveCurveToRelative(9f, -4.03f, 9f, -9f); curveToRelative(0f, -2.12f, -0.74f, -4.07f, -1.97f, -5.61f); close()
            moveTo(12f, 20f); curveToRelative(-3.87f, 0f, -7f, -3.13f, -7f, -7f)
            reflectiveCurveToRelative(3.13f, -7f, 7f, -7f); reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
            reflectiveCurveToRelative(-3.13f, 7f, -7f, 7f); close()
        }
    }

    val Equalizer: ImageVector by lazy {
        icon("Equalizer") {
            moveTo(10f, 20f); horizontalLineToRelative(4f); verticalLineTo(4f); horizontalLineToRelative(-4f); verticalLineToRelative(16f); close()
            moveTo(4f, 20f); horizontalLineToRelative(4f); verticalLineToRelative(-8f); horizontalLineTo(4f); verticalLineToRelative(8f); close()
            moveTo(16f, 9f); verticalLineToRelative(11f); horizontalLineToRelative(4f); verticalLineTo(9f); horizontalLineToRelative(-4f); close()
        }
    }

    val AudioTrack: ImageVector by lazy {
        icon("AudioTrack") {
            moveTo(12f, 3f); verticalLineToRelative(10.55f)
            curveToRelative(-0.59f, -0.34f, -1.27f, -0.55f, -2f, -0.55f)
            curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f); reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
            reflectiveCurveToRelative(4f, -1.79f, 4f, -4f); verticalLineTo(7f); horizontalLineToRelative(4f)
            verticalLineTo(3f); horizontalLineToRelative(-6f); close()
        }
    }

    val Ambient: ImageVector by lazy {
        icon("Ambient") {
            moveTo(12f, 2f); lineTo(14.5f, 9.5f); lineTo(22f, 12f); lineTo(14.5f, 14.5f)
            lineTo(12f, 22f); lineTo(9.5f, 14.5f); lineTo(2f, 12f); lineTo(9.5f, 9.5f); close()
        }
    }
}
