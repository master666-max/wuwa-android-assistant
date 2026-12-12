package cn.local.waves.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke as DrawStroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.AccentDeep
import cn.local.waves.ui.theme.Bg
import cn.local.waves.ui.theme.BgTop
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile

/** 全局背景：纵向深色渐变 + 顶部青色辉光，静止不呼吸。 */
@Composable
fun WavesBackdrop(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(BgTop, Bg)))
            .drawBehind {
                val radius = size.width * 1.05f
                val center = Offset(size.width * 0.82f, -size.width * 0.15f)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Accent.copy(alpha = 0.10f), Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            },
        content = content,
    )
}

@Composable
fun WavesTopBar(
    title: String,
    modifier: Modifier = Modifier,
    en: String? = null,
    onBack: (() -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = if (onBack != null) 4.dp else 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = TextMain)
            }
        }
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(3.dp).height(18.dp).background(Accent))
            Column(Modifier.padding(start = 9.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (en != null) {
                    Text(en.uppercase(), color = TextDim, fontSize = 9.sp, letterSpacing = 1.8.sp)
                }
            }
        }
        actions?.invoke(this)
    }
}

@Composable
fun SectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    en: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextMain)
            if (en != null) {
                Text(en.uppercase(), color = TextDim, fontSize = 9.sp, letterSpacing = 1.6.sp)
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun Tag(text: String, color: Color = Accent, modifier: Modifier = Modifier) {
    Text(
        text,
        color = color,
        fontSize = 10.sp,
        letterSpacing = 0.4.sp,
        modifier = modifier
            .clip(CutCornerShape(4.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.35f), CutCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

@Composable
fun ThinBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = Accent,
    height: Dp = 6.dp,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.06f)),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50))
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.55f), color))),
        )
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 7.dp,
    color: Color = Accent,
    center: @Composable () -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val sweep = 360f * progress.coerceIn(0f, 1f)
            drawArc(
                Color.White.copy(alpha = 0.07f), 0f, 360f, false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = DrawStroke(stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color.copy(alpha = 0.18f), -90f, sweep, false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = DrawStroke(stroke * 2.6f, cap = StrokeCap.Round),
            )
            drawArc(
                SolidColor(color), -90f, sweep, false,
                topLeft = Offset(inset, inset), size = arcSize,
                style = DrawStroke(stroke, cap = StrokeCap.Round),
            )
        }
        center()
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    en: String? = null,
    valueColor: Color = TextMain,
) {
    val shape = CutCornerShape(topEnd = 10.dp)
    Column(
        modifier
            .clip(shape)
            .background(Tile)
            .border(1.dp, Stroke, shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(en ?: label, color = TextDim, fontSize = 9.sp, letterSpacing = 1.2.sp, maxLines = 1)
        Metric(value, unit = unit, color = valueColor)
    }
}

@Composable
fun Metric(
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    color: Color = TextMain,
    size: TextUnit = 21.sp,
) {
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(
            value,
            color = color,
            fontFamily = TechFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = size,
            maxLines = 1,
        )
        if (unit != null) {
            Text(
                unit,
                color = TextSub,
                fontSize = 10.sp,
                modifier = Modifier.padding(start = 3.dp, bottom = 3.dp),
            )
        }
    }
}

@Composable
fun WavesButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = CutCornerShape(10.dp)
    Box(
        modifier
            .height(46.dp)
            .clip(shape)
            .background(if (enabled) Brush.horizontalGradient(listOf(Accent, AccentDeep)) else SolidColor(Tile))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) Color(0xFF04110F) else TextDim,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun WavesSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = TextDim, fontSize = 13.sp) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextDim) },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "清空搜索", tint = TextSub)
                }
            }
        },
        singleLine = true,
        shape = CutCornerShape(topEnd = 10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Accent.copy(alpha = 0.6f),
            unfocusedBorderColor = Stroke,
            focusedContainerColor = Tile,
            unfocusedContainerColor = Tile,
            cursorColor = Accent,
            focusedTextColor = TextMain,
            unfocusedTextColor = TextMain,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CutCornerShape(6.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) Accent.copy(alpha = 0.14f) else Tile)
            .border(1.dp, if (selected) Accent.copy(alpha = 0.55f) else Stroke, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            color = if (selected) Accent else TextSub,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = CutCornerShape(10.dp)
    Box(
        modifier
            .height(46.dp)
            .clip(shape)
            .border(1.dp, if (enabled) Accent.copy(alpha = 0.45f) else Stroke, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) Accent else TextDim,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}