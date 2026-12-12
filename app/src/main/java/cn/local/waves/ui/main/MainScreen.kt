package cn.local.waves.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cn.local.waves.data.Role as GameRole
import cn.local.waves.ui.nav.Routes
import cn.local.waves.ui.nav.WavesNavHost
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Bg
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TextDim

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun MainScreen(roles: List<GameRole>, current: GameRole) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route ?: Routes.HOME
    val selected = Routes.topLevel(route)

    Scaffold(
        containerColor = Bg,
        bottomBar = {
            val tabs = listOf(
                BottomTab(Routes.HOME, "首页", Icons.Filled.Home),
                BottomTab(Routes.CHARACTERS, "角色", Icons.Filled.Person),
                BottomTab(Routes.CHALLENGES, "挑战", Icons.Filled.Star),
                BottomTab(Routes.GACHA, "抽卡", Icons.AutoMirrored.Filled.List),
                BottomTab(Routes.ME, "我的", Icons.Filled.Settings),
            )
            Column(Modifier.background(Color(0xFF0A0F15)).navigationBarsPadding()) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(Stroke))
                Row(Modifier.fillMaxWidth().height(58.dp)) {
                    tabs.forEach { tab ->
                        val active = selected == tab.route
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(role = Role.Tab) {
                                    if (!active) {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                Modifier
                                    .width(18.dp)
                                    .height(2.dp)
                                    .background(if (active) Accent else Color.Transparent),
                            )
                            Spacer(Modifier.height(7.dp))
                            Icon(
                                tab.icon,
                                contentDescription = tab.label,
                                tint = if (active) Accent else TextDim,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                tab.label,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) Accent else TextDim,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        WavesNavHost(
            navController = navController,
            current = current,
            roles = roles,
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}