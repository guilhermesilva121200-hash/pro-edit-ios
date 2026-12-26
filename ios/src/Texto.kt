@file:Suppress("unused", "UNUSED_PARAMETER")
package android.text
interface Editable : CharSequence { fun append(s: CharSequence): Editable; fun clear(); fun replace(a: Int, b: Int, s: CharSequence): Editable }
interface Spanned : CharSequence { companion object { const val SPAN_EXCLUSIVE_EXCLUSIVE = 33; const val SPAN_INCLUSIVE_EXCLUSIVE = 17 } }
interface Spannable : Spanned { fun setSpan(x: Any, a: Int, b: Int, f: Int); fun removeSpan(x: Any); companion object { const val SPAN_EXCLUSIVE_EXCLUSIVE = 33; const val SPAN_INCLUSIVE_EXCLUSIVE = 17 } }
open class SpannableStringBuilder(s: CharSequence = "") : Spannable, Editable { internal class S(val x: Any, val a: Int, val b: Int); private val t = StringBuilder(s); internal val ss = ArrayList<S>(); internal var aoMudar: (() -> Unit)? = null; init { if (s is SpannableStringBuilder) ss += s.ss }
    override val length get() = t.length; override fun get(index: Int) = t[index]
            override fun subSequence(startIndex: Int, endIndex: Int): CharSequence = t.substring(startIndex, endIndex)
            override fun toString() = t.toString()
            override fun append(s: CharSequence): SpannableStringBuilder { t.append(s); return this }; fun append(c: Char): SpannableStringBuilder { t.append(c); return this }; override fun clear() { t.clear(); ss.clear() }; override fun replace(a: Int, b: Int, s: CharSequence): SpannableStringBuilder { val r = t.toString().replaceRange(a, b, s); t.clear(); t.append(r); return this }
    override fun setSpan(x: Any, a: Int, b: Int, f: Int) { ss.removeAll { it.x === x }; ss += S(x, a, b); aoMudar?.invoke() }; override fun removeSpan(x: Any) { if (ss.removeAll { it.x === x }) aoMudar?.invoke() } }
class SpannableString(s: CharSequence) : SpannableStringBuilder(s)
interface TextWatcher { fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int); fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int); fun afterTextChanged(s: Editable?) }
object TextUtils { enum class TruncateAt { START, MIDDLE, END, MARQUEE }; fun isEmpty(s: CharSequence?) = s == null || s.isEmpty() }
class InputType { companion object { const val TYPE_CLASS_TEXT = 1; const val TYPE_CLASS_NUMBER = 2; const val TYPE_TEXT_FLAG_MULTI_LINE = 0x20000; const val TYPE_TEXT_FLAG_CAP_SENTENCES = 0x4000; const val TYPE_TEXT_FLAG_NO_SUGGESTIONS = 0x80000 } }
class InputFilter { class LengthFilter(val n: Int) }
