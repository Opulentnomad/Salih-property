package com.saudinomad.towercontrol.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import com.saudinomad.towercontrol.engine.SaveCodec
import com.saudinomad.towercontrol.engine.SaveData
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.io.InputStream
import java.io.OutputStream

/** Local-only persistence of [SaveData]. */
interface SaveStore {
    val data: Flow<SaveData>
    suspend fun update(transform: (SaveData) -> SaveData)
}

/** Serializer that migrates old save versions on read (see [SaveCodec.migrate]). */
object SaveSerializer : Serializer<SaveData> {
    override val defaultValue: SaveData = SaveData()

    override suspend fun readFrom(input: InputStream): SaveData {
        val text = input.readBytes().decodeToString()
        return try {
            SaveCodec.decode(text)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("Unreadable save file", e)
        }
    }

    override suspend fun writeTo(t: SaveData, output: OutputStream) {
        output.write(SaveCodec.encode(t).encodeToByteArray())
    }
}

class DataStoreSaveStore private constructor(context: Context) : SaveStore {
    private val store: DataStore<SaveData> = DataStoreFactory.create(
        serializer = SaveSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { SaveData() },
        produceFile = { context.dataStoreFile("tower_control_save.json") },
    )

    override val data: Flow<SaveData> = store.data

    override suspend fun update(transform: (SaveData) -> SaveData) {
        store.updateData { transform(it) }
    }

    companion object {
        @Volatile
        private var instance: DataStoreSaveStore? = null

        fun get(context: Context): DataStoreSaveStore =
            instance ?: synchronized(this) {
                instance ?: DataStoreSaveStore(context.applicationContext).also { instance = it }
            }
    }
}

/** In-memory store for UI tests and previews. */
class InMemorySaveStore(initial: SaveData = SaveData()) : SaveStore {
    private val state = MutableStateFlow(initial)
    override val data: Flow<SaveData> = state
    val current: SaveData get() = state.value

    override suspend fun update(transform: (SaveData) -> SaveData) {
        state.update(transform)
    }
}
