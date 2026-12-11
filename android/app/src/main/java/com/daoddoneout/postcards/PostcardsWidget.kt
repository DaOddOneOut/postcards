package com.daoddoneout.postcards

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews

/**
 * Three tiles that rearrange with the widget's size:
 *  small (1x1)     → the one that matters most right now
 *  tall (2x2, 1x3) → a stacked list
 *  wide (3x1+)     → three cards side by side
 */
class PostcardsWidget : AppWidgetProvider() {

    private data class Tile(
        val label: String, val sub: String, val thumb: Bitmap?, val icon: Int,
        val badge: Int, val timerAt: Long, val hash: String?, val quick: Boolean, val quickTo: String = ""
    )

    companion object {
        private const val DAY = 86_400_000L

        fun refreshAll(c: Context) {
            val mgr = AppWidgetManager.getInstance(c)
            val ids = mgr.getAppWidgetIds(ComponentName(c, PostcardsWidget::class.java))
            for (id in ids) update(c, mgr, id)
        }

        fun update(c: Context, mgr: AppWidgetManager, id: Int) {
            val t = tiles(c)
            val views = if (Build.VERSION.SDK_INT >= 31) {
                // Android shows the biggest of these that fits the widget.
                // Android shows the biggest of these that fits. Small sizes drop the words and keep the pictures.
                RemoteViews(mapOf(
                    SizeF(40f, 40f) to build(c, id, R.layout.widget_small, t),
                    SizeF(100f, 40f) to build(c, id, R.layout.widget_icons_row, t),
                    SizeF(40f, 110f) to build(c, id, R.layout.widget_icons_stack, t),
                    SizeF(110f, 110f) to build(c, id, R.layout.widget_icons_stack, t),
                    SizeF(250f, 40f) to build(c, id, R.layout.widget_row_compact, t),
                    SizeF(180f, 110f) to build(c, id, R.layout.widget_column, t),
                    SizeF(250f, 100f) to build(c, id, R.layout.widget_row, t)
                ))
            } else {
                val o = mgr.getAppWidgetOptions(id)
                val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 60)
                val layout = when {
                    w >= 250 && h >= 100 -> R.layout.widget_row
                    w >= 180 && h >= 110 -> R.layout.widget_column
                    w >= 250 -> R.layout.widget_row_compact
                    h >= 110 -> R.layout.widget_icons_stack
                    w >= 100 -> R.layout.widget_icons_row
                    else -> R.layout.widget_small
                }
                build(c, id, layout, t)
            }
            mgr.updateAppWidget(id, views)
        }

        private fun tiles(c: Context): Triple<Tile, Tile, Tile> {
            val now = System.currentTimeMillis()
            val newCount = Store.int(c, "newCount"); val pending = Store.int(c, "pending")
            val total = newCount + pending
            val newFrom = Store.str(c, "newFrom").ifBlank { Store.str(c, "pendingFrom") }
            val lastFrom = Store.str(c, "lastFrom")
            val first = if (total > 0) Tile(
                if (total > 1) "$total new cards" else "New card",
                "from " + newFrom.ifBlank { "someone" },
                if (newCount > 0) Store.thumb(c, "new") else null, R.drawable.w_envelope, total, 0,
                if (newCount > 0 && Store.str(c, "newId").isNotBlank()) "#card-" + Store.str(c, "newId") else "#mailbox", false
            ) else Tile(
                "Mailbox", if (lastFrom.isNotBlank()) "last from $lastFrom" else "No new cards",
                Store.thumb(c, "last"), R.drawable.w_mailbox, 0, 0,
                if (Store.str(c, "lastId").isNotBlank()) "#card-" + Store.str(c, "lastId") else "#mailbox", false
            )
            val lockAt = Store.long(c, "lockAt")
            val second = if (lockAt > now) {
                val left = lockAt - now
                val days = ((left + DAY - 1) / DAY).toInt()
                Tile(
                    "Opens " + (if (left < DAY) "in" else if (days == 1) "tomorrow" else "in $days days"),
                    "from " + Store.str(c, "lockFrom").ifBlank { "someone" },
                    null, R.drawable.w_seal, 0, if (left < DAY) lockAt else 0,
                    if (Store.str(c, "lockId").isNotBlank()) "#card-" + Store.str(c, "lockId") else "#mailbox", false
                )
            } else if (lastFrom.isNotBlank()) {
                // Nothing counting down: offer the next most useful thing.
                Tile("Write back", "to $lastFrom", null, R.drawable.w_reply, 0, 0, null, true, lastFrom)
            } else Tile("Templates", "start from one", null, R.drawable.w_templates, 0, 0, "#templates", false)
            val third = Tile("Write", "a quick card", null, R.drawable.w_write, 0, 0, null, true)
            return Triple(first, second, third)
        }

        private fun intentFor(c: Context, widgetId: Int, slot: Int, t: Tile): PendingIntent {
            val i = if (t.quick) Intent(c, QuickWriteActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .putExtra("to", t.quickTo)
                    else MainActivity.intentFor(c, t.hash ?: "#mailbox")
            return PendingIntent.getActivity(c, widgetId * 10 + slot, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        private fun fill(c: Context, v: RemoteViews, widgetId: Int, slot: Int, p: String, t: Tile, words: Boolean) {
            fun id(n: String) = c.resources.getIdentifier("${p}_$n", "id", c.packageName)
            v.setContentDescription(id("tile"), t.label + ", " + t.sub)
            if (words) v.setTextViewText(id("label"), t.label)
            if (t.thumb != null) {
                v.setImageViewBitmap(id("img"), t.thumb)
                v.setViewVisibility(id("img"), View.VISIBLE); v.setViewVisibility(id("icon"), View.GONE)
            } else {
                v.setImageViewResource(id("icon"), t.icon)
                v.setViewVisibility(id("img"), View.GONE); v.setViewVisibility(id("icon"), View.VISIBLE)
            }
            if (t.badge > 0) { v.setTextViewText(id("badge"), if (t.badge > 9) "9+" else t.badge.toString()); v.setViewVisibility(id("badge"), View.VISIBLE) }
            else v.setViewVisibility(id("badge"), View.GONE)
            if (!words) { v.setOnClickPendingIntent(id("tile"), intentFor(c, widgetId, slot, t)); return }
            if (t.timerAt > 0) {
                val base = SystemClock.elapsedRealtime() + (t.timerAt - System.currentTimeMillis())
                v.setChronometer(id("timer"), base, null, true)
                v.setChronometerCountDown(id("timer"), true)
                v.setViewVisibility(id("timer"), View.VISIBLE)
                v.setTextViewText(id("sub"), t.sub)
            } else v.setViewVisibility(id("timer"), View.GONE)
            v.setTextViewText(id("sub"), t.sub)
            v.setOnClickPendingIntent(id("tile"), intentFor(c, widgetId, slot, t))
        }

        private fun build(c: Context, widgetId: Int, layout: Int, t: Triple<Tile, Tile, Tile>): RemoteViews {
            val v = RemoteViews(c.packageName, layout)
            val (a, b, w) = t
            val words = layout == R.layout.widget_row || layout == R.layout.widget_row_compact || layout == R.layout.widget_column
            if (layout == R.layout.widget_small) {
                val pick = when { a.badge > 0 -> a; b.label.startsWith("Opens") -> b; else -> w }
                fill(c, v, widgetId, 0, "s", pick, false)
            } else {
                fill(c, v, widgetId, 1, "a", a, words)
                fill(c, v, widgetId, 2, "b", b, words)
                fill(c, v, widgetId, 3, "c", w, words)
            }
            return v
        }
    }

    override fun onUpdate(c: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(c, mgr, id)
        InboxWorker.schedule(c)
    }

    override fun onAppWidgetOptionsChanged(c: Context, mgr: AppWidgetManager, id: Int, o: Bundle) {
        update(c, mgr, id)
    }
}
