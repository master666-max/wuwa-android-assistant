package cn.local.waves.ui.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cn.local.waves.core.Graph
import cn.local.waves.data.KuroException
import kotlinx.coroutines.launch

class LoginViewModel : ViewModel() {
    var phone by mutableStateOf("")
    var code by mutableStateOf("")
    var token by mutableStateOf("")
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var info by mutableStateOf<String?>(null)
    var importMode by mutableStateOf(false)
    var captchaVisible by mutableStateOf(false)

    fun sendSms() {
        if (busy) return
        error = null
        info = null
        viewModelScope.launch {
            busy = true
            try {
                val data = Graph.kuro.sendSms(phone.trim())
                if (data.optBoolean("geeTest", false)) {
                    captchaVisible = true
                } else {
                    info = "验证码已发送"
                }
            } catch (e: KuroException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: "发送失败"
            } finally {
                busy = false
            }
        }
    }

    /** 极验窗口回抛 proof 后：带 geeTestData 重发短信。 */
    fun onCaptchaSolved(proof: String) {
        captchaVisible = false
        if (busy) return
        error = null
        info = null
        viewModelScope.launch {
            busy = true
            try {
                val data = Graph.kuro.sendSms(phone.trim(), proof)
                if (data.optBoolean("geeTest", false)) {
                    error = "验证未通过，请重试"
                    captchaVisible = true
                } else {
                    info = "验证码已发送"
                }
            } catch (e: KuroException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: "发送失败"
            } finally {
                busy = false
            }
        }
    }

    fun onCaptchaFailed(message: String) {
        captchaVisible = false
        error = "人机验证未完成：$message。可改用下方 token 导入。"
    }

    fun cancelCaptcha() {
        captchaVisible = false
        info = "已取消验证。可重试获取验证码，或用 token 导入。"
    }

    fun login() {
        if (busy) return
        error = null
        info = null
        viewModelScope.launch {
            busy = true
            try {
                Graph.auth.login(phone.trim(), code.trim())
            } catch (e: KuroException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: "登录失败"
            } finally {
                busy = false
            }
        }
    }

    fun importToken() {
        if (busy) return
        error = null
        info = null
        viewModelScope.launch {
            busy = true
            try {
                Graph.auth.importToken(token)
            } catch (e: KuroException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: "导入失败"
            } finally {
                busy = false
            }
        }
    }
}
