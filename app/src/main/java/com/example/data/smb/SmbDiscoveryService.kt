package com.example.data.smb

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredSmbHost(
  val ipAddress: String,
  val port: Int = 445,
  val hostName: String = "",
  val displayName: String = "",
  val discoverySource: String = "LAN Port 445",
  val latencyMs: Long = 0L,
  val isReachable: Boolean = true
)

object SmbDiscoveryService {
  private const val TAG = "TVReader_SmbDiscovery"
  private const val PROBE_TIMEOUT_MS = 220
  private const val NSD_DISCOVERY_WINDOW_MS = 1400L
  private const val SMB_SERVICE_TYPE = "_smb._tcp."

  /**
   * Discovers active SMB/CIFS devices on the local network using both:
   * 1. Android NsdManager mDNS service discovery (_smb._tcp.)
   * 2. Concurrent TCP port 445 scanning across active IPv4 LAN subnets (Wi-Fi & Ethernet)
   */
  suspend fun discoverLocalSmbServers(context: Context): List<DiscoveredSmbHost> = withContext(Dispatchers.IO) {
    val discoveredMap = ConcurrentHashMap<String, DiscoveredSmbHost>()

    coroutineScope {
      val nsdJob = async {
        discoverViaNsd(context.applicationContext, discoveredMap)
      }

      val subnetJob = async {
        val subnets = getLocalSubnets(context.applicationContext)
        val probeQueue = linkedSetOf<String>()
        val priorityOctets = listOf(1, 2, 10, 20, 50, 100, 101, 110, 120, 150, 200, 236, 250, 254)
        for (prefix in subnets) {
          priorityOctets.forEach { probeQueue.add("$prefix.$it") }
          for (hostOctet in 1..254) {
            probeQueue.add("$prefix.$hostOctet")
          }
        }

        val semaphore = Semaphore(32)
        val localIps = getLocalIpv4Addresses()
        probeQueue
          .filter { it !in localIps }
          .map { ip ->
            async {
              semaphore.withPermit {
                val latency = probeSmbPortLatency(ip, 445)
                if (latency != null) {
                  val hostName = runCatching {
                    InetAddress.getByName(ip).canonicalHostName
                  }.getOrDefault(ip)
                  val cleanHost = if (hostName == ip || hostName.isBlank()) "" else hostName
                  val entry = DiscoveredSmbHost(
                    ipAddress = ip,
                    port = 445,
                    hostName = cleanHost.ifBlank { ip },
                    displayName = if (cleanHost.isNotBlank()) "$cleanHost ($ip)" else "SMB Device ($ip)",
                    discoverySource = "LAN Port 445",
                    latencyMs = latency,
                    isReachable = true
                  )
                  discoveredMap.merge(ip, entry) { existing, incoming ->
                    if (existing.discoverySource.contains("mDNS")) {
                      existing.copy(latencyMs = incoming.latencyMs)
                    } else {
                      incoming
                    }
                  }
                }
              }
            }
          }
          .awaitAll()
      }

      nsdJob.await()
      subnetJob.await()
    }

    discoveredMap.values.sortedWith(
      compareBy<DiscoveredSmbHost> { !it.discoverySource.contains("mDNS") }
        .thenBy { it.latencyMs }
        .thenBy { it.displayName.lowercase() }
    )
  }

  @Suppress("DEPRECATION")
  private suspend fun discoverViaNsd(
    context: Context,
    discoveredMap: ConcurrentHashMap<String, DiscoveredSmbHost>
  ) {
    val nsdManager = runCatching {
      context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    }.getOrNull() ?: return

    val wifiLock = runCatching {
      val wifi = context.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      wifi?.createMulticastLock("tv_reader_smb_mdns")?.apply {
        setReferenceCounted(false)
        acquire()
      }
    }.getOrNull()

    val discoveryListener = object : NsdManager.DiscoveryListener {
      override fun onDiscoveryStarted(regType: String) {}
      override fun onServiceFound(serviceInfo: NsdServiceInfo) {
        if (!serviceInfo.serviceType.contains("_smb")) return
        runCatching {
          nsdManager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceResolved(resolved: NsdServiceInfo) {
              val ip = resolved.host?.hostAddress ?: return
              val port = if (resolved.port > 0) resolved.port else 445
              val serviceName = resolved.serviceName?.trim().orEmpty()
              val display = if (serviceName.isNotBlank()) "$serviceName ($ip)" else "SMB Host ($ip)"
              discoveredMap[ip] = DiscoveredSmbHost(
                ipAddress = ip,
                port = port,
                hostName = serviceName.ifBlank { ip },
                displayName = display,
                discoverySource = "mDNS (_smb._tcp)",
                latencyMs = 1L,
                isReachable = true
              )
            }
          })
        }
      }

      override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
      override fun onDiscoveryStopped(serviceType: String) {}
      override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
        Log.w(TAG, "NSD start discovery failed: $errorCode")
      }

      override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
    }

    try {
      nsdManager.discoverServices(SMB_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
      delay(NSD_DISCOVERY_WINDOW_MS)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "NSD SMB discovery skipped: ${e.message}")
    } finally {
      runCatching { nsdManager.stopServiceDiscovery(discoveryListener) }
      runCatching {
        if (wifiLock?.isHeld == true) wifiLock.release()
      }
    }
  }

  private fun probeSmbPortLatency(ip: String, port: Int): Long? {
    val start = System.currentTimeMillis()
    return try {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(ip, port), PROBE_TIMEOUT_MS)
        (System.currentTimeMillis() - start).coerceAtLeast(1L)
      }
    } catch (_: Exception) {
      null
    }
  }

  private fun getLocalIpv4Addresses(): Set<String> {
    val result = mutableSetOf<String>()
    runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return result
      for (intf in Collections.list(interfaces)) {
        if (!intf.isUp || intf.isLoopback) continue
        for (addr in Collections.list(intf.inetAddresses)) {
          if (!addr.isLoopbackAddress && addr is Inet4Address) {
            addr.hostAddress?.let { result.add(it) }
          }
        }
      }
    }
    return result
  }

  private fun getLocalSubnets(context: Context): List<String> {
    val prefixes = linkedSetOf<String>()
    for (ip in getLocalIpv4Addresses()) {
      if (ip.contains(".")) {
        prefixes.add(ip.substringBeforeLast("."))
      }
    }
    if (prefixes.isEmpty()) {
      val wifiIp = getWifiIpAddress(context)
      if (!wifiIp.isNullOrBlank() && wifiIp.contains(".")) {
        prefixes.add(wifiIp.substringBeforeLast("."))
      }
    }
    if (prefixes.isEmpty()) {
      prefixes.add("192.168.1")
      prefixes.add("192.168.0")
    }
    return prefixes.toList()
  }

  @Suppress("DEPRECATION")
  private fun getWifiIpAddress(context: Context): String? {
    return try {
      val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      val ipInt = wifiManager?.connectionInfo?.ipAddress ?: 0
      if (ipInt != 0) {
        String.format(
          "%d.%d.%d.%d",
          ipInt and 0xff,
          ipInt shr 8 and 0xff,
          ipInt shr 16 and 0xff,
          ipInt shr 24 and 0xff
        )
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }
}
