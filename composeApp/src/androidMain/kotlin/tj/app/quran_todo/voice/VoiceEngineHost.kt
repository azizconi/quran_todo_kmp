package tj.app.quran_todo.voice

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import tj.app.quran_todo.common.voice.LogMel
import tj.app.quran_todo.common.voice.live.PhonemeHearing
import tj.app.quran_todo.common.voice.live.PhoneticScripts

/** The loaded recitation engine: the model with its mel transform, and the phonetic script of the Quran. */
class VoiceEngine internal constructor(
    val hearing: PhonemeHearing,
    val scripts: PhoneticScripts,
    private val onnx: OnnxHearing,
) {
    /** True when the model failed twice in a row: the listening cannot go on. */
    val hasFailed: Boolean get() = onnx.failed
}

/**
 * Loads the recitation engine once for the whole app and keeps it (the model is 23 MB and is on the phone after the first start).
 * The download and the loading run in the app's own scope, so a screen that goes away (or is recomposed) does not stop them and the
 * next screen joins the same work. Nothing here runs on the main thread. A model file that cannot be loaded is deleted, so the next
 * try downloads a good one.
 */
class VoiceEngineHost private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val model = VoiceModel(appContext.filesDir)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private var loading: Deferred<VoiceEngine>? = null

    @Volatile
    private var engine: VoiceEngine? = null

    private val progress = MutableStateFlow<Float?>(null)

    /** 0..1 while the model downloads, null otherwise. */
    val downloadProgress: StateFlow<Float?> get() = progress

    val modelIsOnPhone: Boolean get() = engine != null || model.isOnPhone()

    internal val context: Context get() = appContext

    /** The engine, loaded now if it is not yet (the model is downloaded first when it is not on the phone). Throws when that fails. */
    suspend fun load(): VoiceEngine {
        engine?.let { return it }
        val work = synchronized(lock) {
            loading ?: scope.async { loadNow() }.also { started ->
                loading = started
                started.invokeOnCompletion { synchronized(lock) { if (loading === started) loading = null } }
            }
        }
        return work.await()
    }

    private fun loadNow(): VoiceEngine {
        try {
            if (!model.isOnPhone()) {
                progress.value = 0f
                model.ensure { progress.value = it }
            }
        } finally {
            progress.value = null
        }
        val onnx = try {
            OnnxHearing(model.file)
        } catch (e: Throwable) {
            model.delete()
            throw e
        }
        val filters = appContext.assets.open("voice/mel-80.bin").use { it.readBytes() }
        val floats = FloatArray(LogMel.Mels * LogMel.Bins)
        ByteBuffer.wrap(filters).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(floats)
        val scripts = appContext.assets.open("voice/quran-phonetics.tsv").use { PhoneticScripts.parse(it.readBytes().decodeToString()) }
        return VoiceEngine(PhonemeHearing(onnx, LogMel(floats)), scripts, onnx).also { engine = it }
    }

    companion object {
        @Volatile
        private var instance: VoiceEngineHost? = null

        /** The host of the app. Made from the application context on first use (Koin has it); [install] gives it explicitly. */
        val shared: VoiceEngineHost
            get() = instance ?: synchronized(this) {
                instance ?: VoiceEngineHost(org.koin.core.context.GlobalContext.get().get<Context>()).also { instance = it }
            }

        fun install(context: Context): VoiceEngineHost = synchronized(this) {
            instance ?: VoiceEngineHost(context).also { instance = it }
        }
    }
}
