@file:OptIn(ExperimentalForeignApi::class)
@file:Suppress("unused", "UNUSED_PARAMETER", "FunctionName")
package android.content

import android.net.Uri
import java.io.*
import java.lang.*
import kotlinx.cinterop.*
import platform.Foundation.*
import platform.UIKit.*
import br.proedit.ios.*

open class Context { open val applicationContext: Context get() = Um; val filesDir: File get() = Pastas.dados; val cacheDir: File get() = Pastas.tmp; val assets = android.content.res.AssetManager; val resources get() = android.content.res.Resources; val contentResolver get() = ContentResolver; val packageName get() = "br.proedit"; val applicationInfo = android.content.pm.ApplicationInfo(); val packageManager = Any()
    fun getSharedPreferences(n: String, m: Int): SharedPreferences = SharedPreferences.de(n)
    fun getSystemService(n: String): Any = when (n) { POWER_SERVICE -> android.os.PowerManager; INPUT_METHOD_SERVICE -> android.view.inputmethod.InputMethodManager; CLIPBOARD_SERVICE -> ClipboardManager; VIBRATOR_SERVICE -> android.os.Vibrator; AUDIO_SERVICE -> android.media.AudioManager; else -> throw IllegalArgumentException(n) }
    fun getExternalFilesDir(t: String?): File? = Pastas.dados
            fun checkSelfPermission(p: String): Int = Permissoes.tem(p)
            fun getString(i: Int) = ""
    open fun startActivity(i: Intent) = br.proedit.ios.Fora.abre(i, 0)
            fun startService(i: Intent) {}
    companion object { val Um = Context(); const val POWER_SERVICE = "power"; const val INPUT_METHOD_SERVICE = "input"; const val CLIPBOARD_SERVICE = "clip"; const val NOTIFICATION_SERVICE = "not"; const val VIBRATOR_SERVICE = "vib"; const val AUDIO_SERVICE = "audio"; const val MODE_PRIVATE = 0 } }
class SharedPreferences private constructor(n: String) { private val u = NSUserDefaults.standardUserDefaults; private val pre = "$n."; internal fun k(s: String) = pre + s
    fun getInt(k: String, d: Int): Int = (u.objectForKey(k(k)) as? NSNumber)?.intValue ?: d
            fun getLong(k: String, d: Long): Long = (u.objectForKey(k(k)) as? NSNumber)?.longLongValue ?: d
            fun getFloat(k: String, d: Float): Float = (u.objectForKey(k(k)) as? NSNumber)?.floatValue ?: d
            fun getBoolean(k: String, d: Boolean): Boolean = (u.objectForKey(k(k)) as? NSNumber)?.boolValue ?: d
            fun getString(k: String, d: String?): String? = u.stringForKey(k(k)) ?: d
            fun contains(k: String) = u.objectForKey(k(k)) != null
    @Suppress("UNCHECKED_CAST") val all: Map<String, Any?> get() = (u.dictionaryRepresentation() as Map<String, Any?>).filterKeys { it.startsWith(pre) }.mapKeys { it.key.removePrefix(pre) }
    fun edit() = Editor()
    inner class Editor { fun putInt(k: String, v: Int): Editor { u.setInteger(v.toLong(), k(k)); return this }; fun putLong(k: String, v: Long): Editor { u.setInteger(v, k(k)); return this }; fun putFloat(k: String, v: Float): Editor { u.setFloat(v, k(k)); return this }; fun putBoolean(k: String, v: Boolean): Editor { u.setBool(v, k(k)); return this }; fun putString(k: String, v: String?): Editor { if (v == null) u.removeObjectForKey(k(k)) else u.setObject(v, k(k)); return this }; fun remove(k: String): Editor { u.removeObjectForKey(k(k)); return this }; fun clear(): Editor { for (x in all.keys) u.removeObjectForKey(k(x)); return this }; fun apply() {}; fun commit() = true }
    companion object { private val m = HashMap<String, SharedPreferences>(); fun de(n: String) = synchronized(this) { m.getOrPut(n) { SharedPreferences(n) } } } }
class ContentValues { internal val m = HashMap<String, Any?>(); fun put(k: String, v: String?) { m[k] = v }; fun put(k: String, v: Int) { m[k] = v }; fun put(k: String, v: Long) { m[k] = v }; fun clear() = m.clear() }
interface DialogInterface { fun interface OnClickListener { fun onClick(d: DialogInterface, i: Int) }; fun interface OnCancelListener { fun onCancel(d: DialogInterface) }; fun interface OnDismissListener { fun onDismiss(d: DialogInterface) }; fun dismiss() }
class ClipData(internal val us: List<Uri>, internal val texto: String? = null) { class Item(val uri: Uri); val itemCount get() = us.size; fun getItemAt(i: Int) = Item(us[i])
            companion object { fun newPlainText(a: CharSequence?, t: CharSequence) = ClipData(emptyList(), t.toString())
            fun newRawUri(a: CharSequence?, u: Uri) = ClipData(listOf(u)) } }
object ClipboardManager { fun setPrimaryClip(c: ClipData) { UIPasteboard.generalPasteboard.string = c.texto } }
class Intent(val action: String?) { constructor(c: Context, k: Any?) : this(null as String?); constructor(a: String, u: Uri?) : this(a) { data = u }; var data: Uri? = null; var type: String? = null; var clipData: ClipData? = null; internal val extras = HashMap<String, Any?>(); internal var dentro: Intent? = null
    fun addCategory(s: String) = this
            fun addFlags(f: Int) = this
            fun setType(t: String?): Intent { type = t; return this }; fun setDataAndType(u: Uri?, t: String?): Intent { data = u; type = t; return this }; fun setPackage(s: String?) = this
    fun putExtra(k: String, v: Boolean): Intent { extras[k] = v; return this }; fun putExtra(k: String, v: String?): Intent { extras[k] = v; return this }; fun putExtra(k: String, v: Uri?): Intent { extras[k] = v; return this }; fun putExtra(k: String, v: Array<out String>): Intent { extras[k] = v; return this }
    companion object { const val ACTION_SEND = "send"; const val ACTION_VIEW = "view"; const val ACTION_OPEN_DOCUMENT = "open"; const val ACTION_CREATE_DOCUMENT = "create"; const val ACTION_GET_CONTENT = "open"; const val CATEGORY_OPENABLE = "x"; const val CATEGORY_LAUNCHER = "l"; const val CATEGORY_APP_GALLERY = "g"; const val ACTION_MAIN = "main"; const val EXTRA_STREAM = "stream"; const val EXTRA_TEXT = "text"; const val EXTRA_TITLE = "title"; const val EXTRA_MIME_TYPES = "mimes"; const val EXTRA_ALLOW_MULTIPLE = "multi"; const val EXTRA_LOCAL_ONLY = "local"; const val FLAG_GRANT_READ_URI_PERMISSION = 1; const val FLAG_ACTIVITY_NEW_TASK = 2; const val FLAG_GRANT_PERSISTABLE_URI_PERMISSION = 64
        fun createChooser(i: Intent, t: CharSequence?): Intent = Intent("chooser").also { it.dentro = i } } }
/** content://meios/nome = vídeo ou foto trazido para o app; content://prontos/nome = vídeo exportado; content://baixados/nome = arquivo de projeto */
object ContentResolver { private val tipos = HashMap<String, ContentValues>()
    fun arquivo(u: Uri): File = u.arquivo ?: throw FileNotFoundException("Não achei $u")
    fun openInputStream(u: Uri): InputStream? = FileInputStream(arquivo(u))
            fun openOutputStream(u: Uri): OutputStream? = FileOutputStream(arquivo(u))
            fun openOutputStream(u: Uri, m: String): OutputStream? = openOutputStream(u)
    fun getType(u: Uri): String? = when (u.toString().substringAfterLast('.', "").lowercase()) { "mp4", "m4v" -> "video/mp4"; "mov", "qt" -> "video/quicktime"; "avi", "mkv", "3gp" -> "video/x"; "jpg", "jpeg" -> "image/jpeg"; "png" -> "image/png"; "heic", "heif", "webp", "gif", "tif", "tiff", "dng" -> "image/x"; "mp3", "m4a", "wav", "aac", "aif", "aiff", "caf", "flac" -> "audio/x"; else -> "application/octet-stream" }
    fun insert(onde: Uri, v: ContentValues): Uri? { val n = v.m["_display_name"] as? String ?: "arquivo"; val video = onde.toString().contains("video"); val d = if (video) Pastas.prontos else Pastas.baixados; d.mkdirs(); var f = File(d, n); var k = 1; while (f.exists()) f = File(d, n.substringBeforeLast('.') + " (${k++})." + n.substringAfterLast('.')); if (!f.createNewFile()) return null; val u = Uri.parse((if (video) "content://prontos/" else "content://baixados/") + Uri.encode(f.name)); tipos[u.toString()] = v; return u }
    fun update(u: Uri, v: ContentValues, a: String?, b: Array<String>?): Int { if ((v.m["is_pending"] as? Int) == 0 && u.toString().startsWith("content://prontos/")) Galeria.guarda(arquivo(u)); return 1 }
    fun delete(u: Uri, a: String?, b: Array<String>?): Int { arquivo(u).delete(); return 1 }
    fun takePersistableUriPermission(u: Uri, f: Int) {}
    fun query(u: Uri, c: Array<String>?, a: String?, b: Array<String>?, d: String?): android.database.Cursor? { val f = u.arquivo ?: return null; if (!f.exists()) return null; return android.database.Cursor(c ?: arrayOf("_display_name", "_size"), Pastas.nomeDe(f), f.length()) } }
