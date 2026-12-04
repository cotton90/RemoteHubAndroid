// 이 폰의 SSH 키: 처음 한 번 만들고, 폰 안에 암호화해서 보관한다.

package app.remotehub.logic

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import net.i2p.crypto.eddsa.EdDSAPrivateKey
import net.i2p.crypto.eddsa.EdDSAPublicKey
import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec
import net.i2p.crypto.eddsa.spec.EdDSAPublicKeySpec
import net.schmizz.sshj.common.Buffer
import java.io.File
import java.security.KeyPair
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** ed25519 키 한 쌍. 비밀 키의 씨앗(32바이트)만 저장하고, 나머지는 씨앗에서 다시 만든다. */
class SshKey(context: Context) {
    private val file = File(context.filesDir, "ssh_key.bin")

    /** 저장된 키를 읽는다. 없으면 새로 만든다. */
    val pair: KeyPair by lazy {
        val seed = load() ?: ByteArray(32).also { SecureRandom().nextBytes(it); save(it) }
        val curve = EdDSANamedCurveTable.getByName("Ed25519")
        val private = EdDSAPrivateKey(EdDSAPrivateKeySpec(seed, curve))
        KeyPair(EdDSAPublicKey(EdDSAPublicKeySpec(private.a, curve)), private)
    }

    /** PC와 공유기의 authorized_keys에 넣는 한 줄 */
    val publicLine: String by lazy {
        val blob = Buffer.PlainBuffer().putPublicKey(pair.public).compactData
        "ssh-ed25519 " + Base64.encodeToString(blob, Base64.NO_WRAP) + " RemoteHub-Android"
    }

    // 씨앗은 안드로이드 키 저장소의 키로 암호화한다. 파일만 빼내서는 쓸 수 없다.
    private fun wrappingKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }

    private fun save(seed: ByteArray) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, wrappingKey()) }
        file.writeBytes(cipher.iv + cipher.doFinal(seed))   // 앞 12바이트가 IV
    }

    private fun load(): ByteArray? = runCatching {
        val bytes = file.readBytes()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey(), GCMParameterSpec(128, bytes, 0, 12))
        cipher.doFinal(bytes, 12, bytes.size - 12).takeIf { it.size == 32 }
    }.getOrNull()

    private companion object { const val ALIAS = "remotehub_ssh_key" }
}
