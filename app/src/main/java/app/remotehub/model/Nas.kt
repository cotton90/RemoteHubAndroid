package app.remotehub.model

import kotlinx.serialization.Serializable

/** 집 NAS 한 대의 설정: 켜져 있는지 볼 주소와, 켜기 신호를 보낼 곳. Mac 앱의 NASConfig와 같다. */
@Serializable
data class NasConfig(
    val host: String = "100.84.111.115",     // 상태 확인 주소 (Tailscale)
    val lanHost: String = "192.168.8.122",   // 상태 확인 주소 (집 안)
    val mac: String = "ec:1a:c3:49:4b:31",   // 켜기 신호를 받을 랜카드의 MAC 주소
    val relay: String = "100.72.107.116",    // 켜기 신호를 대신 보내 줄 공유기 (Tailscale)
    val lanRelay: String = "192.168.8.1",    // 같은 공유기의 집 안 주소
) {
    /** 상태를 확인할 주소들. 하나라도 응답하면 켜진 것이다. */
    val hosts: List<String> get() = listOf(host, lanHost).map { it.trim() }.filter { it.isNotEmpty() }
    /** 켜기 신호를 부탁할 공유기 주소들. 앞의 것이 안 되면 다음 것을 쓴다. */
    val relays: List<String> get() = listOf(relay, lanRelay).map { it.trim() }.filter { it.isNotEmpty() }
}

/** 앱 안에서 열어 보는 웹 페이지 (NAS 대시보드 같은 웹 바로가기) */
data class WebPage(val title: String, val url: String)
