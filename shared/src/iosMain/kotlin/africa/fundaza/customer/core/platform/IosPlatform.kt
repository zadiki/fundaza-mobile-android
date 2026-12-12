package africa.fundaza.customer.core.platform

import africa.fundaza.customer.core.location.CountryLocator
import africa.fundaza.customer.core.push.PushTokenSource
import africa.fundaza.customer.core.security.RevocationStore
import africa.fundaza.customer.core.security.StoredToken
import africa.fundaza.customer.core.security.TokenStore
import com.liftric.kvault.KVault
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSLocale
import platform.Foundation.NSURL
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIDevice
import platform.UniformTypeIdentifiers.UTType
import platform.posix.memcpy
import kotlin.time.Instant

/**
 * The session token lives in the iOS Keychain (this device only, after first
 * unlock), never in UserDefaults: the API says to keep it in the platform keystore.
 */
class KeychainTokenStore(private val vault: KVault) : TokenStore {
    override suspend fun load(): StoredToken? {
        val token = vault.string(TOKEN) ?: return null
        val expiresAt = vault.string(EXPIRES_AT)?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return StoredToken(token, expiresAt)
    }

    override suspend fun save(token: StoredToken) {
        vault.set(TOKEN, token.token)
        if (token.expiresAt != null) vault.set(EXPIRES_AT, token.expiresAt.toString()) else vault.deleteObject(EXPIRES_AT)
    }

    override suspend fun clear() {
        vault.deleteObject(TOKEN)
        vault.deleteObject(EXPIRES_AT)
    }

    private companion object {
        const val TOKEN = "session_token"
        const val EXPIRES_AT = "session_expires_at"
    }
}

/** Tokens waiting to be revoked, also in the Keychain: each still opens the account until revoked. */
class KeychainRevocationStore(private val vault: KVault, private val json: Json) : RevocationStore {
    private val serializer = ListSerializer(String.serializer())

    override suspend fun add(token: String) = save(all() + token)

    override suspend fun all(): List<String> =
        vault.string(PENDING)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }.orEmpty()

    override suspend fun remove(token: String) = save(all() - token)

    private fun save(tokens: List<String>) {
        if (tokens.isEmpty()) vault.deleteObject(PENDING) else vault.set(PENDING, json.encodeToString(serializer, tokens.distinct()))
    }

    private companion object {
        const val PENDING = "pending_revocations"
    }
}

/** Reads a file the document picker copied into the sandbox (a file:// URL). */
class IosLocalFiles : LocalFiles {
    override suspend fun describe(uri: String): FileInfo? {
        val url = NSURL.URLWithString(uri) ?: return null
        val path = url.path ?: return null
        val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, null) ?: return null
        val size = (attributes[NSFileSize] as? Number)?.toLong() ?: -1L
        val mime = url.pathExtension?.let { UTType.typeWithFilenameExtension(it)?.preferredMIMEType }
        return FileInfo(url.lastPathComponent, size, mime)
    }

    override suspend fun read(uri: String): ByteArray? {
        val url = NSURL.URLWithString(uri) ?: return null
        val data = NSData.dataWithContentsOfURL(url) ?: return null
        return data.toByteArray()
    }
}

private fun NSData.toByteArray(): ByteArray {
    val size = length.toInt()
    val bytes = ByteArray(size)
    if (size > 0) bytes.usePinned { memcpy(it.addressOf(0), this.bytes, length) }
    return bytes
}

class IosDeviceInfo : DeviceInfo {
    /** "iPhone", "iPad": iOS doesn't give apps the owner's device name without an entitlement. */
    override val name: String = UIDevice.currentDevice.model
    override val platform: String = "IOS"
}

/** The region in the phone's settings: where most people live and send from. */
class RegionCountryLocator : CountryLocator {
    override suspend fun currentCountry(): String? =
        NSLocale.currentLocale.countryCode?.uppercase()?.takeIf { it.length == 2 }
}

/** Push tokens come from the Swift side (Firebase Messaging on top of APNs). */
interface IosPushTokenProvider {
    /** Calls [completion] with the current FCM token, or null when push isn't set up. */
    fun currentToken(completion: (String?) -> Unit)
}

class SwiftPushTokenSource(private val provider: IosPushTokenProvider?) : PushTokenSource {
    override suspend fun token(): String? {
        val provider = provider ?: return null
        return kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            provider.currentToken { token -> if (cont.isActive) cont.resumeWith(Result.success(token)) }
        }
    }
}
