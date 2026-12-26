@file:Suppress("unused", "UNUSED_PARAMETER")
package android.provider
import android.net.Uri
class OpenableColumns { companion object { const val DISPLAY_NAME = "_display_name"; const val SIZE = "_size" } }
object MediaStore { object Files { fun getContentUri(v: String): Uri = Uri.parse("content://baixados") }; object Video { object Media { val EXTERNAL_CONTENT_URI: Uri = Uri.parse("content://video") } } }
