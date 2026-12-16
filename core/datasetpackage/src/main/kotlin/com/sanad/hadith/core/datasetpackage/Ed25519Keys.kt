package com.sanad.hadith.core.datasetpackage

import org.bouncycastle.math.ec.rfc8032.Ed25519
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Ed25519 (RFC 8032) keys and signatures, using BouncyCastle's low-level implementation so that
 * it works on every Android version (the platform offers Ed25519 only from Android 13).
 *
 * Keys are raw 32-byte values. The PRIVATE key never belongs in the app or in the repository:
 * the owner keeps it offline and uses it only with tools/dataset-builder to sign packages.
 */
object Ed25519Keys {
    const val KEY_SIZE = 32
    const val SIGNATURE_SIZE = 64

    fun newPrivateKey(random: SecureRandom = SecureRandom()): ByteArray = ByteArray(KEY_SIZE).also(random::nextBytes)

    fun publicKeyOf(privateKey: ByteArray): ByteArray {
        require(privateKey.size == KEY_SIZE) { "private key must be $KEY_SIZE bytes" }
        return ByteArray(KEY_SIZE).also { Ed25519.generatePublicKey(privateKey, 0, it, 0) }
    }

    fun sign(privateKey: ByteArray, message: ByteArray): ByteArray {
        require(privateKey.size == KEY_SIZE) { "private key must be $KEY_SIZE bytes" }
        return ByteArray(SIGNATURE_SIZE).also { Ed25519.sign(privateKey, 0, message, 0, message.size, it, 0) }
    }

    /** False for any malformed key or signature; never throws. */
    fun verify(publicKey: ByteArray, message: ByteArray, signature: ByteArray): Boolean {
        if (publicKey.size != KEY_SIZE || signature.size != SIGNATURE_SIZE) return false
        return try {
            Ed25519.verify(signature, 0, publicKey, 0, message, 0, message.size)
        } catch (e: RuntimeException) {
            false
        }
    }

    /** Short public name of a key: the first 16 hex characters of SHA-256(public key). */
    fun keyId(publicKey: ByteArray): String = Hex.encode(MessageDigest.getInstance("SHA-256").digest(publicKey)).take(16)
}

/** A public key the app trusts to sign datasets. Its id is derived from the key itself. */
class TrustedKey(val publicKey: ByteArray, val label: String = "") {
    init { require(publicKey.size == Ed25519Keys.KEY_SIZE) { "public key must be ${Ed25519Keys.KEY_SIZE} bytes" } }
    val id: String = Ed25519Keys.keyId(publicKey)

    companion object {
        fun fromHex(hex: String, label: String = "") = TrustedKey(Hex.decode(hex), label)
    }
}

object Hex {
    fun encode(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    fun decode(hex: String): ByteArray {
        val h = hex.trim().lowercase()
        require(h.length % 2 == 0 && h.all { it in '0'..'9' || it in 'a'..'f' }) { "not a hex value" }
        return ByteArray(h.length / 2) { h.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }
}
