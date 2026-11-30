package com.example.smartpet.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object SmartPetIcons {

    val Paw: ImageVector by lazy {
        ImageVector.Builder(
            name = "SmartPetPaw",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5.5f, 10.5f)
                arcTo(2.0f, 2.5f, 0f, true, true, 5.5f, 5.5f)
                arcTo(2.0f, 2.5f, 0f, true, true, 5.5f, 10.5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.5f, 7.8f)
                arcTo(2.0f, 2.5f, 0f, true, true, 9.5f, 2.8f)
                arcTo(2.0f, 2.5f, 0f, true, true, 9.5f, 7.8f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.5f, 7.8f)
                arcTo(2.0f, 2.5f, 0f, true, true, 14.5f, 2.8f)
                arcTo(2.0f, 2.5f, 0f, true, true, 14.5f, 7.8f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(18.5f, 10.5f)
                arcTo(2.0f, 2.5f, 0f, true, true, 18.5f, 5.5f)
                arcTo(2.0f, 2.5f, 0f, true, true, 18.5f, 10.5f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 10.5f)
                curveTo(8.5f, 10.5f, 6.2f, 13.4f, 6.2f, 16.1f)
                curveTo(6.2f, 18.4f, 7.8f, 20.0f, 9.8f, 20.0f)
                curveTo(10.8f, 20.0f, 11.4f, 19.4f, 12f, 19.4f)
                curveTo(12.6f, 19.4f, 13.2f, 20.0f, 14.2f, 20.0f)
                curveTo(16.2f, 20.0f, 17.8f, 18.4f, 17.8f, 16.1f)
                curveTo(17.8f, 13.4f, 15.5f, 10.5f, 12f, 10.5f)
                close()
            }
        }.build()
    }

    val Bluetooth: ImageVector by lazy {
        ImageVector.Builder(
            name = "SmartPetBluetooth",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 7.5f)
                lineTo(17f, 16.5f)
                lineTo(12f, 21f)
                lineTo(12f, 3f)
                lineTo(17f, 7.5f)
                lineTo(7f, 16.5f)
            }
        }.build()
    }

    val Clock: ImageVector by lazy {
        ImageVector.Builder(
            name = "SmartPetClock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7.5f)
                lineTo(12f, 12f)
                lineTo(15.5f, 14f)
            }
        }.build()
    }

    val Bowl: ImageVector by lazy {
        ImageVector.Builder(
            name = "SmartPetBowl",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.5f, 8.2f)
                arcTo(1.3f, 1.3f, 0f, true, true, 9.49f, 8.2f)
                close()
                moveTo(12.2f, 6.2f)
                arcTo(1.3f, 1.3f, 0f, true, true, 12.19f, 6.2f)
                close()
                moveTo(14.8f, 8.4f)
                arcTo(1.3f, 1.3f, 0f, true, true, 14.79f, 8.4f)
                close()
            }
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 12.5f)
                lineTo(20f, 12.5f)
                lineTo(18.2f, 19f)
                lineTo(5.8f, 19f)
                close()
            }
        }.build()
    }

    val Bolt: ImageVector by lazy {
        ImageVector.Builder(
            name = "SmartPetBolt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.2f, 2.5f)
                lineTo(5.5f, 13.2f)
                lineTo(11.3f, 13.2f)
                lineTo(10.2f, 21.5f)
                lineTo(18.5f, 10.6f)
                lineTo(12.7f, 10.6f)
                close()
            }
        }.build()
    }
}
