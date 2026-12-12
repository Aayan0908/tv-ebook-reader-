package com.example.data.kodi

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.data.model.KodiAddonInfo
import com.example.data.model.KodiFileItem
import com.example.data.model.KodiServerConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class DiscoveredKodiHost(
  val ipAddress: String,
  val port: Int = 8080,
  val serverName: String = "Kodi Media Center",
  val kodiVersion: String = ""
)

data class KodiInspectionResult(
  val updatedConfig: KodiServerConfig,
  val addons: List<KodiAddonInfo>,
  val kodicsMaxAddon: KodiAddonInfo?,
  val kViewerAddon: KodiAddonInfo?
)

/**
 * Native Kodi JSON-RPC v6 + HTTP VFS client.
 * Supports Kodi discovery, inspecting installed add-ons (including KodicsMAX and plugin.image.k-viewer),
 * browsing Kodi Virtual File System sources and plugin:// paths, downloading archives via /vfs/,
 * and launching add-ons or items directly on the Kodi TV host.
 */
object KodiManager {
  private const val TAG = "TVReader_Kodi"
  private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

  private val client = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(10, TimeUnit.SECONDS)
    .build()

  fun sanitizeHost(rawHost: String): String {
    var clean = rawHost.trim()
      .removePrefix("http://")
      .removePrefix("https://")
      .substringBefore("/")
    if (clean.contains(":")) {
      clean = clean.substringBefore(":")
    }
    return clean.trim()
  }

  private fun baseUrl(config: KodiServerConfig): String {
    val host = sanitizeHost(config.host)
    val port = config.port.takeIf { it in 1..65535 } ?: 8080
    return "http://$host:$port"
  }

  private fun applyAuth(builder: Request.Builder, config: KodiServerConfig): Request.Builder {
    if (config.username.isNotBlank() || config.password.isNotBlank()) {
      builder.header("Authorization", Credentials.basic(config.username, config.password))
    }
    return builder
  }

  fun buildVfsUrl(config: KodiServerConfig, vfsPath: String): String {
    val encoded = URLEncoder.encode(vfsPath, "UTF-8").replace("+", "%20")
    return "${baseUrl(config)}/vfs/$encoded"
  }

  fun buildImageUrl(config: KodiServerConfig, thumbnailPath: String?): String? {
    if (thumbnailPath.isNullOrBlank()) return null
    if (thumbnailPath.startsWith("http://") || thumbnailPath.startsWith("https://")) return thumbnailPath
    val encoded = URLEncoder.encode(thumbnailPath, "UTF-8").replace("+", "%20")
    return "${baseUrl(config)}/image/$encoded"
  }

  private suspend fun executeJsonRpc(
    config: KodiServerConfig,
    method: String,
    params: JSONObject? = null
  ): Result<JSONObject> = withContext(Dispatchers.IO) {
    val cleanHost = sanitizeHost(config.host)
    if (cleanHost.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Kodi host IP or hostname is required."))
    }

    val rpcBody = JSONObject().apply {
      put("jsonrpc", "2.0")
      put("id", 1)
      put("method", method)
      if (params != null) {
        put("params", params)
      }
    }

    runCatching {
      val req = applyAuth(
        Request.Builder()
          .url("${baseUrl(config)}/jsonrpc")
          .post(rpcBody.toString().toRequestBody(JSON_MEDIA_TYPE)),
        config
      ).build()

      client.newCall(req).execute().use { resp ->
        if (resp.code == 401) {
          throw IllegalStateException("Kodi HTTP Web Server authentication failed (401). Check username/password.")
        }
        if (!resp.isSuccessful) {
          throw IllegalStateException("Kodi HTTP error ${resp.code}: ${resp.message}")
        }
        val bodyStr = resp.body?.string().orEmpty()
        val json = JSONObject(bodyStr)
        if (json.has("error")) {
          val err = json.optJSONObject("error")
          throw IllegalStateException(err?.optString("message") ?: "Kodi JSON-RPC error")
        }
        json
      }
    }
  }

  suspend fun verifyAndInspectServer(config: KodiServerConfig): Result<KodiInspectionResult> = withContext(Dispatchers.IO) {
    runCatching {
      val pingJson = executeJsonRpc(config, "JSONRPC.Ping").getOrThrow()
      val pingResult = pingJson.optString("result")
      if (!pingResult.equals("pong", ignoreCase = true)) {
        throw IllegalStateException("Unexpected JSONRPC.Ping reply: $pingResult")
      }

      val propsJson = executeJsonRpc(
        config,
        "Application.GetProperties",
        JSONObject().put("properties", JSONArray(listOf("name", "version")))
      ).getOrNull()

      val propsResult = propsJson?.optJSONObject("result")
      val appName = propsResult?.optString("name")?.takeIf { it.isNotBlank() } ?: config.name
      val verObj = propsResult?.optJSONObject("version")
      val versionLabel = if (verObj != null) {
        "${verObj.optInt("major", 20)}.${verObj.optInt("minor", 0)}"
      } else {
        "Connected"
      }

      val addons = getInstalledAddons(config).getOrDefault(emptyList())
      val kodicsMax = addons.firstOrNull {
        it.addonId.contains("kodics", ignoreCase = true) ||
          it.name.contains("kodics", ignoreCase = true)
      }
      val kViewer = addons.firstOrNull {
        it.addonId.equals("plugin.image.k-viewer", ignoreCase = true) ||
          it.addonId.contains("k-viewer", ignoreCase = true) ||
          it.name.contains("k-viewer", ignoreCase = true)
      }

      val updated = config.copy(
        host = sanitizeHost(config.host),
        name = if (config.name.isBlank()) appName else config.name,
        kodiVersion = "Kodi $versionLabel",
        hasKodicsMax = kodicsMax != null,
        hasKViewer = kViewer != null,
        isVerified = true,
        lastConnected = System.currentTimeMillis()
      )

      KodiInspectionResult(
        updatedConfig = updated,
        addons = addons,
        kodicsMaxAddon = kodicsMax,
        kViewerAddon = kViewer
      )
    }
  }

  suspend fun getInstalledAddons(config: KodiServerConfig): Result<List<KodiAddonInfo>> = withContext(Dispatchers.IO) {
    val params = JSONObject().apply {
      put("properties", JSONArray(listOf("name", "version", "summary", "enabled", "thumbnail")))
    }
    executeJsonRpc(config, "Addons.GetAddons", params).map { json ->
      val resultObj = json.optJSONObject("result") ?: return@map emptyList()
      val arr = resultObj.optJSONArray("addons") ?: return@map emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("addonid")
          if (id.isBlank()) continue
          val type = obj.optString("type")
          val isComicOrImageOrReader = id.contains("kodics", ignoreCase = true) ||
            id.contains("k-viewer", ignoreCase = true) ||
            id.contains("comic", ignoreCase = true) ||
            id.contains("manga", ignoreCase = true) ||
            id.contains("ebook", ignoreCase = true) ||
            id.contains("epub", ignoreCase = true) ||
            id.contains("pdf", ignoreCase = true) ||
            id.contains("book", ignoreCase = true) ||
            id.contains("calibre", ignoreCase = true) ||
            id.contains("image", ignoreCase = true) ||
            type.contains("image", ignoreCase = true) ||
            type.contains("pluginsource", ignoreCase = true)
          if (isComicOrImageOrReader) {
            add(
              KodiAddonInfo(
                addonId = id,
                name = obj.optString("name").ifBlank { id },
                version = obj.optString("version"),
                type = type,
                summary = obj.optString("summary"),
                enabled = obj.optBoolean("enabled", true),
                thumbnailUrl = buildImageUrl(config, obj.optString("thumbnail"))
              )
            )
          }
        }
      }.sortedWith(
        compareByDescending<KodiAddonInfo> {
          it.addonId.contains("kodics", ignoreCase = true) || it.addonId.contains("k-viewer", ignoreCase = true)
        }.thenBy { it.name.lowercase() }
      )
    }
  }

  suspend fun getSources(config: KodiServerConfig, media: String = "files"): Result<List<KodiFileItem>> =
    withContext(Dispatchers.IO) {
      val params = JSONObject().put("media", media)
      executeJsonRpc(config, "Files.GetSources", params).map { json ->
        val resultObj = json.optJSONObject("result") ?: return@map emptyList()
        val arr = resultObj.optJSONArray("sources") ?: return@map emptyList()
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val file = obj.optString("file")
            if (file.isBlank()) continue
            add(
              KodiFileItem(
                label = obj.optString("label").ifBlank { file },
                file = file,
                fileType = "directory"
              )
            )
          }
        }
      }
    }

  suspend fun getDirectory(
    config: KodiServerConfig,
    directoryPath: String,
    media: String = "files"
  ): Result<List<KodiFileItem>> = withContext(Dispatchers.IO) {
    val params = JSONObject().apply {
      put("directory", directoryPath)
      put("media", media)
      put("properties", JSONArray(listOf("file", "mimetype", "size", "thumbnail", "title")))
    }
    executeJsonRpc(config, "Files.GetDirectory", params).map { json ->
      val resultObj = json.optJSONObject("result") ?: return@map emptyList()
      val arr = resultObj.optJSONArray("files") ?: return@map emptyList()
      buildList {
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val file = obj.optString("file")
          if (file.isBlank()) continue
          val fileType = obj.optString("filetype").ifBlank { "file" }
          val label = obj.optString("label").ifBlank { file.substringAfterLast('/') }
          add(
            KodiFileItem(
              label = label,
              file = file,
              fileType = fileType,
              mimeType = obj.optString("mimetype"),
              size = obj.optLong("size", 0L),
              thumbnailUrl = buildImageUrl(config, obj.optString("thumbnail"))
            )
          )
        }
      }.sortedWith(compareByDescending<KodiFileItem> { it.isDirectory }.thenBy { it.label.lowercase() })
    }
  }

  suspend fun executeAddon(
    config: KodiServerConfig,
    addonId: String,
    paramsMap: Map<String, String> = emptyMap()
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val params = JSONObject().apply {
      put("addonid", addonId)
      if (paramsMap.isNotEmpty()) {
        val pObj = JSONObject()
        paramsMap.forEach { (k, v) -> pObj.put(k, v) }
        put("params", pObj)
      }
    }
    executeJsonRpc(config, "Addons.ExecuteAddon", params).map { Unit }
  }

  suspend fun openItemOnKodi(config: KodiServerConfig, vfsFile: String): Result<Unit> = withContext(Dispatchers.IO) {
    val params = JSONObject().apply {
      put("item", JSONObject().put("file", vfsFile))
    }
    executeJsonRpc(config, "Player.Open", params).map { Unit }
  }

  suspend fun downloadVfsFile(
    config: KodiServerConfig,
    vfsPath: String,
    destFile: File,
    onProgress: (Float) -> Unit = {}
  ): Result<File> = withContext(Dispatchers.IO) {
    runCatching {
      val directVfsUrl = buildVfsUrl(config, vfsPath)
      val downloaded = tryHttpDownload(config, directVfsUrl, destFile, onProgress)
      if (downloaded) {
        return@runCatching destFile
      }

      // Fallback to Files.PrepareDownload -> relative HTTP path
      val prepJson = executeJsonRpc(
        config,
        "Files.PrepareDownload",
        JSONObject().put("path", vfsPath)
      ).getOrNull()
      val relPath = prepJson?.optJSONObject("result")
        ?.optJSONObject("details")
        ?.optString("path")
        ?.takeIf { it.isNotBlank() }
        ?: throw IllegalStateException("Kodi server did not permit VFS download for $vfsPath")

      val preparedUrl = "${baseUrl(config)}/${relPath.trimStart('/')}"
      if (!tryHttpDownload(config, preparedUrl, destFile, onProgress)) {
        throw IllegalStateException("Failed downloading file from Kodi HTTP VFS.")
      }
      destFile
    }
  }

  private fun tryHttpDownload(
    config: KodiServerConfig,
    url: String,
    destFile: File,
    onProgress: (Float) -> Unit
  ): Boolean {
    return runCatching {
      val req = applyAuth(Request.Builder().url(url), config).build()
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return false
        val body = resp.body ?: return false
        val total = body.contentLength().coerceAtLeast(1L)
        destFile.parentFile?.mkdirs()
        body.byteStream().use { input ->
          FileOutputStream(destFile).use { output ->
            val buf = ByteArray(16384)
            var downloaded = 0L
            while (true) {
              val read = input.read(buf)
              if (read == -1) break
              output.write(buf, 0, read)
              downloaded += read
              if (total > 0) {
                onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0.05f, 1f))
              }
            }
          }
        }
        true
      }
    }.getOrDefault(false)
  }

  suspend fun discoverKodiHosts(context: Context): List<DiscoveredKodiHost> = withContext(Dispatchers.IO) {
    val candidates = linkedSetOf<String>()
    val prefix = getLocalSubnetPrefix(context)
    if (prefix != null) {
      for (i in 1..254) {
        candidates.add("$prefix.$i")
      }
    } else {
      candidates.add("127.0.0.1")
    }

    coroutineScope {
      candidates.chunked(32).flatMap { batch ->
        batch.map { ip ->
          async {
            if (isPortOpen(ip, 8080, 140)) {
              val probeCfg = KodiServerConfig(host = ip, port = 8080, username = "", password = "")
              val ping = executeJsonRpc(probeCfg, "JSONRPC.Ping").getOrNull()
              if (ping != null) {
                val props = executeJsonRpc(
                  probeCfg,
                  "Application.GetProperties",
                  JSONObject().put("properties", JSONArray(listOf("name", "version")))
                ).getOrNull()?.optJSONObject("result")
                val name = props?.optString("name")?.ifBlank { "Kodi ($ip)" } ?: "Kodi ($ip)"
                val verObj = props?.optJSONObject("version")
                val ver = if (verObj != null) "Kodi ${verObj.optInt("major", 20)}.${verObj.optInt("minor", 0)}" else ""
                DiscoveredKodiHost(ipAddress = ip, port = 8080, serverName = name, kodiVersion = ver)
              } else {
                DiscoveredKodiHost(ipAddress = ip, port = 8080, serverName = "Kodi Web Host ($ip)", kodiVersion = "Auth Required")
              }
            } else {
              null
            }
          }
        }.awaitAll().filterNotNull()
      }
    }
  }

  private fun isPortOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
    return try {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(ip, port), timeoutMs)
        true
      }
    } catch (_: Exception) {
      false
    }
  }

  private fun getLocalSubnetPrefix(context: Context): String? {
    return runCatching {
      val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      val activeNet = cm?.activeNetwork
      val caps = cm?.getNetworkCapabilities(activeNet)
      val hasNetwork = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
      if (!hasNetwork) return@runCatching null

      NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
        .asSequence()
        .filter { it.isUp && !it.isLoopback }
        .flatMap { it.inetAddresses.asSequence() }
        .filterIsInstance<Inet4Address>()
        .mapNotNull { it.hostAddress }
        .firstOrNull { ip -> ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.") }
        ?.substringBeforeLast('.')
    }.getOrNull()
  }
}
