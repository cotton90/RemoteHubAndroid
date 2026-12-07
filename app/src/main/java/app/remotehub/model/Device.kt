package app.remotehub.model

import kotlinx.serialization.Serializable

/** 원격으로 쓰는 PC 한 대의 설정. Mac 앱의 Device와 같은 뜻의 항목들이다. */
@Serializable
data class Device(
    val name: String = "",
    val host: String = "",          // 접속 주소 (Tailscale 이름이나 주소)
    val mac: String = "",           // 켜기 신호를 받을 랜카드의 MAC 주소
    val port: Int = 3389,           // 켜짐 여부를 확인할 원격 데스크톱 포트
    val username: String = "",      // PC 명령(SSH)에 쓰는 Windows 사용자 이름
    val wolRelay: String = "",      // 켜기 신호를 대신 보내 줄 공유기 주소
    /** 처음에는 NAS 하나가 들어 있다 (NAS 대시보드를 앱 안에서 연다). */
    val shortcuts: List<Shortcut> = listOf(Shortcut(id = "nas", name = "NAS", path = "http://ian-nas:3000/")),
) {
    val title: String get() = name.ifBlank { host }
    val isConfigured: Boolean get() = host.isNotBlank() && username.isNotBlank()
}

/** PC가 켜져 있는지 */
enum class Reach { Unknown, Online, Offline }
