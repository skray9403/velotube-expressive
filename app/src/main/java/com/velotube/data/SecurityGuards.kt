package com.velotube.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SecurityGuards {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "velotube_auth_aes_gcm_v1"
    private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val ENCRYPTED_PREFIX = "v1:"

    private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")
    private val CHANNEL_ID_REGEX = Regex("^UC[A-Za-z0-9_-]{22}$")
    private val SAFE_TOKEN_REGEX = Regex("^[A-Za-z0-9_\\-+/=%.~]{1,2048}$")

    private val SIGN_IN_ALLOWED_DOMAINS = listOf(
        "youtube.com",
        "google.com",
        "gstatic.com",
        "googleapis.com",
        "googleusercontent.com",
        "googlevideo.com",
        "ytimg.com",
        "ggpht.com"
    )

    private val MEDIA_ALLOWED_DOMAINS = listOf(
        "youtube.com",
        "googlevideo.com",
        "ytimg.com",
        "ggpht.com",
        "googleusercontent.com",
        "dearrow-thumb.ajay.app"
    )

    fun isValidVideoId(id: String?): Boolean = !id.isNullOrBlank() && VIDEO_ID_REGEX.matches(id)

    fun isValidChannelId(id: String?): Boolean = !id.isNullOrBlank() && CHANNEL_ID_REGEX.matches(id)

    fun isSafeToken(token: String?): Boolean = !token.isNullOrBlank() && SAFE_TOKEN_REGEX.matches(token)

    fun isTrustedYouTubeHttpsUrl(rawUrl: String?): Boolean {
        val url = rawUrl?.toHttpUrlOrNull() ?: return false
        if (!url.isHttps) return false
        return matchesDomain(url.host, "youtube.com")
    }

    fun isTrustedSignInHttpsUrl(rawUrl: String?): Boolean {
        val url = rawUrl?.toHttpUrlOrNull() ?: return false
        if (!url.isHttps) return false
        return SIGN_IN_ALLOWED_DOMAINS.any { matchesDomain(url.host, it) }
    }

    fun isTrustedMediaOrCaptionHttpsUrl(rawUrl: String?): Boolean {
        val url = rawUrl?.toHttpUrlOrNull() ?: return false
        if (!url.isHttps) return false
        return MEDIA_ALLOWED_DOMAINS.any { matchesDomain(url.host, it) }
    }

    fun matchesDomain(host: String, domain: String): Boolean {
        val h = host.lowercase()
        val d = domain.lowercase()
        return h == d || h.endsWith(".$d")
    }

    fun sha256HexPrefix(input: String, length: Int = 4): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.substring(0, length.coerceIn(1, sb.length))
    }

    fun readBoundedText(inputStream: InputStream, maxBytes: Int = 4 * 1024 * 1024): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = inputStream.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Response exceeded $maxBytes bytes limit")
            }
            out.write(buf, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun encryptSecret(plainText: String): String? {
        return runCatching {
            val key = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(iv.size + encrypted.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
            ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decryptSecret(stored: String): Pair<String?, Boolean> {
        if (!stored.startsWith(ENCRYPTED_PREFIX)) {
            // Legacy plaintext value; caller should migrate to encrypted storage
            return stored to true
        }
        val decrypted = runCatching {
            val combined = Base64.decode(stored.removePrefix(ENCRYPTED_PREFIX), Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return@runCatching null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val cipherBytes = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val key = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
        return decrypted to false
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}
