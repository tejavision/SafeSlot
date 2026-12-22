package com.safeslot.app.data

import android.content.Context
import android.util.Base64
import com.safeslot.app.model.SavedEntry
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Keeps every saved slot safely locked on the phone using your app password.
 * No technical setup or jargon needed by the user.
 */
class SlotStore(context: Context) {

    private val prefs = context.getSharedPreferences("safeslot_prefs", Context.MODE_PRIVATE)
    private val dataFile = File(context.filesDir, "safeslot_data.bin")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val random = SecureRandom()

    fun hasPassword(): Boolean = prefs.getString(KEY_SALT, null) != null && dataFile.exists()

    fun setupAndSave(password: String, entries: List<SavedEntry>) {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .apply()
        save(password, entries)
    }

    fun save(password: String, entries: List<SavedEntry>) {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val encrypted = encryptBytes(json.encodeToString(entries).toByteArray(Charsets.UTF_8), password, salt)
        val tmp = File(dataFile.parentFile, "safeslot_data.tmp")
        tmp.writeBytes(encrypted)
        if (dataFile.exists()) dataFile.delete()
        tmp.renameTo(dataFile)
    }

    fun load(password: String): List<SavedEntry>? {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return null
        if (!dataFile.exists()) return emptyList()
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        return try {
            val plain = decryptBytes(dataFile.readBytes(), password, salt)
            json.decodeFromString<List<SavedEntry>>(plain.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    fun exportBackup(entries: List<SavedEntry>, backupPassword: String): ByteArray {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val payload = encryptBytes(json.encodeToString(entries).toByteArray(Charsets.UTF_8), backupPassword, salt)
        return byteArrayOf(0x53, 0x53, 0x01) + salt + payload
    }

    fun importBackup(bytes: ByteArray, backupPassword: String): List<SavedEntry>? {
        if (bytes.size < 32 || bytes[0] != 0x53.toByte() || bytes[1] != 0x53.toByte()) return null
        val salt = bytes.copyOfRange(3, 19)
        val payload = bytes.copyOfRange(19, bytes.size)
        return try {
            val plain = decryptBytes(payload, backupPassword, salt)
            json.decodeFromString<List<SavedEntry>>(plain.toString(Charsets.UTF_8))
        } catch (_: Exception) {
            null
        }
    }

    fun clearAll() {
        prefs.edit().clear().apply()
        if (dataFile.exists()) dataFile.delete()
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(bytes, "AES")
    }

    private fun encryptBytes(data: ByteArray, password: String, salt: ByteArray): ByteArray {
        val key = deriveKey(password, salt)
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ct = cipher.doFinal(data)
        return iv + ct
    }

    private fun decryptBytes(blob: ByteArray, password: String, salt: ByteArray): ByteArray {
        val key = deriveKey(password, salt)
        val iv = blob.copyOfRange(0, 12)
        val ct = blob.copyOfRange(12, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ct)
    }

    companion object {
        private const val KEY_SALT = "lock_salt"
    }
}
