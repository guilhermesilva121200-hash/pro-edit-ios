@file:Suppress("unused", "UNUSED_PARAMETER")
package android.view.inputmethod
import android.view.View
object InputMethodManager { const val SHOW_IMPLICIT = 1; const val HIDE_NOT_ALWAYS = 2; fun showSoftInput(v: View, f: Int): Boolean = v.requestFocus()
            fun hideSoftInputFromWindow(t: Any?, f: Int): Boolean { br.proedit.ios.Tela.escondeTeclado(); return true } }
class EditorInfo { companion object { const val IME_ACTION_DONE = 6; const val IME_ACTION_SEARCH = 3 } }
