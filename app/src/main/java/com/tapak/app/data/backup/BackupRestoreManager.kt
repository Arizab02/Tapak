package com.tapak.app.data.backup

import android.content.Context
import android.net.Uri
import com.tapak.app.data.local.TapakDatabase
import com.tapak.app.data.media.ProgressPhotoStorageManager
import com.tapak.app.data.preferences.AppSettings
import com.tapak.app.data.preferences.SettingsRepository
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupManifest(
  val formatVersion: Int = 2,
  val appName: String = "Tapak",
  val exportedAtMillis: Long,
  val photoFileCount: Int,
)

class BackupRestoreManager(
  private val context: Context,
  private val settingsRepository: SettingsRepository,
  private val storageManager: ProgressPhotoStorageManager,
) {

  private val json = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  suspend fun exportFullBackupZip(destinationUri: Uri): Result<BackupManifest> =
    withContext(Dispatchers.IO) {
      runCatching {
        val db = TapakDatabase.getInstance(context)
        db.checkpointWal()

        val dbFile = context.getDatabasePath(TapakDatabase.DATABASE_NAME)
        val settings = settingsRepository.getSettingsOnce()
        val progressRoot = storageManager.rootProgressDir()
        val photoFiles = progressRoot.walkTopDown().filter { it.isFile }.toList()
        val now = System.currentTimeMillis()
        val manifest =
          BackupManifest(
            exportedAtMillis = now,
            photoFileCount = photoFiles.size,
          )

        val outStream =
          context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("Cannot open destination file")

        ZipOutputStream(BufferedOutputStream(outStream)).use { zip ->
          zip.putNextEntry(ZipEntry("manifest.json"))
          zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
          zip.closeEntry()

          zip.putNextEntry(ZipEntry("settings.json"))
          zip.write(json.encodeToString(settings).toByteArray(Charsets.UTF_8))
          zip.closeEntry()

          if (dbFile.exists()) {
            zip.putNextEntry(ZipEntry("database/${TapakDatabase.DATABASE_NAME}"))
            FileInputStream(dbFile).use { it.copyTo(zip) }
            zip.closeEntry()
          }

          val rootPath = progressRoot.canonicalPath
          for (file in photoFiles) {
            val relPath =
              file.canonicalPath
                .removePrefix(rootPath)
                .trimStart(File.separatorChar)
                .replace(File.separatorChar, '/')
            zip.putNextEntry(ZipEntry("habit_progress/$relPath"))
            FileInputStream(file).use { it.copyTo(zip) }
            zip.closeEntry()
          }
        }

        settingsRepository.setLastBackupEpochMillis(now)
        manifest
      }
    }

  suspend fun exportRawDatabase(destinationUri: Uri): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        val db = TapakDatabase.getInstance(context)
        db.checkpointWal()
        val dbFile = context.getDatabasePath(TapakDatabase.DATABASE_NAME)
        if (!dbFile.exists()) throw IllegalStateException("Database file not initialized")

        val outStream =
          context.contentResolver.openOutputStream(destinationUri)
            ?: throw IllegalStateException("Cannot open destination file")
        outStream.use { out -> FileInputStream(dbFile).use { it.copyTo(out) } }
        Unit
      }
    }

  suspend fun restoreFullBackupZip(sourceUri: Uri): Result<BackupManifest> =
    withContext(Dispatchers.IO) {
      runCatching {
        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}")
        if (stagingDir.exists()) stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        try {
          val input =
            context.contentResolver.openInputStream(sourceUri)
              ?: throw IllegalStateException("Cannot read selected backup file")

          val stagingCanonical = stagingDir.canonicalPath
          ZipInputStream(BufferedInputStream(input)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
              if (!entry.isDirectory) {
                val targetFile = File(stagingDir, entry.name)
                if (!targetFile.canonicalPath.startsWith(stagingCanonical + File.separator)) {
                  throw SecurityException("Invalid zip entry path: ${entry.name}")
                }
                targetFile.parentFile?.mkdirs()
                FileOutputStream(targetFile).use { out -> zip.copyTo(out) }
              }
              zip.closeEntry()
              entry = zip.nextEntry
            }
          }

          val manifestFile = File(stagingDir, "manifest.json")
          if (!manifestFile.exists()) {
            throw IllegalStateException("Invalid backup archive: missing manifest.json")
          }
          val manifest = json.decodeFromString<BackupManifest>(manifestFile.readText())

          val stagedTapakDb = File(stagingDir, "database/${TapakDatabase.DATABASE_NAME}")
          val stagedLegacyDb = File(stagingDir, "database/${TapakDatabase.LEGACY_DATABASE_NAME}")
          val stagedDb =
            when {
              stagedTapakDb.exists() -> stagedTapakDb
              stagedLegacyDb.exists() -> stagedLegacyDb
              else -> throw IllegalStateException("Invalid backup archive: missing database")
            }

          TapakDatabase.closeInstance()
          val destDb = context.getDatabasePath(TapakDatabase.DATABASE_NAME)
          destDb.parentFile?.mkdirs()
          File(destDb.absolutePath + "-wal").delete()
          File(destDb.absolutePath + "-shm").delete()
          stagedDb.copyTo(destDb, overwrite = true)

          val destPhotos = storageManager.rootProgressDir()
          destPhotos.deleteRecursively()
          destPhotos.mkdirs()
          val stagedPhotos = File(stagingDir, "habit_progress")
          if (stagedPhotos.exists()) {
            stagedPhotos.copyRecursively(destPhotos, overwrite = true)
          }

          val settingsFile = File(stagingDir, "settings.json")
          if (settingsFile.exists()) {
            val restoredSettings = json.decodeFromString<AppSettings>(settingsFile.readText())
            settingsRepository.applyFullSettings(restoredSettings)
          }

          TapakDatabase.getInstance(context)
          manifest
        } finally {
          stagingDir.deleteRecursively()
        }
      }
    }
}
