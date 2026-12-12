package africa.fundaza.customer.data.local

import africa.fundaza.customer.data.remote.dto.CorridorDto
import africa.fundaza.customer.data.remote.dto.CorridorMethodsDto
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.io.writeString
import kotlinx.serialization.json.Json

/** One pull of the routes we serve, as the server sent them. */
@Serializable
data class CorridorSnapshot(
    @SerialName("fetched_at_ms") val fetchedAtMs: Long,
    val corridors: List<CorridorDto>,
    /** Payment and delivery methods, by corridor id. */
    val methods: Map<Long, CorridorMethodsDto> = emptyMap(),
)

/** Where the last [CorridorSnapshot] survives app restarts. */
interface CorridorStore {
    suspend fun read(): CorridorSnapshot?
    suspend fun write(snapshot: CorridorSnapshot)
    suspend fun clear()
}

/**
 * A JSON file in the app's private storage, written beside the old one and
 * moved over it, so a crash never leaves half a file. [path] comes from the
 * platform (the app's files directory on Android, Application Support on iOS).
 */
class FileCorridorStore(
    private val path: Path,
    private val json: Json,
) : CorridorStore {

    private val fs = SystemFileSystem
    private val temp = Path("$path.tmp")

    override suspend fun read(): CorridorSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val text = fs.source(path).buffered().use { it.readString() }
            json.decodeFromString(CorridorSnapshot.serializer(), text)
        }.getOrNull() // missing, or written by an older app version: just fetch again
    }

    override suspend fun write(snapshot: CorridorSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            path.parent?.let { fs.createDirectories(it) }
            fs.sink(temp).buffered().use { it.writeString(json.encodeToString(CorridorSnapshot.serializer(), snapshot)) }
            fs.atomicMove(temp, path)
        }
        Unit
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching { fs.delete(path, mustExist = false) }
        Unit
    }
}
