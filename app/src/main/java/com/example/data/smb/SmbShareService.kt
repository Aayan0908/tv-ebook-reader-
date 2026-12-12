package com.example.data.smb

import android.util.Log
import com.example.data.model.BookFormat
import com.example.data.model.SmbFileItem
import com.example.data.model.SmbShareConfig
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.EnumSet

/**
 * Service class backed by SMBj (com.hierynomus:smbj) to connect, list, traverse,
 * and retrieve files from configured SMB2/SMB3 network shares.
 */
class SmbShareService(
  private val clientFactory: () -> SMBClient = { SMBClient() }
) {
  companion object {
    private const val TAG = "TVReader_SmbService"
    private const val DEFAULT_SMB_PORT = 445
    private const val STREAM_BUFFER_SIZE = 32 * 1024
  }

  /**
   * Lists directories and supported ebook files (or all files when [includeAllFiles] is true)
   * at [remoteSubdir] inside the configured [SmbShareConfig].
   */
  suspend fun listFiles(
    config: SmbShareConfig,
    remoteSubdir: String = "",
    includeAllFiles: Boolean = false
  ): Result<List<SmbFileItem>> = withContext(Dispatchers.IO) {
    withConnectedShare(config) { share, _ ->
      val cleanPath = sanitizeRemoteSubdir(remoteSubdir)
      val items = listSingleDirectory(share, cleanPath, includeAllFiles)
      items.sortedWith(compareBy<SmbFileItem> { !it.isDirectory }.thenBy { it.name.lowercase() })
    }
  }

  /**
   * Recursively discovers ebook files across subdirectories up to [maxDepth] levels deep
   * within the configured SMB share.
   */
  suspend fun listEbookFilesRecursively(
    config: SmbShareConfig,
    rootSubdir: String = "",
    maxDepth: Int = 3
  ): Result<List<SmbFileItem>> = withContext(Dispatchers.IO) {
    withConnectedShare(config) { share, _ ->
      val collected = mutableListOf<SmbFileItem>()
      val queue = ArrayDeque<Pair<String, Int>>()
      queue.add(sanitizeRemoteSubdir(rootSubdir) to 0)

      while (queue.isNotEmpty()) {
        val (dirPath, depth) = queue.removeFirst()
        val entries = listSingleDirectory(share, dirPath, includeAllFiles = false)
        for (entry in entries) {
          if (entry.isDirectory) {
            if (depth < maxDepth) {
              queue.add(entry.path to (depth + 1))
            }
          } else {
            collected.add(entry)
          }
        }
      }

      collected.sortedBy { it.name.lowercase() }
    }
  }

  /**
   * Downloads / retrieves [remoteFilePath] from the configured [SmbShareConfig] and writes it
   * to [destLocalFile], reporting transfer progress (0f..1f) via [onProgress].
   */
  suspend fun retrieveFile(
    config: SmbShareConfig,
    remoteFilePath: String,
    destLocalFile: File,
    onProgress: (Float) -> Unit = {}
  ): Result<File> = withContext(Dispatchers.IO) {
    if (remoteFilePath.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Remote file path must not be blank."))
    }

    withConnectedShare(config) { share, _ ->
      val normalizedRemotePath = sanitizeRemoteSubdir(remoteFilePath)
      val smbFile = share.openFile(
        normalizedRemotePath,
        EnumSet.of(AccessMask.GENERIC_READ),
        null,
        SMB2ShareAccess.ALL,
        SMB2CreateDisposition.FILE_OPEN,
        null
      )

      try {
        val totalSize = smbFile.fileInformation.standardInformation.endOfFile
        var bytesRead = 0L

        destLocalFile.parentFile?.mkdirs()
        FileOutputStream(destLocalFile).use { fos ->
          smbFile.inputStream.use { input ->
            val buffer = ByteArray(STREAM_BUFFER_SIZE)
            var len: Int
            while (input.read(buffer).also { len = it } > 0) {
              fos.write(buffer, 0, len)
              bytesRead += len
              if (totalSize > 0L) {
                onProgress((bytesRead.toFloat() / totalSize.toFloat()).coerceIn(0f, 1f))
              }
            }
          }
        }
        onProgress(1f)
        destLocalFile
      } catch (t: Throwable) {
        if (destLocalFile.exists()) {
          destLocalFile.delete()
        }
        throw t
      } finally {
        try { smbFile.close() } catch (_: Exception) {}
      }
    }
  }

  /**
   * Reads a remote file from the SMB share into memory (bounded by [maxBytes]) for
   * quick preview or metadata parsing without persisting a permanent file.
   */
  suspend fun retrieveFileBytes(
    config: SmbShareConfig,
    remoteFilePath: String,
    maxBytes: Long = 16L * 1024L * 1024L
  ): Result<ByteArray> = withContext(Dispatchers.IO) {
    if (remoteFilePath.isBlank()) {
      return@withContext Result.failure(IllegalArgumentException("Remote file path must not be blank."))
    }

    withConnectedShare(config) { share, _ ->
      val normalizedRemotePath = sanitizeRemoteSubdir(remoteFilePath)
      val smbFile = share.openFile(
        normalizedRemotePath,
        EnumSet.of(AccessMask.GENERIC_READ),
        null,
        SMB2ShareAccess.ALL,
        SMB2CreateDisposition.FILE_OPEN,
        null
      )

      try {
        val totalSize = smbFile.fileInformation.standardInformation.endOfFile
        if (totalSize > maxBytes) {
          throw IllegalStateException("File size ($totalSize bytes) exceeds in-memory limit ($maxBytes bytes).")
        }
        ByteArrayOutputStream().use { out ->
          smbFile.inputStream.use { input ->
            val buffer = ByteArray(STREAM_BUFFER_SIZE)
            var readTotal = 0L
            var len: Int
            while (input.read(buffer).also { len = it } > 0) {
              readTotal += len
              if (readTotal > maxBytes) {
                throw IllegalStateException("Stream exceeded maximum in-memory limit ($maxBytes bytes).")
              }
              out.write(buffer, 0, len)
            }
          }
          out.toByteArray()
        }
      } finally {
        try { smbFile.close() } catch (_: Exception) {}
      }
    }
  }

  private fun listSingleDirectory(
    share: DiskShare,
    cleanPath: String,
    includeAllFiles: Boolean
  ): List<SmbFileItem> {
    val results = mutableListOf<SmbFileItem>()
    val fileList = share.list(cleanPath)

    for (entry in fileList) {
      val name = entry.fileName
      if (name == "." || name == "..") continue

      val isDir = (entry.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value) != 0L
      val entryRelPath = if (cleanPath.isEmpty()) name else "$cleanPath\\$name"
      val format = if (!isDir && BookFormat.isSupported(name)) BookFormat.fromFileName(name) else null

      if (isDir || format != null || includeAllFiles) {
        results.add(
          SmbFileItem(
            name = name,
            path = entryRelPath,
            isDirectory = isDir,
            size = entry.endOfFile,
            lastModified = entry.changeTime.toEpochMillis(),
            format = format
          )
        )
      }
    }
    return results
  }

  private fun <T> withConnectedShare(
    config: SmbShareConfig,
    block: (DiskShare, String) -> T
  ): Result<T> {
    val resolvedHost = sanitizeHost(config.host)
    val resolvedShare = sanitizeShareName(config.shareName)
    if (resolvedHost.isBlank()) {
      return Result.failure(IllegalArgumentException("SMB server host address is blank."))
    }
    if (resolvedShare.isBlank()) {
      return Result.failure(IllegalArgumentException("SMB share name is blank."))
    }

    var client: SMBClient? = null
    var connection: Connection? = null
    var session: Session? = null
    var share: DiskShare? = null

    return try {
      client = clientFactory()
      val port = if (config.port > 0) config.port else DEFAULT_SMB_PORT
      connection = client.connect(resolvedHost, port)
      val auth = buildAuthContext(config)
      session = connection.authenticate(auth)
      val connected = session.connectShare(resolvedShare)
      share = connected as? DiskShare
        ?: return Result.failure(IllegalStateException("Share '$resolvedShare' is not a readable disk share."))
      Result.success(block(share, resolvedShare))
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.e(TAG, "SMB operation failed on $resolvedHost/$resolvedShare: ${e.message}", e)
      Result.failure(e)
    } finally {
      try { share?.close() } catch (_: Exception) {}
      try { session?.close() } catch (_: Exception) {}
      try { connection?.close() } catch (_: Exception) {}
      try { client?.close() } catch (_: Exception) {}
    }
  }

  internal fun sanitizeHost(rawHost: String): String {
    return rawHost.trim().substringBefore(':').trim()
  }

  internal fun sanitizeShareName(rawShare: String): String {
    val trimmed = rawShare.trim().trim('/', '\\')
    return trimmed.substringAfterLast('/').substringAfterLast('\\').trim()
  }

  internal fun sanitizeRemoteSubdir(rawPath: String): String {
    return rawPath.trim('/', '\\').replace('/', '\\')
  }

  private fun buildAuthContext(config: SmbShareConfig): AuthenticationContext {
    val domain = config.domain.trim().ifBlank { null }
    return if (config.username.isNotBlank()) {
      AuthenticationContext(config.username.trim(), config.password.toCharArray(), domain)
    } else {
      AuthenticationContext.anonymous()
    }
  }
}
