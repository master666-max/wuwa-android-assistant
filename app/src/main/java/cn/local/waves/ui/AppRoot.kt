package cn.local.waves.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cn.local.waves.core.Graph
import cn.local.waves.data.AuthState
import cn.local.waves.ui.home.HomeScreen
import cn.local.waves.ui.login.LoginScreen
import cn.local.waves.ui.main.MainScreen
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Bg

@Composable
fun AppRoot() {
    val state by Graph.auth.state.collectAsStateWithLifecycle()
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            Graph.auth.restore()
        }
    }

    when (val s = state) {
        is AuthState.Loading -> Box(
            modifier = Modifier.fillMaxSize().background(Bg),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = Accent)
        }

        is AuthState.LoggedOut -> LoginScreen(notice = s.message)

        is AuthState.LoggedIn -> MainScreen(
            roles = s.roles,
            current = s.current,
        )
    }
}
