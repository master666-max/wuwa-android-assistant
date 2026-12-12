package cn.local.waves.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONObject
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecureStore(context: Context) {

    private val prefs = context.getSharedPreferences("waves_store", Context.MODE_PRIVATE)

    data class Session(
        val token: String,
        val userName: String,
        val roleId: String,
        val serverId: String,
        val bat: String,
    )

    val deviceId: String
        get() {
            prefs.getString(KEY_DEVICE, null)?.let { return it }
            val id = UUID.randomUUID().toString().replace("-", "")
            prefs.edit().putString(KEY_DEVICE, id).apply()
            return id
        }

    fun load(): Session? {
        val raw = prefs.getString(KEY_SESSION, null) ?: return null
        return try {
            val json = JSONObject(decrypt(raw))
            Session(
                token = json.optString("token"),
                userName = json.optString("userName"),
                roleId = json.optString("roleId"),
                serverId = json.optString("serverId"),
                bat = json.optString("bat"),
            ).takeIf { it.token.isNotEmpty() }
        } catch (_: Exception) {
            null
        }
    }

    fun save(session: Session) {
        val json = JSONObject()
            .put("token", session.token)
            .put("userName", session.userName)
            .put("roleId", session.roleId)
            .put("serverId", session.serverId)
            .put("bat", session.bat)
        prefs.edit().putString(KEY_SESSION, encrypt(json.toString())).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_SESSION).apply()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val iv = cipher.iv
        val body = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(body, Base64.NO_WRAP)
    }

    private fun decrypt(raw: String): String {
        val (ivPart, bodyPart) = raw.split(":", limit = 2)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            key(),
            GCMParameterSpec(128, Base64.decode(ivPart, Base64.NO_WRAP)),
        )
        return String(cipher.doFinal(Base64.decode(bodyPart, Base64.NO_WRAP)), Charsets.UTF_8)
    }

    private companion object {
        const val ALIAS = "waves_session_key"
        const val KEY_SESSION = "session"
        const val KEY_DEVICE = "device_id"
    }
}
