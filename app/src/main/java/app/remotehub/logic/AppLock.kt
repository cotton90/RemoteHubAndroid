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

    /** 앱을 열 때 잠가야 하는지: 잠금을 켜 두었고 폰에 화면 잠금이 있을 때 */
    fun lockedAtStart(hub: Hub): Boolean = hub.settings.lockEnabled && needed(hub.context)

    /** 지문이나 폰 잠금을 묻고, 맞으면 onSuccess를 부른다. */
    fun ask(title: String, onSuccess: () -> Unit) {
        val activity = activity.get() ?: return
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onSuccess()
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
                .build()
        )
    }

    /** 앱이 정해 둔 시간보다 오래 뒤에 가 있었으면 다시 잠근다. */
    fun relockIfAway(hub: Hub, awayMillis: Long) {
        val minutes = hub.settings.lockAfterMinutes
        if (!lockedAtStart(hub) || minutes < 0) return
        if (awayMillis >= minutes * 60_000L) hub.set { copy(locked = true) }
    }
}
