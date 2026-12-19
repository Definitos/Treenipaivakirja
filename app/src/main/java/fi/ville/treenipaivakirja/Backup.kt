package fi.ville.treenipaivakirja

import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import fi.ville.treenipaivakirja.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

/**
 * Varmuuskopio: koko tietokanta + asetukset yhteen zip-tiedostoon, jonka käyttäjä
 * tallentaa haluamaansa paikkaan (Google Drive, Lataukset, sähköposti...).
 *
 * Zipin sisältö:
 *   backup.json            tunniste ja tietokantaversio
 *   treenit.db             Room-tietokanta (treenit, ohjelmat, ruokakirjaukset, omat ruoat)
 *   prefs/<nimi>.xml       SharedPreferences (yksikkö, ravintotavoitteet)
 *
 * Vanhemman version varmuuskopio toimii: Room ajaa migraatiot, kun tietokanta avataan.
 */
object Backup {
    private const val APP_ID = "treenipaivakirja"
    private const val DB_NAME = "treenit.db"
    private val PREFS = listOf("settings", "nutrition")

    sealed interface Result {
        data object Ok : Result
        data class Error(val reason: Reason) : Result
    }

    enum class Reason { NOT_A_BACKUP, NEWER_VERSION, CORRUPT, IO }

    suspend fun export(context: Context, target: Uri): Result = withContext(Dispatchers.IO) {
        runCatching {
            val db = AppDatabase.get(context)
            // Siirrä WAL-loki päätiedostoon, jotta kopio on täydellinen
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
            val version = db.openHelper.readableDatabase.version

            context.contentResolver.openOutputStream(target, "wt")!!.use { out ->
                ZipOutputStream(out).use { zip ->
                    zip.putNextEntry(ZipEntry("backup.json"))
                    zip.write(
                        JSONObject()
                            .put("app", APP_ID)
                            .put("dbVersion", version)
                            .put("created", System.currentTimeMillis())
                            .toString().toByteArray()
                    )
                    zip.closeEntry()

                    zip.putNextEntry(ZipEntry(DB_NAME))
                    context.getDatabasePath(DB_NAME).inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()

                    PREFS.forEach { name ->
                        val f = prefsFile(context, name)
                        if (f.exists()) {
                            zip.putNextEntry(ZipEntry("prefs/$name.xml"))
                            f.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            }
            Result.Ok
        }.getOrElse { Result.Error(Reason.IO) }
    }

    /**
     * Tarkistaa varmuuskopion ja korvaa nykyiset tiedot sillä. Onnistuessa sovellus
     * käynnistetään uudelleen (ei palaa), jotta tietokanta ja asetukset luetaan alusta.
     */
    suspend fun restore(context: Context, source: Uri): Result = withContext(Dispatchers.IO) {
        val work = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        try {
            var meta: JSONObject? = null
            val prefs = mutableMapOf<String, ByteArray>()
            val dbTmp = File(work, DB_NAME)

            val opened = context.contentResolver.openInputStream(source)
                ?: return@withContext Result.Error(Reason.IO)
            opened.use { input ->
                ZipInputStream(input).use { zip ->
                    while (true) {
                        val e = zip.nextEntry ?: break
                        when {
                            e.name == "backup.json" -> meta = runCatching { JSONObject(zip.readBytes().decodeToString()) }.getOrNull()
                            e.name == DB_NAME -> dbTmp.outputStream().use { zip.copyTo(it) }
                            e.name.startsWith("prefs/") && e.name.endsWith(".xml") -> {
                                val name = e.name.removePrefix("prefs/").removeSuffix(".xml")
                                if (name in PREFS) prefs[name] = zip.readBytes()
                            }
                        }
                    }
                }
            }

            if (meta?.optString("app") != APP_ID || !dbTmp.exists()) return@withContext Result.Error(Reason.NOT_A_BACKUP)

            // Varmista että tietokanta aukeaa ja ei ole uudemmasta sovellusversiosta
            val check = runCatching {
                SQLiteDatabase.openDatabase(dbTmp.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    val ok = db.rawQuery("PRAGMA quick_check", null).use { it.moveToFirst() && it.getString(0) == "ok" }
                    db.version to ok
                }
            }.getOrNull() ?: return@withContext Result.Error(Reason.CORRUPT)
            val (version, ok) = check
            if (!ok) return@withContext Result.Error(Reason.CORRUPT)
            if (version > AppDatabase.VERSION) return@withContext Result.Error(Reason.NEWER_VERSION)

            // Korvaa tiedot
            AppDatabase.close()
            val dbFile = context.getDatabasePath(DB_NAME)
            listOf("", "-wal", "-shm", "-journal").forEach { File(dbFile.path + it).delete() }
            dbTmp.copyTo(dbFile, overwrite = true)
            prefs.forEach { (name, bytes) -> prefsFile(context, name).writeBytes(bytes) }

            restartApp(context)
            Result.Ok
        } catch (e: Exception) {
            Result.Error(Reason.IO)
        } finally {
            work.deleteRecursively()
        }
    }

    private fun prefsFile(context: Context, name: String) =
        File(File(context.applicationInfo.dataDir, "shared_prefs"), "$name.xml")

    private fun restartApp(context: Context) {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        context.startActivity(Intent.makeRestartActivityTask(intent.component))
        exitProcess(0)
    }
}
