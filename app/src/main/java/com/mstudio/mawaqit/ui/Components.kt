package com.mstudio.mawaqit.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas

@Composable
fun MqCard(
    modifier: Modifier = Modifier,
    pad: Dp = MqDims.cardPad,
    radius: Dp = MqDims.cardRadius,
    color: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val c = LocalMqColors.current
    val base = modifier
        .clip(RoundedCornerShape(radius))
        .background(color ?: c.surface)
        .border(1.dp, c.border, RoundedCornerShape(radius))
    val clickable = if (onClick != null) base.clickable { onClick() } else base
    Box(clickable.padding(pad)) { content() }
}

@Composable
fun SectionLabel(text: String, action: String? = null, onAction: (() -> Unit)? = null, modifier: Modifier = Modifier) {
    val c = LocalMqColors.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text, style = MqType.label, color = c.textSec)
        if (action != null) Text(action, style = MqType.label, color = c.gold, modifier = Modifier.clickable { onAction?.invoke() })
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: MqIcon? = null, danger: Boolean = false) {
    val c = LocalMqColors.current
    val bg = when {
        danger -> Brush.horizontalGradient(listOf(c.red, c.red))
        c.isDark -> Brush.horizontalGradient(listOf(Color(0xFFE4C078), c.gold))
        else -> Brush.horizontalGradient(listOf(c.green, c.green))
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(MqDims.btnHeight)
            .clip(RoundedCornerShape(MqDims.btnRadius))
            .background(if (enabled) bg else Brush.horizontalGradient(listOf(c.surface3, c.surface3)))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                MqIc(icon, 19.dp, if (c.isDark && !danger) Color(0xFF1A1409) else Color.White)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                style = MqType.button,
                color = if (enabled) (if (c.isDark && !danger) Color(0xFF1A1409) else Color.White) else c.textTer
            )
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: MqIcon? = null, enabled: Boolean = true) {
    val c = LocalMqColors.current
    Box(
        modifier
            .fillMaxWidth()
            .height(MqDims.btnHeight)
            .clip(RoundedCornerShape(MqDims.btnRadius))
            .border(1.dp, c.borderStrong, RoundedCornerShape(MqDims.btnRadius))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) { MqIc(icon, 19.dp, if (enabled) c.textPri else c.textTer); Spacer(Modifier.width(8.dp)) }
            Text(text, style = MqType.button, color = if (enabled) c.textPri else c.textTer)
        }
    }
}

@Composable
fun IconBox(icon: MqIcon, onClick: (() -> Unit)? = null, size: Dp = 40.dp, tint: Color? = null, bg: Color? = null) {
    val c = LocalMqColors.current
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(bg ?: c.surface)
            .border(1.dp, c.border, RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) { MqIc(icon, 19.dp, tint ?: c.textSec) }
}

@Composable
fun ListRow(
    icon: MqIcon,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showChevron: Boolean = true,
    danger: Boolean = false
) {
    val c = LocalMqColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = MqDims.rowMin)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(c.surface2),
            contentAlignment = Alignment.Center
        ) { MqIc(icon, 17.dp, if (danger) c.red else c.textSec) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MqType.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium), color = if (danger) c.red else c.textPri, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MqType.label.copy(fontSize = 11.5.sp), color = c.textTer, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (value != null) Text(value, style = MqType.helper, color = c.textSec, maxLines = 1)
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
        if (showChevron && onClick != null) { Spacer(Modifier.width(6.dp)); MqIc(MqIcon.Chevron, 16.dp, c.textTer) }
    }
}


@Composable
fun MqSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalMqColors.current
    val knob by animateFloatAsState(if (checked) 1f else 0f, tween(160), label = "sw")
    Box(
        Modifier
            .size(46.dp, 27.dp)
            .clip(CircleShape)
            .background(if (checked) c.green else c.surface3)
            .border(1.dp, c.border, CircleShape)
            .clickable { onChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .padding(start = if (checked) 21.dp else 3.dp)
                .size(21.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalMqColors.current
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface2)
            .border(1.dp, c.border, RoundedCornerShape(12.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (active) c.surface else Color.Transparent)
                    .then(if (active) Modifier.border(1.dp, c.border, RoundedCornerShape(9.dp)) else Modifier)
                    .clickable { onSelect(i) }
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Text(label, style = MqType.helper.copy(fontSize = 12.5.sp), color = if (active) c.textPri else c.textTer)
            }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp, color: Color? = null) {
    val c = LocalMqColors.current
    val anim by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(400), label = "pb")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(c.surface3)) {
        Box(Modifier.fillMaxWidth(anim).height(height).clip(CircleShape).background(color ?: c.gold))
    }
}

@Composable
fun Pill(text: String, dot: Color? = null) {
    val c = LocalMqColors.current
    Row(
        Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(c.surface2)
            .border(1.dp, c.border, CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) { Box(Modifier.size(6.dp).clip(CircleShape).background(dot)); Spacer(Modifier.width(6.dp)) }
        Text(text, style = MqType.label, color = c.textSec)
    }
}

@Composable
fun Banner(text: String, onRetry: (() -> Unit)? = null) {
    val c = LocalMqColors.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(c.red.copy(alpha = 0.14f))
            .border(1.dp, c.red.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MqIc(MqIcon.WifiOff, 18.dp, c.red)
        Spacer(Modifier.width(10.dp))
        Text(text, style = MqType.helper.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.red, modifier = Modifier.weight(1f))
        if (onRetry != null) Text("إعادة المحاولة", style = MqType.label, color = c.red, modifier = Modifier.clickable { onRetry() })
    }
}

@Composable
fun CountdownRing(
    progress: Float,
    timeText: String,
    caption: String,
    size: Dp = 176.dp,
    strokeWidth: Dp = 9.dp
) {
    val c = LocalMqColors.current
    val anim by animateFloatAsState(progress.coerceIn(0f, 1f), tween(600), label = "ring")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = strokeWidth.toPx()
            val inset = sw / 2f
            val arcSize = Size(this.size.width - sw, this.size.height - sw)
            drawArc(c.surface3, 0f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round))
            drawArc(c.gold, -90f, 360f * anim, false, topLeft = Offset(inset, inset), size = arcSize, style = Stroke(sw, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(timeText, style = MqType.ringNumber.copy(fontSize = 27.sp), color = c.textPri)
            Text(caption, style = MqType.label, color = c.textSec)
        }
    }
}

@Composable
fun MqToast(text: String, visible: Boolean) {
    val c = LocalMqColors.current
    if (!visible) return
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Row(
            Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(c.surface2)
                .border(1.dp, c.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MqIc(MqIcon.Check, 18.dp, c.green)
            Spacer(Modifier.width(8.dp))
            Text(text, style = MqType.helper.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = c.textPri)
        }
    }
}

@Composable
fun TopBar(
    title: String? = null,
    onBack: (() -> Unit)? = null,
    titleStyle: androidx.compose.ui.text.TextStyle = MqType.screenTitle,
    actions: @Composable () -> Unit = {}
) {
    val c = LocalMqColors.current
    Row(
        Modifier.fillMaxWidth().padding(start = MqDims.margin, end = MqDims.margin, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (title != null) {
            // One line only: a long surah name used to wrap and run under the toolbar buttons.
            Text(
                title, style = titleStyle, color = c.textPri,
                modifier = Modifier.weight(1f), textAlign = TextAlign.Start,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        } else Spacer(Modifier.weight(1f))
        actions()
        if (onBack != null) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(c.surface)
                    .border(1.dp, c.border, RoundedCornerShape(14.dp)).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                MqIc(MqIcon.Back, 18.dp, c.textPri)
            }
        }
    }
}
