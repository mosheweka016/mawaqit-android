package com.mstudio.mawaqit.ui.screens

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mstudio.mawaqit.data.Qibla
import com.mstudio.mawaqit.data.Store
import com.mstudio.mawaqit.ui.LocalMqColors
import com.mstudio.mawaqit.ui.MqCard
import com.mstudio.mawaqit.ui.MqDims
import com.mstudio.mawaqit.ui.MqIc
import com.mstudio.mawaqit.ui.MqIcon
import com.mstudio.mawaqit.ui.MqType
import com.mstudio.mawaqit.ui.SecondaryButton
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Low-pass filter on the compass, following the short way round the circle. */
private fun smoothHeading(prev: Float?, raw: Float): Float {
    if (prev == null) return raw
    var d = raw - prev
    if (d > 180f) d -= 360f
    if (d < -180f) d += 360f
    return ((prev + d * 0.18f) + 360f) % 360f
}

@Composable
fun QiblaScreen() {
    val c = LocalMqColors.current
    val context = LocalContext.current
    var heading by remember { mutableStateOf<Float?>(null) }
    var hasSensor by remember { mutableStateOf(true) }
    var accuracy by remember { mutableStateOf(3) }

    DisposableEffect(Unit) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rot = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        var gravity = FloatArray(3)
        var geomag = FloatArray(3)
        var hasGravity = false
        var hasGeomag = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) { gravity = event.values.clone(); hasGravity = true }
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) { geomag = event.values.clone(); hasGeomag = true }
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val r = FloatArray(9); val o = FloatArray(3)
                    SensorManager.getRotationMatrixFromVector(r, event.values)
                    SensorManager.getOrientation(r, o)
                    heading = smoothHeading(heading, ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat())
                } else if (hasGravity && hasGeomag) {
                    val r = FloatArray(9); val o = FloatArray(3)
                    if (SensorManager.getRotationMatrix(r, null, gravity, geomag)) {
                        SensorManager.getOrientation(r, o)
                        heading = smoothHeading(heading, ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat())
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, acc: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) accuracy = acc
            }
        }
        val a = if (rot != null) sm.registerListener(listener, rot, SensorManager.SENSOR_DELAY_UI) else false
        val b = sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_UI)
        val d = sm.registerListener(listener, mag, SensorManager.SENSOR_DELAY_UI)
        hasSensor = a || b || d
        onDispose { sm.unregisterListener(listener) }
    }

    val qibla = remember { Qibla.bearing(Store.lat, Store.lng) }
    val declination = remember {
        try {
            android.hardware.GeomagneticField(Store.lat.toFloat(), Store.lng.toFloat(), 0f, System.currentTimeMillis()).declination
        } catch (t: Throwable) { 0f }
    }
    val distance = remember { Qibla.distanceKm(Store.lat, Store.lng) }
    val rotation = heading

    Column(Modifier.fillMaxWidth().padding(horizontal = MqDims.margin), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text("القبلة", style = MqType.screenTitle, color = c.textPri)
        }
        Spacer(Modifier.height(2.dp))
        Text("${Store.cityLabel} · ${String.format(java.util.Locale.US, "%.2f", Store.lat)}°N, ${String.format(java.util.Locale.US, "%.2f", Store.lng)}°E",
            style = MqType.helper, color = c.textSec, textAlign = TextAlign.Center)
        if (accuracy <= 2 && hasSensor) {
            Spacer(Modifier.height(6.dp))
            Text(
                "قراءة البوصلة ضعيفة — حرّك الموبايل على شكل رقم ٨ كام مرة وابعد عن المعدن، وبعدها هتظبط.",
                style = MqType.label, color = c.gold, textAlign = TextAlign.Center
            )
        }
        Spacer(Modifier.height(18.dp))

        Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f - 10f
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(c.surface, radius = radius, center = center)
                drawCircle(c.borderStrong, radius = radius, center = center, style = Stroke(1.2f))
                drawCircle(c.border, radius = radius - 26f, center = center, style = Stroke(1f))
                for (deg in 0 until 360 step 15) {
                    val major = deg % 45 == 0
                    val rad = Math.toRadians(deg.toDouble())
                    val outer = radius
                    val inner = radius - if (major) 16f else 8f
                    val x1 = center.x + (sin(rad) * outer).toFloat()
                    val y1 = center.y - (cos(rad) * outer).toFloat()
                    val x2 = center.x + (sin(rad) * inner).toFloat()
                    val y2 = center.y - (cos(rad) * inner).toFloat()
                    drawLine(if (major) c.gold else c.textTer.copy(alpha = 0.5f), Offset(x1, y1), Offset(x2, y2), strokeWidth = if (major) 2f else 1f, cap = StrokeCap.Round)
                }
                // cardinal letters
                rotate(degrees = -(rotation ?: 0f), pivot = center) {
                    val dirs = listOf("ش" to 0.0, "ق" to 90.0, "ج" to 180.0, "غ" to 270.0)
                    for ((label, deg) in dirs) {
                        val rad = Math.toRadians(deg)
                        val r = radius - 40f
                        val x = center.x + (sin(rad) * r).toFloat()
                        val y = center.y - (cos(rad) * r).toFloat()
                        drawCircle(if (deg == 0.0) c.gold else c.textTer, 2.5f, Offset(x, y))
                    }
                    // qibla needle
                    val qRad = Math.toRadians(qibla)
                    val tipX = center.x + (sin(qRad) * (radius - 30f)).toFloat()
                    val tipY = center.y - (cos(qRad) * (radius - 30f)).toFloat()
                    drawLine(c.gold, center, Offset(tipX, tipY), strokeWidth = 3f, cap = StrokeCap.Round)
                    drawCircle(c.gold, 16f, Offset(tipX, tipY))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(120.dp).clip(CircleShape).background(c.surface2).border(1.dp, c.border, CircleShape), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${qibla.roundToInt()}°", style = MqType.ringNumber, color = c.textPri)
                        Text("اتجاه القبلة", style = MqType.label, color = c.textSec)
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))

        val aligned = rotation != null && Math.abs(((rotation - qibla + 540) % 360) - 180) > 172
        MqCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text(if (aligned) "الاتجاه مضبوط" else "لفّ الموبايل", style = MqType.cardTitle, color = c.textPri)
                    Text(
                        if (aligned) "أنت في اتجاه الكعبة دلوقتي" else "وجّه الهاتف حتى تستقر الكعبة في أعلى الشاشة",
                        style = MqType.helper, color = c.textSec, textAlign = TextAlign.End
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (aligned) c.green.copy(alpha = 0.18f) else c.surface2), contentAlignment = Alignment.Center) {
                    MqIc(MqIcon.Check, 20.dp, if (aligned) c.green else c.textTer)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MqCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatCol("$distance كم", "المسافة لمكة")
                StatCol(String.format(java.util.Locale.US, "%+.1f°", declination), "الانحراف المغناطيسي")
                StatCol("${rotation?.roundToInt() ?: 0}°", "اتجاه الهاتف")
                StatCol("${qibla.roundToInt()}°", "زاوية القبلة", gold = true)
            }
        }
        Spacer(Modifier.height(14.dp))
        if (!hasSensor) {
            Text("مفيش حساس بوصلة في الجهاز — الزاوية اللي فوق محسوبة من موقعك.", style = MqType.helper, color = c.textTer, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
        }
        var calibrating by remember { mutableStateOf(false) }
        SecondaryButton(if (calibrating) "حرّك الهاتف على شكل ∞ دلوقتي" else "معايرة البوصلة", onClick = { calibrating = !calibrating }, icon = MqIcon.Refresh)
        if (calibrating) {
            Spacer(Modifier.height(8.dp))
            Text("لفّ الجهاز حول نفسه في الهوا مرتين، وابعد عن أي معدن أو مغناطيس.", style = MqType.label, color = c.textTer, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun StatCol(value: String, label: String, gold: Boolean = false) {
    val c = LocalMqColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MqType.cardTitle, color = if (gold) c.gold else c.textPri)
        Spacer(Modifier.height(2.dp))
        Text(label, style = MqType.label, color = c.textSec)
    }
}
