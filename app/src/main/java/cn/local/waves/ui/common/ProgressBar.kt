package cn.local.waves.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Success

@Composable
fun ProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    fullColor: Color = Success,
    color: Color = Accent,
) {
    ThinBar(
        progress = fraction,
        modifier = modifier,
        color = if (fraction >= 1f) fullColor else color,
        height = height,
    )
}