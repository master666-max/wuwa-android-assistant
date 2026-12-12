package cn.local.waves.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Panel
import cn.local.waves.ui.theme.Panel2
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub

val CardShape = CutCornerShape(topEnd = 18.dp)

@Composable
fun PanelCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    en: String? = null,
    accent: Color = Accent,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Brush.verticalGradient(listOf(Panel2, Panel)))
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(Gold.copy(alpha = 0.09f), Color.Transparent),
                        center = Offset(size.width, 0f),
                        radius = size.width * 0.85f,
                    ),
                )
            }
            .border(1.dp, Stroke, CardShape),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (title != null || en != null || trailing != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).height(14.dp).background(accent))
                    Column(Modifier.weight(1f).padding(start = 8.dp)) {
                        if (title != null) {
                            Text(
                                title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextMain,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        if (en != null) {
                            Text(
                                en.uppercase(),
                                color = TextDim,
                                fontSize = 9.sp,
                                letterSpacing = 1.6.sp,
                            )
                        }
                    }
                    trailing?.invoke()
                }
            }
            content()
        }
    }
}

@Composable
fun StatRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = TextMain,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TextSub, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            color = valueColor,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
        )
    }
}