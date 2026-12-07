// 앱 잠금 설정: 잠금을 켜고 끄기, 자동으로 다시 잠그는 시간 바꾸기

package app.remotehub.logic

/** 켜는 것은 바로, 끄는 것은 본인 확인을 거친 뒤에 한다. (폰을 주운 사람이 잠금을 없애지 못하게) */
internal fun Hub.changeLockEnabled(enabled: Boolean) {
    if (enabled || !AppLock.needed(context)) return applyLockEnabled(enabled)
    AppLock.ask("앱 잠금 끄기") { applyLockEnabled(false) }
}

private fun Hub.applyLockEnabled(enabled: Boolean) {
    settings.lockEnabled = enabled
    set { copy(lockEnabled = enabled) }
    show(if (enabled) "앱 잠금을 켰습니다" else "앱 잠금을 껐습니다")
}

internal fun Hub.changeLockAfter(minutes: Int) {
    settings.lockAfterMinutes = minutes
    set { copy(lockAfterMinutes = minutes) }
}
