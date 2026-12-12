package cn.local.waves.data

import android.content.Context
import org.json.JSONArray

object RedeemCodes {

    fun load(context: Context): List<String> = try {
        val text = context.assets.open("data/redeem.json").bufferedReader().use { it.readText() }
        val array = JSONArray(text)
        (0 until array.length()).map { array.getString(it) }
    } catch (_: Exception) {
        emptyList()
    }
}
