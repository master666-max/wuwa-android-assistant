package cn.local.waves.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cn.local.waves.data.ChallengeRoleRef
import cn.local.waves.ui.theme.Bg
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextSub
import coil3.compose.AsyncImage

@Composable
fun RoleIcons(
    roles: List<ChallengeRoleRef>,
    modifier: Modifier = Modifier,
    iconSize: Int = 26,
) {
    if (roles.isEmpty()) return
    Row(
        modifier = modifier.padding(start = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        roles.forEach { role ->
            val shape = CutCornerShape(topEnd = 5.dp)
            Box(
                modifier = Modifier.size(iconSize.dp).clip(shape).background(Bg).border(1.dp, Stroke, shape),
                contentAlignment = Alignment.Center,
            ) {
                if (role.icon != null) {
                    AsyncImage(
                        model = role.icon,
                        contentDescription = role.roleId,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyPane(text: String, modifier: Modifier = Modifier) {
    PanelCard(modifier = modifier) { Text(text, color = TextSub) }
}

@Composable
fun PlaceholderPane(title: String, desc: String, modifier: Modifier = Modifier) {
    PanelCard(title = title, modifier = modifier) {
        Text(desc, color = TextSub, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun DifficultySelector(
    labels: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    if (labels.isEmpty()) return
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        labels.forEachIndexed { index, label ->
            ChoiceChip(label, selected = index == selected, onClick = { onSelect(index) })
        }
    }
}

@Composable
fun Avatar(url: String?, contentDescription: String?, size: Int, rounded: Int = 12) {
    val shape = CutCornerShape(topEnd = rounded.dp)
    Box(
        modifier = Modifier.size(size.dp).clip(shape).background(Bg),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}