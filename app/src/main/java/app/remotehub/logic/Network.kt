// PC가 켜져 있는지, 폰의 Tailscale이 켜져 있는지 확인하고, 켜기 신호를 보낸다.

package app.remotehub.logic

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

object Network {
    /** 주소의 포트에 연결되는지 (PC가 켜져 있으면 원격 데스크톱 포트가 열려 있다) */
    suspend fun canConnect(host: String, port: Int, timeoutMillis: Int = 2500): Boolean = withContext(Dispatchers.IO) {
        runCatching { Socket().use { it.connect(InetSocketAddress(host, port), timeoutMillis) } }.isSuccess
    }

    /** 연결하는 데 걸린 시간(ms). 연결되지 않으면 null */
    suspend fun connectTime(host: String, port: Int, timeoutMillis: Int = 2500): Int? = withContext(Dispatchers.IO) {
        val start = System.nanoTime()
        runCatching { Socket().use { it.connect(InetSocketAddress(host, port), timeoutMillis) } }
            .map { ((System.nanoTime() - start) / 1_000_000).toInt() }.getOrNull()
    }

    /** VPN(Tailscale)이 켜져 있는지. Tailscale인지까지는 알 수 없어서 "VPN이 하나도 없으면 꺼짐"으로 본다. */
    /** 주소들에 동시에 ping을 한 번씩 보내고, 하나라도 응답했는지 알려 준다. */
    suspend fun anyAnswers(hosts: List<String>): Boolean = coroutineScope {
        hosts.map { host -> async(Dispatchers.IO) { ping(host) } }.awaitAll().any { it }
    }

    private fun ping(host: String): Boolean = runCatching {
        val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", host).redirectErrorStream(true).start()
        // 출력은 몇 줄뿐이라 읽지 않고 두어도 막히지 않는다 (먼저 닫으면 ping이 실패로 끝난다).
        if (!process.waitFor(4, TimeUnit.SECONDS)) { process.destroy(); false } else process.exitValue() == 0
    }.getOrDefault(false)

    fun vpnIsOn(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        return manager.allNetworks.any { manager.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true }
    }

    /** AA:BB:CC:DD:EE:FF 형식으로 맞춘다. 형식이 틀리면 null */
    fun formatMac(text: String): String? {
        val hex = text.filter { it.isLetterOrDigit() }.uppercase()
        if (hex.length != 12 || hex.any { it !in "0123456789ABCDEF" }) return null
        return hex.chunked(2).joinToString(":")
    }

    /** 같은 와이파이 안에서 직접 켜기 신호(매직 패킷)를 뿌린다. 집 밖에서는 닿지 않는다. */
    suspend fun broadcastWake(mac: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val address = mac.split(":").map { it.toInt(16).toByte() }.toByteArray()
            val packet = ByteArray(6) { 0xFF.toByte() } + (1..16).flatMap { address.asIterable() }
            DatagramSocket().use { socket ->
                socket.broadcast = true
                socket.send(DatagramPacket(packet, packet.size, InetAddress.getByName("255.255.255.255"), 9))
            }
        }.isSuccess
    }
}
