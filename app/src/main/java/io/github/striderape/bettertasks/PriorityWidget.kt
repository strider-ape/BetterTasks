package io.github.striderape.bettertasks

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews

/**
 * Home-screen checklist of priority items. While nothing is left to check it draws an empty,
 * transparent layout whose taps do nothing, so only the wallpaper shows. It comes back as soon as
 * an item is added in the app.
 */
class PriorityWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = build(context)
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CHECK) {
            val id = intent.getLongExtra(EXTRA_ID, -1)
            if (id < 0) return
            // The launcher animates the tick itself; let it play before the row leaves.
            val pending = goAsync()
            val app = context.applicationContext
            Handler(Looper.getMainLooper()).postDelayed({
                try { ItemStore.setDone(app, id, true) } finally { pending.finish() } // refreshes the widget
            }, TICK_DELAY_MS)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        private const val ACTION_CHECK = "io.github.striderape.bettertasks.CHECK"
        private const val ACTION_IGNORE = "io.github.striderape.bettertasks.IGNORE" // no-op tap
        private const val EXTRA_ID = "id"
        private const val TICK_DELAY_MS = 450L

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PriorityWidget::class.java))
            if (ids.isEmpty()) return
            val views = build(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun build(context: Context): RemoteViews {
            val pending = ItemStore.pending(context)
            // Nothing to check: draw nothing and swallow taps. Without a click handler the launcher
            // would open the app on tap; this one goes to a broadcast that is ignored. The first
            // item is added in the app.
            if (pending.isEmpty()) {
                return RemoteViews(context.packageName, R.layout.widget_hidden).apply {
                    setOnClickPendingIntent(R.id.hidden_area, PendingIntent.getBroadcast(context, 1,
                        Intent(context, PriorityWidget::class.java).setAction(ACTION_IGNORE),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                }
            }

            val rows = RemoteViews.RemoteCollectionItems.Builder()
                .setHasStableIds(true)
                .setViewTypeCount(1)
            pending.forEach { item ->
                // The whole row is one checkbox: the title is its label, the box its priority colour.
                val row = RemoteViews(context.packageName, R.layout.widget_row).apply {
                    setTextViewText(R.id.row_check, item.title)
                    setColorStateList(R.id.row_check, "setButtonTintList",
                        ColorStateList.valueOf(context.getColor(item.priority.colorRes)))
                    setCompoundButtonChecked(R.id.row_check, false)
                    setOnCheckedChangeResponse(R.id.row_check,
                        RemoteViews.RemoteResponse.fromFillInIntent(Intent().putExtra(EXTRA_ID, item.id)))
                }
                rows.addItem(item.id, row)
            }

            return RemoteViews(context.packageName, R.layout.widget).apply {
                setTextViewText(R.id.count, pending.size.toString())
                setOnClickPendingIntent(R.id.header, activity(context, 1, MainActivity::class.java))
                setOnClickPendingIntent(R.id.add, activity(context, 2, QuickAddActivity::class.java))
                setRemoteAdapter(R.id.list, rows.build())
                // Each row's checkbox fills in its item id and sends it back to this provider.
                setPendingIntentTemplate(
                    R.id.list,
                    PendingIntent.getBroadcast(
                        context,
                        0,
                        Intent(context, PriorityWidget::class.java).setAction(ACTION_CHECK),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                    ),
                )
            }
        }

        private fun activity(context: Context, requestCode: Int, cls: Class<*>): PendingIntent =
            PendingIntent.getActivity(
                context,
                requestCode,
                Intent(context, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}

val Priority.colorRes: Int
    get() = when (this) {
        Priority.HIGH -> R.color.priority_high
        Priority.MEDIUM -> R.color.priority_medium
        Priority.LOW -> R.color.priority_low
    }

val Priority.labelRes: Int
    get() = when (this) {
        Priority.HIGH -> R.string.priority_high
        Priority.MEDIUM -> R.string.priority_medium
        Priority.LOW -> R.string.priority_low
    }
