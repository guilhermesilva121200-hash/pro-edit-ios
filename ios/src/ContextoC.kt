@file:Suppress("unused", "UNUSED_PARAMETER")
package android.database
class Cursor(private val c: Array<String>, private val nome: String, private val tam: Long) : AutoCloseable { fun moveToFirst() = true
            fun moveToNext() = false
            val count get() = 1; fun getColumnIndex(n: String) = c.indexOf(n)
            fun getString(i: Int): String? = if (c[i] == "_size") tam.toString() else nome
            fun getLong(i: Int) = if (c[i] == "_size") tam else 0L
            fun isNull(i: Int) = false
            override fun close() {} }
