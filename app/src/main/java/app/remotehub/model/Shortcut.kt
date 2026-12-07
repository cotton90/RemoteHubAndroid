package app.remotehub.model

import kotlinx.serialization.Serializable

/** 모니터 옆에 두는 바로가기: PC에서 실행할 프로그램, 앱 안에서 여는 웹 주소, 또는 폰의 앱 */
@Serializable
data class Shortcut(
    val id: String,
    val name: String = "",
    /** PC 프로그램이면 PC에서의 경로. http(s)로 시작하면 웹 주소, "app:"으로 시작하면 폰에 설치된 앱(패키지 이름). */
    val path: String = "",
) {
    val isLink: Boolean get() = path.trim().lowercase().let { it.startsWith("http://") || it.startsWith("https://") }
    val isPhoneApp: Boolean get() = path.trim().startsWith("app:")
    /** NAS 대시보드인지 (Mac 앱과 같이, 이름이 NAS인 웹 주소). NAS면 켜짐 상태를 함께 보여 준다. */
    val isNas: Boolean get() = isLink && name.trim().lowercase() == "nas"
    /** 폰에서 여는 것인지 (PC가 꺼져 있어도 열 수 있다) */
    val opensOnPhone: Boolean get() = isLink || isPhoneApp
    /** ComfyBox인지 (경로의 파일 이름으로 판단). ComfyBox면 생성 상태를 함께 보여 준다. */
    val isComfyBox: Boolean get() = !opensOnPhone && path.split('\\', '/').lastOrNull()?.lowercase() == "comfybox.exe"
    /** 타일에 적는 글자: 이름의 앞 두 글자 */
    val initials: String get() = name.trim().take(2)

    companion object { const val MAX = 6 }
}
