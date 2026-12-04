// SSH로 PC나 공유기에 명령을 보낸다. 명령마다 연결을 새로 열고 닫는다.

package app.remotehub.logic

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.schmizz.keepalive.KeepAliveProvider
import net.schmizz.sshj.AndroidConfig
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.SecurityUtils
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.io.Closeable
import java.nio.charset.Charset
import java.security.PublicKey
import java.security.Security
import java.util.concurrent.TimeUnit

/** 명령 하나의 결과. status가 0이면 성공, null이면 연결하지 못했거나 끝나지 않았다. */
data class SshResult(val status: Int?, val output: String, val error: String? = null) {
    val ok: Boolean get() = status == 0
    /** 사람에게 보여 줄 한 줄 */
    val reason: String get() = error ?: output.lines().lastOrNull { it.isNotBlank() } ?: "연결할 수 없습니다"
}

class Ssh(context: Context, private val key: SshKey) {
    private val hosts = context.getSharedPreferences("known_hosts", Context.MODE_PRIVATE)

    init {
        // 안드로이드에 들어 있는 BouncyCastle은 일부만 있어서, 앱에 넣은 온전한 것으로 바꾼다.
        Security.removeProvider("BC")
        Security.insertProviderAt(BouncyCastleProvider(), 1)
    }

    /** 명령을 실행하고 끝날 때까지 기다린다. input은 명령의 입력으로 넘길 글자(스크립트)다. */
    suspend fun run(host: String, user: String, command: String, input: String? = null, timeoutSeconds: Long = 25): SshResult =
        withContext(Dispatchers.IO) {
            try {
                connect(host, user).use { client ->
                    client.startSession().use { session ->
                        val running = session.exec(command)
                        if (input != null) running.outputStream.use { it.write(input.toByteArray()) }
                        val output = running.inputStream.readBytes().toString(pcCharset)
                        val errors = running.errorStream.readBytes().toString(pcCharset)
                        running.join(timeoutSeconds, TimeUnit.SECONDS)
                        SshResult(running.exitStatus, (output + "\n" + errors).trim())
                    }
                }
            } catch (e: Exception) {
                SshResult(null, "", explain(e))
            }
        }

    /**
     * 명령을 실행한 채로 두고, 출력이 한 줄 올 때마다 onLine을 부른다. 연결이 끝나면 돌아온다.
     * 돌려준 Closeable을 닫으면 연결을 끊는다 (opened로 알려 준다).
     */
    suspend fun stream(host: String, user: String, command: String, input: String,
                       opened: (Closeable) -> Unit, onLine: (String) -> Unit): Unit = withContext(Dispatchers.IO) {
        try {
            connect(host, user, keepAlive = true).use { client ->
                opened(Closeable { runCatching { client.disconnect() } })
                client.startSession().use { session ->
                    val running = session.exec(command)
                    running.outputStream.use { it.write(input.toByteArray()) }
                    running.inputStream.bufferedReader(pcCharset).forEachLine(onLine)
                }
            }
        } catch (_: Exception) { }   // 끊기면 그냥 끝난다. 다시 여는 것은 부른 쪽의 일이다.
    }

    private fun connect(host: String, user: String, keepAlive: Boolean = false): SSHClient {
        val config = AndroidConfig()
        if (keepAlive) config.keepAliveProvider = KeepAliveProvider.KEEP_ALIVE
        val client = SSHClient(config)
        client.connectTimeout = 6000
        client.addHostKeyVerifier(RememberFirst(hosts))
        client.connect(host, 22)
        if (keepAlive) client.connection.keepAlive.keepAliveInterval = 5
        client.authPublickey(user, client.loadKeys(key.pair))
        return client
    }

    private fun explain(e: Exception): String {
        val text = e.message.orEmpty()
        return when {
            text.contains("Exhausted available authentication") -> "이 폰의 키가 등록되어 있지 않습니다. 설정에서 키를 복사해 등록해 주세요."
            text.contains("Could not verify") -> "상대의 서버 키가 전에 본 것과 다릅니다."
            e is java.net.UnknownHostException -> "주소를 찾을 수 없습니다. Tailscale이 켜져 있는지 확인하세요."
            e is java.net.SocketTimeoutException || text.contains("timed out") || text.contains("refused") || text.contains("unreachable") ->
                "연결할 수 없습니다. Tailscale이 켜져 있는지 확인하세요."
            else -> text.ifBlank { e.javaClass.simpleName }
        }
    }

    private companion object {
        /** 한글 Windows의 명령 출력은 CP949다. */
        val pcCharset: Charset = runCatching { Charset.forName("x-windows-949") }.getOrDefault(Charsets.UTF_8)
    }
}

/** 처음 접속할 때 본 서버 키를 적어 두고, 다음부터는 같은 키일 때만 접속한다. */
private class RememberFirst(private val store: android.content.SharedPreferences) : HostKeyVerifier {
    override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
        val seen = SecurityUtils.getFingerprint(key)
        val known = store.getString(hostname, null) ?: run {
            store.edit().putString(hostname, seen).apply()
            return true
        }
        return known == seen
    }

    override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = emptyList()
}
