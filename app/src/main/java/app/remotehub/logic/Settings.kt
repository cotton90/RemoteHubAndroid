// 설정 저장: PC 정보 한 벌을 폰 안에 적어 둔다.

package app.remotehub.logic

import android.content.Context
import app.remotehub.model.Device
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Settings(context: Context) {
    private val store = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var device: Device
        get() = store.getString("device", null)?.let { runCatching { json.decodeFromString<Device>(it) }.getOrNull() } ?: Device()
        set(value) = store.edit().putString("device", json.encodeToString(value)).apply()
}
