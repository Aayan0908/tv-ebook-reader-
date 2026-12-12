package com.example.data.storage

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager as AndroidStorageManager
import android.os.storage.StorageVolume
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.model.BookFormat
import com.example.data.model.StorageVolumeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object StorageManager {
  private const val TAG = "TVReader_Storage"

  fun getStorageVolumes(context: Context): List<StorageVolumeInfo> {
    val list = mutableListOf<StorageVolumeInfo>()

    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val sm = context.getSystemService(Context.STORAGE_SERVICE) as? AndroidStorageManager
        sm?.storageVolumes?.forEach { volume ->
          val isPrimary = volume.isPrimary
          val isRemovable = volume.isRemovable
          val desc = volume.getDescription(context)
          val uuid = volume.uuid ?: (if (isPrimary) "primary" else "external")
          
          val path = if (isPrimary) {
            Environment.getExternalStorageDirectory().absolutePath
          } else {
            "/storage/$uuid"
          }

          val file = File(path)
          list.add(
            StorageVolumeInfo(
              id = uuid,
              name = desc ?: (if (isRemovable) "USB Drive ($uuid)" else "Internal Storage"),
              path = path,
              isRemovable = isRemovable,
              totalSpaceBytes = if (file.exists()) file.totalSpace else 0L,
              freeSpaceBytes = if (file.exists()) file.freeSpace else 0L
            )
          )
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "Failed to query system storage volumes: ${e.message}")
    }

    // Fallback: check /storage directly for removable drives
    if (list.none { it.isRemovable }) {
      try {
        val storageRoot = File("/storage")
        if (storageRoot.exists() && storageRoot.isDirectory) {
          storageRoot.listFiles()?.forEach { file ->
            val name = file.name
            if (name != "emulated" && name != "self" && file.isDirectory && file.canRead()) {
              list.add(
                StorageVolumeInfo(
                  id = name,
                  name = "Removable USB ($name)",
                  path = file.absolutePath,
                  isRemovable = true,
                  totalSpaceBytes = file.totalSpace,
                  freeSpaceBytes = file.freeSpace
                )
              )
            }
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "Fallback /storage check failed: ${e.message}")
      }
    }

    // Ensure at least primary storage is available
    if (list.isEmpty()) {
      val primaryDir = Environment.getExternalStorageDirectory()
      list.add(
        StorageVolumeInfo(
          id = "primary",
          name = "Internal Storage",
          path = primaryDir.absolutePath,
          isRemovable = false,
          totalSpaceBytes = primaryDir.totalSpace,
          freeSpaceBytes = primaryDir.freeSpace
        )
      )
    }

    return list
  }

  suspend fun scanDirectoryForEbooks(directory: File, maxDepth: Int = 3): List<File> = withContext(Dispatchers.IO) {
    val results = mutableListOf<File>()
    fun scanRecursive(dir: File, currentDepth: Int) {
      if (currentDepth > maxDepth || !dir.exists() || !dir.isDirectory || !dir.canRead()) return
      val files = dir.listFiles() ?: return
      for (f in files) {
        if (f.isDirectory) {
          if (!f.name.startsWith(".")) {
            scanRecursive(f, currentDepth + 1)
          }
        } else if (BookFormat.isSupported(f.name)) {
          results.add(f)
        }
      }
    }

    scanRecursive(directory, 0)
    results.sortedBy { it.name.lowercase() }
  }

  suspend fun importFromContentUri(context: Context, uri: Uri): File? = withContext(Dispatchers.IO) {
    try {
      var displayName = "imported_book_${System.currentTimeMillis()}"
      context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (nameIndex != -1) {
            val name = cursor.getString(nameIndex)
            if (!name.isNullOrBlank()) {
              displayName = name
            }
          }
        }
      }

      val booksDir = File(context.filesDir, "library_books")
      booksDir.mkdirs()
      val targetFile = File(booksDir, displayName)

      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(targetFile).use { output ->
          input.copyTo(output)
        }
      }

      targetFile
    } catch (e: Exception) {
      Log.e(TAG, "Failed to import content uri: ${e.message}", e)
      null
    }
  }

  fun getUsbTroubleshootingAdvice(): List<Pair<String, String>> {
    return listOf(
      "Power Requirements" to "Chromecast with Google TV and TV dongles require a powered USB-C hub (with Power Delivery passthrough). An unpowered OTG cable cannot deliver enough power to drive both the TV device and a USB thumb drive.",
      "File System Format" to "Android TV natively supports FAT32 and exFAT formatted USB drives. Many Android TV systems cannot mount NTFS or Apple APFS/HFS+ without external vendor drivers.",
      "Android 11+ Scoped Storage" to "On Android 11 and later (API 30+), direct file paths to external removable drives require using the Storage Access Framework (SAF) folder picker, or granting All Files Access via TV Settings -> Apps -> Special app access -> All files access.",
      "Check System Mount" to "Verify if the drive appears under Android TV Settings -> System -> Storage. If Android doesn't list the drive in system settings, check the USB hub or cable connection."
    )
  }
}
