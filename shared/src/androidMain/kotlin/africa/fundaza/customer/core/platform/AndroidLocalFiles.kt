package africa.fundaza.customer.core.platform

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads what the system file picker handed back: a `content://` URI. */
class AndroidLocalFiles(private val context: Context) : LocalFiles {

    override suspend fun describe(uri: String): FileInfo? = withContext(Dispatchers.IO) {
        val parsed = Uri.parse(uri)
        val resolver = context.contentResolver
        val (name, size) = resolver.query(parsed, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) to (if (c.isNull(1)) -1L else c.getLong(1)) else null }
            ?: (null to -1L)
        FileInfo(name, size, resolver.getType(parsed))
    }

    override suspend fun read(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.openInputStream(Uri.parse(uri))?.use { it.readBytes() } }.getOrNull()
    }
}
