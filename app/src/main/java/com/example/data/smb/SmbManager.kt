package com.example.data.smb

import android.util.Log
import com.example.data.model.BookFormat
import com.example.data.model.SmbFileItem
import com.example.data.model.SmbShareConfig
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import kotlin.coroutines.cancellation.CancellationException

enum class DiagnosticStatus {
  SUCCESS,
  WARNING,
  FAILED,
  SKIPPED
}

data class DiagnosticStep(
  val stepName: String,
  val status: DiagnosticStatus,
  val summary: String,
  val technicalDetails: String? = null,
  val suggestedAction: String? = null
)

data class SmbDiagnosticReport(
  val isOverallSuccess: Boolean,
  val summaryMessage: String,
  val steps: List<DiagnosticStep>,
  val resolvedHost: String,
  val resolvedShare: String,
  val roundTripMs: Long = 0L
)

object SmbManager {
  private const val TAG = "TVReader_SMB"
  private const val SOCKET_TIMEOUT_MS = 4000

  suspend fun runDiagnostics(config: SmbShareConfig): SmbDiagnosticReport = withContext(Dispatchers.IO) {
    val steps = mutableListOf<DiagnosticStep>()
    var overallSuccess = true
    var resolvedHost = config.host.trim()
    var resolvedShare = config.shareName.trim()
    var roundTripTime = 0L

    // Step 1: Input Syntax & Hygiene Check
    val syntaxErrors = mutableListOf<String>()
    val syntaxFixes = mutableListOf<String>()

    if (resolvedHost.contains(":")) {
      val parts = resolvedHost.split(":")
      resolvedHost = parts[0]
      syntaxErrors.add("Host contained port '${parts.getOrNull(1)}'. Port should be specified separately.")
      syntaxFixes.add("Auto-stripped port from host address. TV Reader will use port ${config.port}.")
    }

    if (resolvedShare.contains("/") || resolvedShare.contains("\\")) {
      val cleaned = resolvedShare.trim('/', '\\')
      val lastPart = cleaned.substringAfterLast('/').substringAfterLast('\\')
      syntaxErrors.add("Share name '$resolvedShare' appears to be a disk path, not a Samba share name.")
      syntaxFixes.add("Samba clients connect to the share name (e.g. '$lastPart' or 'sambashare'), NOT the Linux disk path like '/home/user/...'")
      resolvedShare = lastPart
    }

    if (syntaxErrors.isNotEmpty()) {
      steps.add(
        DiagnosticStep(
          stepName = "Address & Share Format",
          status = DiagnosticStatus.WARNING,
          summary = "Auto-adjusted inputs to standard SMB format",
          technicalDetails = syntaxErrors.joinToString("; "),
          suggestedAction = syntaxFixes.joinToString("\n")
        )
      )
    } else {
      steps.add(
        DiagnosticStep(
          stepName = "Address & Share Format",
          status = DiagnosticStatus.SUCCESS,
          summary = "Host '$resolvedHost' and Share '$resolvedShare' formatted properly"
        )
      )
    }

    // Step 2: TCP Reachability Check (Ping & Port 445 Check)
    val port = if (config.port > 0) config.port else 445
    val socketStartTime = System.currentTimeMillis()
    var socketReachable = false

    try {
      Socket().use { socket ->
        socket.connect(InetSocketAddress(resolvedHost, port), SOCKET_TIMEOUT_MS)
        socketReachable = true
        roundTripTime = System.currentTimeMillis() - socketStartTime
      }
      steps.add(
        DiagnosticStep(
          stepName = "Network Reachability (TCP Port $port)",
          status = DiagnosticStatus.SUCCESS,
          summary = "Host responded in ${roundTripTime}ms on port $port",
          technicalDetails = "Socket handshake succeeded to $resolvedHost:$port"
        )
      )
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      overallSuccess = false
      val errorMsg = e.localizedMessage ?: e.javaClass.simpleName
      steps.add(
        DiagnosticStep(
          stepName = "Network Reachability (TCP Port $port)",
          status = DiagnosticStatus.FAILED,
          summary = "Could not reach $resolvedHost on port $port",
          technicalDetails = "Socket connection failed: $errorMsg",
          suggestedAction = "1. Confirm the laptop/NAS is powered on and connected to the same Wi-Fi network.\n" +
              "2. Verify IP '$resolvedHost' by checking 'ip addr' or Wi-Fi settings.\n" +
              "3. Ensure the Samba service ('sudo systemctl status smbd') is active and port 445 is allowed by firewall."
        )
      )
      return@withContext SmbDiagnosticReport(
        isOverallSuccess = false,
        summaryMessage = "Connection failed: Host $resolvedHost is unreachable on port $port",
        steps = steps,
        resolvedHost = resolvedHost,
        resolvedShare = resolvedShare,
        roundTripMs = roundTripTime
      )
    }

    // Step 3: SMB Protocol Negotiation & Authentication
    var client: SMBClient? = null
    var connection: Connection? = null
    var session: Session? = null

    try {
      client = SMBClient()
      connection = client.connect(resolvedHost, port)

      val domain = if (config.domain.isBlank()) null else config.domain.trim()
      val authContext = if (config.username.isNotBlank()) {
        AuthenticationContext(
          config.username.trim(),
          config.password.toCharArray(),
          domain
        )
      } else {
        AuthenticationContext.anonymous()
      }

      session = connection.authenticate(authContext)

      steps.add(
        DiagnosticStep(
          stepName = "SMB Authentication",
          status = DiagnosticStatus.SUCCESS,
          summary = if (config.username.isNotBlank()) "Authenticated as user '${config.username}'" else "Connected anonymously",
          technicalDetails = "SMB2/SMB3 dialect negotiated successfully"
        )
      )
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      overallSuccess = false
      val errorMsg = e.localizedMessage ?: e.javaClass.simpleName
      steps.add(
        DiagnosticStep(
          stepName = "SMB Authentication",
          status = DiagnosticStatus.FAILED,
          summary = "Authentication failed on $resolvedHost",
          technicalDetails = "Auth error: $errorMsg",
          suggestedAction = "1. The Samba password is separate from your Linux login password. Set it using: 'sudo smbpasswd -a ${config.username.ifBlank { "<username>" }}'\n" +
              "2. Check if your smb.conf requires a domain (try 'WORKGROUP').\n" +
              "3. Verify your username has permissions in smb.conf."
        )
      )
      try { session?.close() } catch (_: Exception) {}
      try { connection?.close() } catch (_: Exception) {}
      try { client?.close() } catch (_: Exception) {}

      return@withContext SmbDiagnosticReport(
        isOverallSuccess = false,
        summaryMessage = "Authentication failed: Check username and Samba password",
        steps = steps,
        resolvedHost = resolvedHost,
        resolvedShare = resolvedShare,
        roundTripMs = roundTripTime
      )
    }

    // Step 4: Share Validation & Access Check
    try {
      val share = session.connectShare(resolvedShare)
      if (share is DiskShare) {
        val rootEntries = share.list("")
        val bookCount = rootEntries.count { BookFormat.isSupported(it.fileName) }
        val folderCount = rootEntries.count { (it.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L && it.fileName != "." && it.fileName != ".." }

        steps.add(
          DiagnosticStep(
            stepName = "Share Access & Directory Listing",
            status = DiagnosticStatus.SUCCESS,
            summary = "Connected to [$resolvedShare] successfully ($folderCount folders, $bookCount ebooks found)",
            technicalDetails = "DiskShare mounted with full read access"
          )
        )
        share.close()
      } else {
        steps.add(
          DiagnosticStep(
            stepName = "Share Access",
            status = DiagnosticStatus.WARNING,
            summary = "Share [$resolvedShare] is accessible but is not a standard disk share",
            technicalDetails = "Share type: ${share.javaClass.simpleName}"
          )
        )
        share.close()
      }
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      overallSuccess = false
      val errorMsg = e.localizedMessage ?: e.javaClass.simpleName
      steps.add(
        DiagnosticStep(
          stepName = "Share Access",
          status = DiagnosticStatus.FAILED,
          summary = "Could not open share [$resolvedShare]",
          technicalDetails = "Share connection error: $errorMsg",
          suggestedAction = "1. Run 'testparm -s' on the server to check the exact share name in brackets [shareName].\n" +
              "2. Check that 'read only = no' or 'guest ok = yes' / 'valid users' includes your username.\n" +
              "3. Confirm that the Linux folder path behind the share has read permissions ('chmod o+rx')."
        )
      )
    } finally {
      try { session?.close() } catch (_: Exception) {}
      try { connection?.close() } catch (_: Exception) {}
      try { client?.close() } catch (_: Exception) {}
    }

    val finalSummary = if (overallSuccess) {
      "Connection successful! Host, credentials, and share [$resolvedShare] are verified."
    } else {
      "Connection test failed. See diagnostic details above to resolve."
    }

    SmbDiagnosticReport(
      isOverallSuccess = overallSuccess,
      summaryMessage = finalSummary,
      steps = steps,
      resolvedHost = resolvedHost,
      resolvedShare = resolvedShare,
      roundTripMs = roundTripTime
    )
  }

  val shareService: SmbShareService = SmbShareService()

  suspend fun listShareFiles(config: SmbShareConfig, remoteSubdir: String = ""): List<SmbFileItem> {
    return listShareFilesWithStatus(config, remoteSubdir).getOrDefault(emptyList())
  }

  suspend fun listShareFilesWithStatus(
    config: SmbShareConfig,
    remoteSubdir: String = ""
  ): Result<List<SmbFileItem>> {
    return shareService.listFiles(config = config, remoteSubdir = remoteSubdir)
  }

  suspend fun downloadRemoteFile(
    config: SmbShareConfig,
    remoteFilePath: String,
    destLocalFile: File,
    onProgress: (Float) -> Unit = {}
  ): Boolean {
    return shareService.retrieveFile(
      config = config,
      remoteFilePath = remoteFilePath,
      destLocalFile = destLocalFile,
      onProgress = onProgress
    ).isSuccess
  }
}
