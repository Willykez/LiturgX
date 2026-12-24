package com.willykez.liturgx.data.bible

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File

/**
 * Manages the optional Bible SQLite database (`bible_swahili.sqlite`), either bundled in
 * `assets/database/bible_swahili.sqlite` or imported at runtime by the user via Android's
 * zero-permission Storage Access Framework (`OpenDocument`).
 */
object BibleDatabaseHelper {
    private const val ASSET_PATH = "database/bible_swahili.sqlite"
    private const val DB_NAME = "bible_swahili.sqlite"
    private const val PREFS_NAME = "liturgx_db_meta"
    private const val KEY_VERSION = "bible_db_version"
    private const val KEY_IMPORTED = "bible_db_imported"

    const val DB_VERSION = 1

    @Volatile
    private var database: SQLiteDatabase? = null

    @Volatile
    private var assetAvailable: Boolean? = null

    fun isAvailable(context: Context): Boolean {
        assetAvailable?.let { return it }
        val app = context.applicationContext
        val dest = File(app.getDatabasePath(DB_NAME).path)
        val exists = (dest.exists() && dest.length() > 0L) || try {
            app.assets.open(ASSET_PATH).use { true }
        } catch (_: java.io.IOException) {
            false
        }
        assetAvailable = exists
        return exists
    }

    fun isImported(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dest = File(context.applicationContext.getDatabasePath(DB_NAME).path)
        return prefs.getBoolean(KEY_IMPORTED, false) && dest.exists()
    }

    fun getDatabase(context: Context): SQLiteDatabase? {
        database?.let { if (it.isOpen) return it }
        synchronized(this) {
            database?.let { if (it.isOpen) return it }
            val app = context.applicationContext
            val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dest = File(app.getDatabasePath(DB_NAME).path)
            val installedVersion = prefs.getInt(KEY_VERSION, -1)
            val userImported = prefs.getBoolean(KEY_IMPORTED, false)

            if (!userImported && (!dest.exists() || installedVersion != DB_VERSION)) {
                dest.parentFile?.mkdirs()
                val openedAsset = try {
                    app.assets.open(ASSET_PATH)
                } catch (_: java.io.IOException) {
                    return null
                }
                if (dest.exists()) dest.delete()
                openedAsset.use { input ->
                    dest.outputStream().use { output -> input.copyTo(output) }
                }
                prefs.edit().putInt(KEY_VERSION, DB_VERSION).apply()
            }

            if (!dest.exists() || dest.length() == 0L) return null
            return try {
                val opened = SQLiteDatabase.openDatabase(dest.path, null, SQLiteDatabase.OPEN_READONLY)
                database = opened
                assetAvailable = true
                opened
            } catch (_: Exception) {
                null
            }
        }
    }

    /**
     * Copies a user-selected `.sqlite`/`.db` document into app storage, verifies it contains the
     * expected `chapters` and `texts` tables with at least one book, and activates it live.
     */
    fun importFromUri(context: Context, uri: Uri): Boolean {
        val app = context.applicationContext
        val tempFile = File(app.cacheDir, "bible_import_tmp.sqlite")
        return try {
            val input = app.contentResolver.openInputStream(uri) ?: return false
            input.use { stream ->
                tempFile.outputStream().use { out -> stream.copyTo(out) }
            }
            if (!isValidBibleSchema(tempFile)) {
                tempFile.delete()
                return false
            }

            synchronized(this) {
                runCatching { database?.close() }
                database = null
                val dest = File(app.getDatabasePath(DB_NAME).path)
                dest.parentFile?.mkdirs()
                if (dest.exists()) dest.delete()
                tempFile.copyTo(dest, overwrite = true)
                tempFile.delete()
                app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                    .putInt(KEY_VERSION, DB_VERSION)
                    .putBoolean(KEY_IMPORTED, true)
                    .apply()
                assetAvailable = true
            }
            true
        } catch (_: Exception) {
            tempFile.delete()
            false
        }
    }

    fun removeImported(context: Context) {
        val app = context.applicationContext
        synchronized(this) {
            runCatching { database?.close() }
            database = null
            val dest = File(app.getDatabasePath(DB_NAME).path)
            if (dest.exists()) dest.delete()
            app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_IMPORTED, false)
                .putInt(KEY_VERSION, -1)
                .apply()
            assetAvailable = null
        }
    }

    private fun isValidBibleSchema(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        return try {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val tables = mutableSetOf<String>()
                db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                    while (c.moveToNext()) tables += c.getString(0).lowercase()
                }
                if ("chapters" !in tables || "texts" !in tables) return false
                db.rawQuery("SELECT COUNT(*) FROM chapters", null).use { c ->
                    c.moveToFirst() && c.getInt(0) > 0
                }
            }
        } catch (_: Exception) {
            false
        }
    }
}
