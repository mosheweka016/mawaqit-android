package com.mstudio.mawaqit.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class MqIcon {
    Home, Compass, Book, Sparkle, Person, Bell, BellOff, Clock, Moon, Sun, Pin, Search,
    Chevron, Back, Bookmark, Share, Play, Pause, Next, Prev, Gear, Edit, Trash, Alert,
    Check, Plus, Minus, Wifi, WifiOff, Refresh, Kaaba, Download, Cloud, User, Google, Lock,
    Calendar
}

@Composable
fun MqIc(icon: MqIcon, size: Dp = 24.dp, color: Color, stroke: Float = 1.7f, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.then(Modifier.size(size))) {
        val s = this.size.minDimension / 24f
        fun p(x: Float) = x * s
        val st = Stroke(width = stroke * s, cap = StrokeCap.Round)
        val c = color
        when (icon) {
            MqIcon.Home -> {
                val path = Path().apply {
                    moveTo(p(3f), p(11f)); lineTo(p(12f), p(3.5f)); lineTo(p(21f), p(11f))
                }
                drawPath(path, c, style = st)
                val body = Path().apply {
                    moveTo(p(5.5f), p(10f)); lineTo(p(5.5f), p(20f)); lineTo(p(18.5f), p(20f)); lineTo(p(18.5f), p(10f))
                }
                drawPath(body, c, style = st)
            }
            MqIcon.Compass -> {
                drawCircle(c, radius = p(9f), center = Offset(p(12f), p(12f)), style = st)
                val n = Path().apply { moveTo(p(15.5f), p(8.5f)); lineTo(p(10.5f), p(10.5f)); lineTo(p(8.5f), p(15.5f)); lineTo(p(13.5f), p(13.5f)); close() }
                drawPath(n, c, style = Stroke(width = 1.4f * s, cap = StrokeCap.Round))
            }
            MqIcon.Book -> {
                val l = Path().apply { moveTo(p(12f), p(6f)); lineTo(p(12f), p(20f)) }
                drawPath(l, c, style = st)
                val a = Path().apply { moveTo(p(12f), p(6f)); quadraticBezierTo(p(8f), p(4f), p(4f), p(5f)); lineTo(p(4f), p(19f)); quadraticBezierTo(p(8f), p(18f), p(12f), p(20f)) }
                drawPath(a, c, style = st)
                val b = Path().apply { moveTo(p(12f), p(6f)); quadraticBezierTo(p(16f), p(4f), p(20f), p(5f)); lineTo(p(20f), p(19f)); quadraticBezierTo(p(16f), p(18f), p(12f), p(20f)) }
                drawPath(b, c, style = st)
            }
            MqIcon.Sparkle -> {
                fun star(cx: Float, cy: Float, r: Float) {
                    val path = Path().apply {
                        moveTo(p(cx), p(cy - r))
                        quadraticBezierTo(p(cx + r * 0.22f), p(cy - r * 0.22f), p(cx + r), p(cy))
                        quadraticBezierTo(p(cx + r * 0.22f), p(cy + r * 0.22f), p(cx), p(cy + r))
                        quadraticBezierTo(p(cx - r * 0.22f), p(cy + r * 0.22f), p(cx - r), p(cy))
                        quadraticBezierTo(p(cx - r * 0.22f), p(cy - r * 0.22f), p(cx), p(cy - r))
                        close()
                    }
                    drawPath(path, c, style = Stroke(width = 1.5f * s, cap = StrokeCap.Round))
                }
                star(11f, 11f, 7f); star(18.5f, 18.5f, 3.5f)
            }
            MqIcon.Person -> {
                drawCircle(c, radius = p(3.6f), center = Offset(p(12f), p(8f)), style = st)
                val path = Path().apply { moveTo(p(4.8f), p(20f)); quadraticBezierTo(p(12f), p(12.5f), p(19.2f), p(20f)) }
                drawPath(path, c, style = st)
            }
            MqIcon.User -> {
                drawCircle(c, radius = p(3.4f), center = Offset(p(12f), p(8.5f)), style = st)
                drawCircle(c, radius = p(8f), center = Offset(p(12f), p(12f)), style = st)
            }
            MqIcon.Bell -> {
                val path = Path().apply {
                    moveTo(p(6f), p(16f)); lineTo(p(6f), p(11f))
                    quadraticBezierTo(p(6f), p(5.5f), p(12f), p(5.5f))
                    quadraticBezierTo(p(18f), p(5.5f), p(18f), p(11f))
                    lineTo(p(18f), p(16f)); lineTo(p(20f), p(18f)); lineTo(p(4f), p(18f)); close()
                }
                drawPath(path, c, style = st)
                val cl = Path().apply { moveTo(p(10f), p(20f)); quadraticBezierTo(p(12f), p(21.5f), p(14f), p(20f)) }
                drawPath(cl, c, style = st)
            }
            MqIcon.BellOff -> {
                val path = Path().apply {
                    moveTo(p(6f), p(16f)); lineTo(p(6f), p(11f))
                    quadraticBezierTo(p(6f), p(5.5f), p(12f), p(5.5f))
                    quadraticBezierTo(p(18f), p(5.5f), p(18f), p(11f))
                    lineTo(p(18f), p(16f)); lineTo(p(20f), p(18f)); lineTo(p(4f), p(18f)); close()
                }
                drawPath(path, c, style = st)
                drawLine(c, Offset(p(4f), p(4f)), Offset(p(20f), p(20f)), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
            }
            MqIcon.Clock -> {
                drawCircle(c, radius = p(8.6f), center = Offset(p(12f), p(12f)), style = st)
                drawLine(c, Offset(p(12f), p(7.5f)), Offset(p(12f), p(12f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(12f), p(12f)), Offset(p(15.5f), p(13.6f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
            }
            MqIcon.Moon -> {
                val path = Path().apply {
                    moveTo(p(16.5f), p(4.5f))
                    quadraticBezierTo(p(7f), p(6.5f), p(8.5f), p(14f))
                    quadraticBezierTo(p(10f), p(19.5f), p(16.5f), p(19.5f))
                    quadraticBezierTo(p(10.5f), p(16.5f), p(11.5f), p(11f))
                    quadraticBezierTo(p(12.5f), p(6.5f), p(16.5f), p(4.5f))
                    close()
                }
                drawPath(path, c, style = Stroke(width = 1.6f * s, cap = StrokeCap.Round))
            }
            MqIcon.Sun -> {
                drawCircle(c, radius = p(4.4f), center = Offset(p(12f), p(12f)), style = st)
                val rays = listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)
                for (a in rays) {
                    val rad = Math.toRadians(a.toDouble())
                    val dx = Math.cos(rad).toFloat(); val dy = Math.sin(rad).toFloat()
                    drawLine(c, Offset(p(12f) + dx * p(6.6f), p(12f) + dy * p(6.6f)), Offset(p(12f) + dx * p(8.8f), p(12f) + dy * p(8.8f)), strokeWidth = 1.6f * s, cap = StrokeCap.Round)
                }
            }
            MqIcon.Pin -> {
                val path = Path().apply {
                    moveTo(p(12f), p(21f))
                    quadraticBezierTo(p(5f), p(13.5f), p(5f), p(9.5f))
                    quadraticBezierTo(p(5f), p(3.5f), p(12f), p(3.5f))
                    quadraticBezierTo(p(19f), p(3.5f), p(19f), p(9.5f))
                    quadraticBezierTo(p(19f), p(13.5f), p(12f), p(21f))
                    close()
                }
                drawPath(path, c, style = st)
                drawCircle(c, radius = p(2.4f), center = Offset(p(12f), p(9.4f)), style = Stroke(width = 1.5f * s))
            }
            MqIcon.Search -> {
                drawCircle(c, radius = p(6.4f), center = Offset(p(10.5f), p(10.5f)), style = st)
                drawLine(c, Offset(p(15.4f), p(15.4f)), Offset(p(20.5f), p(20.5f)), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
            }
            MqIcon.Chevron -> {
                val path = Path().apply { moveTo(p(14.5f), p(6f)); lineTo(p(9f), p(12f)); lineTo(p(14.5f), p(18f)) }
                drawPath(path, c, style = st)
            }
            MqIcon.Back -> {
                val path = Path().apply { moveTo(p(9f), p(6f)); lineTo(p(15f), p(12f)); lineTo(p(9f), p(18f)) }
                drawPath(path, c, style = st)
            }
            MqIcon.Calendar -> {
                // A month grid: rounded frame, two hanging rings, a header line and four day cells.
                val frame = Path().apply {
                    moveTo(p(4f), p(6.5f)); lineTo(p(20f), p(6.5f))
                    lineTo(p(20f), p(20f)); lineTo(p(4f), p(20f)); close()
                }
                drawPath(frame, c, style = st)
                drawLine(c, Offset(p(4f), p(10.5f)), Offset(p(20f), p(10.5f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(8.5f), p(3.5f)), Offset(p(8.5f), p(6.5f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(15.5f), p(3.5f)), Offset(p(15.5f), p(6.5f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                listOf(8f to 14.5f, 12f to 14.5f, 16f to 14.5f, 8f to 17.5f, 12f to 17.5f).forEach { (x, y) ->
                    drawCircle(c, radius = 0.9f * s, center = Offset(p(x), p(y)))
                }
            }
            MqIcon.Bookmark -> {
                val path = Path().apply { moveTo(p(6.5f), p(4f)); lineTo(p(17.5f), p(4f)); lineTo(p(17.5f), p(20f)); lineTo(p(12f), p(15.5f)); lineTo(p(6.5f), p(20f)); close() }
                drawPath(path, c, style = st)
            }
            MqIcon.Share -> {
                val path = Path().apply { moveTo(p(12f), p(16f)); lineTo(p(12f), p(4f)) }
                drawPath(path, c, style = st)
                val ar = Path().apply { moveTo(p(8f), p(8f)); lineTo(p(12f), p(4f)); lineTo(p(16f), p(8f)) }
                drawPath(ar, c, style = st)
                val box = Path().apply { moveTo(p(5f), p(13f)); lineTo(p(5f), p(20f)); lineTo(p(19f), p(20f)); lineTo(p(19f), p(13f)) }
                drawPath(box, c, style = st)
            }
            MqIcon.Play -> {
                val path = Path().apply { moveTo(p(8f), p(5.5f)); lineTo(p(18.5f), p(12f)); lineTo(p(8f), p(18.5f)); close() }
                drawPath(path, c)
            }
            MqIcon.Pause -> {
                drawLine(c, Offset(p(9.5f), p(5.5f)), Offset(p(9.5f), p(18.5f)), strokeWidth = 2.4f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(15f), p(5.5f)), Offset(p(15f), p(18.5f)), strokeWidth = 2.4f * s, cap = StrokeCap.Round)
            }
            MqIcon.Next -> {
                val path = Path().apply { moveTo(p(7f), p(5.5f)); lineTo(p(16f), p(12f)); lineTo(p(7f), p(18.5f)); close() }
                drawPath(path, c, style = Stroke(width = 1.6f * s, cap = StrokeCap.Round))
                drawLine(c, Offset(p(18.5f), p(5.5f)), Offset(p(18.5f), p(18.5f)), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
            }
            MqIcon.Prev -> {
                val path = Path().apply { moveTo(p(17f), p(5.5f)); lineTo(p(8f), p(12f)); lineTo(p(17f), p(18.5f)); close() }
                drawPath(path, c, style = Stroke(width = 1.6f * s, cap = StrokeCap.Round))
                drawLine(c, Offset(p(5.5f), p(5.5f)), Offset(p(5.5f), p(18.5f)), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
            }
            MqIcon.Gear -> {
                drawCircle(c, radius = p(3.2f), center = Offset(p(12f), p(12f)), style = st)
                drawCircle(c, radius = p(8.2f), center = Offset(p(12f), p(12f)), style = st)
            }
            MqIcon.Edit -> {
                val path = Path().apply { moveTo(p(5f), p(19f)); lineTo(p(6f), p(14.5f)); lineTo(p(16.5f), p(4f)); lineTo(p(20f), p(7.5f)); lineTo(p(9.5f), p(18f)); close() }
                drawPath(path, c, style = st)
            }
            MqIcon.Trash -> {
                drawLine(c, Offset(p(4.5f), p(7f)), Offset(p(19.5f), p(7f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                val b = Path().apply { moveTo(p(6.5f), p(7f)); lineTo(p(7.5f), p(20f)); lineTo(p(16.5f), p(20f)); lineTo(p(17.5f), p(7f)) }
                drawPath(b, c, style = st)
                drawLine(c, Offset(p(9.5f), p(4.5f)), Offset(p(14.5f), p(4.5f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
            }
            MqIcon.Alert -> {
                val path = Path().apply { moveTo(p(12f), p(3.5f)); lineTo(p(21.5f), p(20f)); lineTo(p(2.5f), p(20f)); close() }
                drawPath(path, c, style = st)
                drawLine(c, Offset(p(12f), p(9f)), Offset(p(12f), p(14.5f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
                drawCircle(c, radius = p(0.9f), center = Offset(p(12f), p(17.3f)))
            }
            MqIcon.Check -> {
                val path = Path().apply { moveTo(p(5f), p(12.5f)); lineTo(p(10f), p(17.5f)); lineTo(p(19f), p(6.5f)) }
                drawPath(path, c, style = Stroke(width = 2.0f * s, cap = StrokeCap.Round))
            }
            MqIcon.Plus -> {
                drawLine(c, Offset(p(12f), p(6f)), Offset(p(12f), p(18f)), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(6f), p(12f)), Offset(p(18f), p(12f)), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
            }
            MqIcon.Minus -> {
                drawLine(c, Offset(p(6f), p(12f)), Offset(p(18f), p(12f)), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
            }
            MqIcon.Wifi -> {
                drawArc(c, 200f, 140f, false, topLeft = Offset(p(3f), p(7f)), size = Size(p(18f), p(18f)), style = st)
                drawArc(c, 200f, 140f, false, topLeft = Offset(p(6.5f), p(11f)), size = Size(p(11f), p(11f)), style = st)
                drawCircle(c, radius = p(1.2f), center = Offset(p(12f), p(18.5f)))
            }
            MqIcon.WifiOff -> {
                drawArc(c, 200f, 140f, false, topLeft = Offset(p(3f), p(7f)), size = Size(p(18f), p(18f)), style = st)
                drawLine(c, Offset(p(4f), p(4f)), Offset(p(20f), p(20f)), strokeWidth = 1.9f * s, cap = StrokeCap.Round)
            }
            MqIcon.Refresh -> {
                drawArc(c, 40f, 280f, false, topLeft = Offset(p(4.5f), p(4.5f)), size = Size(p(15f), p(15f)), style = st)
                val ar = Path().apply { moveTo(p(15.5f), p(3.2f)); lineTo(p(19.6f), p(6.2f)); lineTo(p(15.6f), p(9.2f)) }
                drawPath(ar, c, style = st)
            }
            MqIcon.Kaaba -> {
                val path = Path().apply { moveTo(p(12f), p(3.5f)); lineTo(p(20f), p(7.5f)); lineTo(p(20f), p(16.5f)); lineTo(p(12f), p(20.5f)); lineTo(p(4f), p(16.5f)); lineTo(p(4f), p(7.5f)); close() }
                drawPath(path, c, style = st)
                drawLine(c, Offset(p(4f), p(7.5f)), Offset(p(12f), p(11.5f)), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(20f), p(7.5f)), Offset(p(12f), p(11.5f)), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
                drawLine(c, Offset(p(12f), p(11.5f)), Offset(p(12f), p(20.5f)), strokeWidth = 1.5f * s, cap = StrokeCap.Round)
            }
            MqIcon.Download -> {
                drawLine(c, Offset(p(12f), p(4f)), Offset(p(12f), p(15.5f)), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
                val ar = Path().apply { moveTo(p(7.5f), p(11f)); lineTo(p(12f), p(15.5f)); lineTo(p(16.5f), p(11f)) }
                drawPath(ar, c, style = st)
                drawLine(c, Offset(p(5f), p(19.5f)), Offset(p(19f), p(19.5f)), strokeWidth = 1.8f * s, cap = StrokeCap.Round)
            }
            MqIcon.Cloud -> {
                val path = Path().apply {
                    moveTo(p(7f), p(18f))
                    quadraticBezierTo(p(3f), p(18f), p(3f), p(14f))
                    quadraticBezierTo(p(3f), p(10.5f), p(6.8f), p(10.2f))
                    quadraticBezierTo(p(7.6f), p(6f), p(12f), p(6f))
                    quadraticBezierTo(p(16.4f), p(6f), p(17.2f), p(10.2f))
                    quadraticBezierTo(p(21f), p(10.5f), p(21f), p(14f))
                    quadraticBezierTo(p(21f), p(18f), p(17f), p(18f))
                    close()
                }
                drawPath(path, c, style = st)
            }
            MqIcon.Google -> {
                drawCircle(c, radius = p(8.4f), center = Offset(p(12f), p(12f)), style = Stroke(width = 1.7f * s))
                drawLine(c, Offset(p(12f), p(12f)), Offset(p(19.5f), p(12f)), strokeWidth = 1.7f * s, cap = StrokeCap.Round)
            }
            MqIcon.Lock -> {
                drawRoundRect(c, topLeft = Offset(p(5f), p(10.5f)), size = Size(p(14f), p(9.5f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(p(2.5f), p(2.5f)), style = st)
                val path = Path().apply { moveTo(p(8f), p(10.5f)); lineTo(p(8f), p(8f)); quadraticBezierTo(p(12f), p(4f), p(16f), p(8f)); lineTo(p(16f), p(10.5f)) }
                drawPath(path, c, style = st)
            }
        }
    }
}
