package io.github.striderape.bettertasks

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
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
            if (id >= 0) ItemStore.setDone(context, id, true) // also refreshes the widget
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        private const val ACTION_CHECK = "io.github.striderape.bettertasks.CHECK"
        private const val ACTION_IGNORE = "io.github.striderape.bettertasks.IGNORE" // no-op tap
        private const val EXTRA_ID = "id"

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
                val row = RemoteViews(context.packageName, R.layout.widget_row).apply {
                    setTextViewText(R.id.row_title, item.title)
                    setInt(R.id.row_check, "setColorFilter", context.getColor(item.priority.colorRes))
                    setOnClickFillInIntent(R.id.row_check, Intent().putExtra(EXTRA_ID, item.id))
                }
                rows.addItem(item.id, row)
            }

            return RemoteViews(context.packageName, R.layout.widget).apply {
                setTextViewText(R.id.title, title(context, pending.size))
                setOnClickPendingIntent(R.id.title, activity(context, 1, MainActivity::class.java))
                setOnClickPendingIntent(R.id.add, activity(context, 2, QuickAddActivity::class.java))
                setRemoteAdapter(R.id.list, rows.build())
                // Each row's check button fills in its item id and sends it back to this provider.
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

        /** "Don't forget" with the count after it, small and muted. Its colour is a mid-tone
         *  wallpaper neutral, so it reads on the light and the dark surface alike. */
        private fun title(context: Context, count: Int): CharSequence {
            val title = context.getString(R.string.widget_title)
            return SpannableStringBuilder(title).append("\u2009").apply {
                val start = length
                append(count.toString())
                setSpan(RelativeSizeSpan(0.6f), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(StyleSpan(Typeface.NORMAL), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(ForegroundColorSpan(context.getColor(android.R.color.system_neutral2_500)),
                    start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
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
