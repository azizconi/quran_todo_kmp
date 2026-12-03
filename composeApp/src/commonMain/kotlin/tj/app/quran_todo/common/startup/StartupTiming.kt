package tj.app.quran_todo.common.startup

import io.ktor.util.date.getTimeMillis
import kotlin.concurrent.Volatile

/**
 * Debug-only timings of the start (docs/redesign/STARTUP_LOADING_PLAN.md, stage 0). The platform sets [sink] in a debug build only
 * (Android: logcat tag `QuranHifzStartup`; iOS: a line starting with `QuranHifzStartup:`); in release it stays null and nothing runs,
 * not even the message lambdas. Times are milliseconds since the app code started (this object is first touched at launch).
 */
object StartupTiming {
    @Volatile
    var sink: ((String) -> Unit)? = null

    private val startedAt = getTimeMillis()

    /** Writes the message with the time since the start. */
    inline fun mark(label: () -> String) {
        if (sink != null) write(label())
    }

    /** Runs [block] and writes how long it took (also when it throws). */
    inline fun <T> measure(label: String, block: () -> T): T {
        if (sink == null) return block()
        val from = getTimeMillis()
        try {
            return block()
        } finally {
            write("$label took ${getTimeMillis() - from} ms")
        }
    }

    fun write(message: String) {
        sink?.invoke("+${getTimeMillis() - startedAt} ms: $message")
    }
}
