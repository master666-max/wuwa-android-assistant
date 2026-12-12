package cn.local.waves.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import cn.local.waves.ui.common.GhostButton
import cn.local.waves.ui.common.PanelCard
import cn.local.waves.ui.common.WavesBackdrop
import cn.local.waves.ui.common.WavesButton
import cn.local.waves.ui.theme.Accent
import cn.local.waves.ui.theme.Bg
import cn.local.waves.ui.theme.Danger
import cn.local.waves.ui.theme.Gold
import cn.local.waves.ui.theme.Stroke
import cn.local.waves.ui.theme.TechFont
import cn.local.waves.ui.theme.TextDim
import cn.local.waves.ui.theme.TextMain
import cn.local.waves.ui.theme.TextSub
import cn.local.waves.ui.theme.Tile

@Composable
fun LoginScreen(notice: String? = null, vm: LoginViewModel = viewModel()) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        LoginBody(notice, vm)

        if (vm.captchaVisible) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Bg)
                    .padding(horizontal = 12.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("人机验证", style = MaterialTheme.typography.titleMedium, color = TextMain)
                        Text("极验 · 完成后自动继续", color = TextDim, fontSize = 10.sp)
                    }
                    TextButton(onClick = vm::cancelCaptcha) { Text("取消", color = TextSub) }
                }
                Spacer(Modifier.height(8.dp))
                GeetestWebView(
                    onSuccess = vm::onCaptchaSolved,
                    onFail = vm::onCaptchaFailed,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LoginBody(notice: String?, vm: LoginViewModel) {
    WavesBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "WAVELINK",
                color = Gold.copy(alpha = 0.7f),
                fontFamily = TechFont,
                fontSize = 11.sp,
                letterSpacing = 4.sp,
            )
            Text("鸣潮助手", style = MaterialTheme.typography.headlineMedium, color = TextMain, fontWeight = FontWeight.Bold)
            Text("库街区账号登录 · 数据只留在本机", color = TextSub, fontSize = 12.sp)
            Spacer(Modifier.height(16.dp))

            PanelCard {
                if (notice != null) {
                    Text(notice, color = Danger, fontSize = 12.sp)
                }

                if (!vm.importMode) {
                    LoginField(
                        value = vm.phone,
                        onValueChange = { vm.phone = it.filter(Char::isDigit).take(11) },
                        label = "手机号",
                        keyboardType = KeyboardType.Phone,
                    )
                    LoginField(
                        value = vm.code,
                        onValueChange = { vm.code = it.filter(Char::isDigit).take(8) },
                        label = "短信验证码",
                        keyboardType = KeyboardType.Number,
                    )
                    WavesButton(
                        text = "获取验证码",
                        onClick = vm::sendSms,
                        enabled = !vm.busy && vm.phone.length == 11,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    WavesButton(
                        text = if (vm.busy) "登录中…" else "登录",
                        onClick = vm::login,
                        enabled = !vm.busy && vm.phone.length == 11 && vm.code.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = vm.token,
                        onValueChange = { vm.token = it.trim() },
                        placeholder = { Text("粘贴库街区 token", color = TextDim, fontSize = 13.sp) },
                        minLines = 3,
                        shape = CutCornerShape(topEnd = 10.dp),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "在库街区 App 登录后抓包或从备份提取 token；token 只保存在本机 Keystore。",
                        color = TextDim,
                        fontSize = 11.sp,
                    )
                    WavesButton(
                        text = if (vm.busy) "导入中…" else "导入 token",
                        onClick = vm::importToken,
                        enabled = !vm.busy && vm.token.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (vm.busy) {
                    CircularProgressIndicator(
                        color = Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                    )
                }
                vm.info?.let { Text(it, color = Accent, fontSize = 12.sp) }
                vm.error?.let { Text(it, color = Danger, fontSize = 12.sp) }

                GhostButton(
                    text = if (vm.importMode) "改用手机号验证码登录" else "已有 token？直接导入",
                    onClick = {
                        vm.importMode = !vm.importMode
                        vm.error = null
                        vm.info = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "非官方工具，仅调用游戏官方 App 接口，账号风控风险自负。",
                color = TextDim,
                fontSize = 10.sp,
            )
        }
    }
}

@Composable
private fun LoginField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(label, color = TextDim, fontSize = 13.sp) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        shape = CutCornerShape(topEnd = 10.dp),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Accent.copy(alpha = 0.6f),
    unfocusedBorderColor = Stroke,
    focusedContainerColor = Tile,
    unfocusedContainerColor = Tile,
    cursorColor = Accent,
    focusedTextColor = TextMain,
    unfocusedTextColor = TextMain,
)