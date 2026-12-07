// 설정 저장: PC 정보 한 벌을 폰 안에 적어 둔다.

package app.remotehub.logic

import android.content.Context
import app.remotehub.model.Device
import app.remotehub.model.NasConfig
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Settings(context: Context) {
    private val store = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var device: Device
        get() = store.getString("device", null)?.let { runCatching { json.decodeFromString<Device>(it) }.getOrNull() } ?: Device()
        set(value) = store.edit().putString("device", json.encodeToString(value)).apply()

    var nas: NasConfig
        get() = store.getString("nas", null)?.let { runCatching { json.decodeFromString<NasConfig>(it) }.getOrNull() } ?: NasConfig()
        set(value) = store.edit().putString("nas", json.encodeToString(value)).apply()

    /** 앱 잠금을 쓰는지. 처음에는 켜져 있다. */
    var lockEnabled: Boolean
        get() = store.getBoolean("lockEnabled", true)
        set(value) = store.edit().putBoolean("lockEnabled", value).apply()

    /** 앱을 나간 뒤 다시 잠그기까지의 시간(분). 0 = 나가면 바로, -1 = 앱을 새로 켤 때만 */
    var lockAfterMinutes: Int
        get() = store.getInt("lockAfterMinutes", 1)
        set(value) = store.edit().putInt("lockAfterMinutes", value).apply()
}
