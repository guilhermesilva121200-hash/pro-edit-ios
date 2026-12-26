@file:Suppress("unused", "UNUSED_PARAMETER")
package android.annotation
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.EXPRESSION, AnnotationTarget.LOCAL_VARIABLE, AnnotationTarget.CONSTRUCTOR, AnnotationTarget.FILE) @Retention(AnnotationRetention.SOURCE) annotation class SuppressLint(vararg val v: String)
