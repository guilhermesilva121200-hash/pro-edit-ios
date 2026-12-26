@file:OptIn(ExperimentalForeignApi::class)
package java.security
import kotlinx.cinterop.*
import platform.CoreCrypto.*
class MessageDigest private constructor() { private val c = nativeHeap.alloc<CC_SHA1_CTX>().also { CC_SHA1_Init(it.ptr) }
    fun update(b: ByteArray, de: Int = 0, n: Int = b.size) { if (n > 0) b.usePinned { CC_SHA1_Update(c.ptr, it.addressOf(de), n.toUInt()) } }
    fun digest(): ByteArray { val o = UByteArray(20); o.usePinned { CC_SHA1_Final(it.addressOf(0), c.ptr) }; return o.asByteArray() }
    fun digest(b: ByteArray): ByteArray { update(b); return digest() }
    companion object { fun getInstance(n: String): MessageDigest { require(n == "SHA-1") { n }; return MessageDigest() } } }
