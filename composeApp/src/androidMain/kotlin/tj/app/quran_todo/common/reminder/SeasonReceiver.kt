package tj.app.quran_todo.common.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import tj.app.quran_todo.season.SeasonLink
import tj.app.quran_todo.season.SeasonNoticeTopic

/**
 * The alarm of a seasonal notification ([SeasonSync]): posts the notice, then plans the next one. Not exported and without an intent
 * filter: only our own `PendingIntent` reaches it.
 */
class SeasonReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != SeasonSync.ACTION_FIRE) return
        val app = context.applicationContext
        // Each alarm is set twice (see SeasonSync); the second copy of the same moment is dropped.
        if (!SeasonSync.claim(app, intent)) return
        val topic = SeasonNoticeTopic.entries.firstOrNull { it.name == intent.getStringExtra(SeasonSync.EXTRA_TOPIC) }
        val link = SeasonLink.entries.firstOrNull { it.name == intent.getStringExtra(SeasonSync.EXTRA_LINK) } ?: SeasonLink.SEASON
        if (topic != null) SeasonSync.show(app, topic, intent.getIntExtra(SeasonSync.EXTRA_NUMBER, 0), link)
        SeasonSync.sync(app)
    }
}
