// 앱 잠금: 폰을 주운 사람이 PC를 켜고 끌 수 없게, 지문이나 폰 잠금으로 열게 한다.

package app.remotehub.logic

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.lang.ref.WeakReference

object AppLock {
    /** 지금 화면에 떠 있는 창. 지문 창을 띄우려면 필요하다. */
    private var activity = WeakReference<FragmentActivity>(null)

    fun attach(activity: FragmentActivity) { this.activity = WeakReference(activity) }

    /** 폰에 화면 잠금이 걸려 있을 때만 앱도 잠근다. (잠금이 없는 폰은 물어볼 방법이 없다) */
    fun needed(context: Context): Boolean =
        context.getSystemService(KeyguardManager::class.java).isDeviceSecure

    fun ask(hub: Hub) {
        val activity = activity.get() ?: return
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                hub.set { copy(locked = false) }
            }
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("원격 센터 잠금 풀기")
                .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                .build()
        )
    }

    /** 앱이 한동안 뒤에 가 있었으면 다시 잠근다. */
    fun relockIfAway(hub: Hub, awayMillis: Long) {
        if (awayMillis > 60_000 && needed(hub.context)) hub.set { copy(locked = true) }
    }
}
