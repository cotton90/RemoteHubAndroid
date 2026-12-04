// 폰의 다른 앱 열기 (원격 데스크톱, NAS)와 클립보드에 복사하기

package app.remotehub.logic

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri

/** Microsoft의 원격 데스크톱 앱 (지금 이름은 Windows App) */
private val remoteDesktopApps = listOf("com.microsoft.rdc.androidx", "com.microsoft.rdc.android")
/** UGREEN의 NAS 앱. 패키지 이름이 판마다 달라 아는 것들을 차례로 찾는다. */
private val nasApps = listOf("com.ugreen.pro", "com.ugreen.nas", "com.ugreen.ugreennas")

internal fun Hub.launchRemoteDesktop() {
    if (!openFirstInstalled(remoteDesktopApps)) {
        show("Windows App이 설치되어 있지 않습니다. Play 스토어에서 설치해 주세요.", error = true)
    }
}

internal fun Hub.remoteDesktopInstalled(): Boolean =
    remoteDesktopApps.any { context.packageManager.getLaunchIntentForPackage(it) != null }

internal fun Hub.launchNas() {
    if (!openFirstInstalled(nasApps)) {
        show("UGREEN NAS 앱을 찾지 못했습니다. 설치되어 있는지 확인해 주세요.", error = true)
    }
}

private fun Hub.openFirstInstalled(packages: List<String>): Boolean {
    for (name in packages) {
        val intent = context.packageManager.getLaunchIntentForPackage(name) ?: continue
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
    return false
}

internal fun Hub.copy(label: String, text: String, message: String) {
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(label, text))
    show(message)
}

/** 스토어의 앱 설치 화면을 연다. */
internal fun Hub.openStore(packageName: String) {
    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
