/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Home Screen Widgets: Now Playing & Quick Craft Studio launcher.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tanmaydatta.onecraft.MainActivity
import com.tanmaydatta.onecraft.R

object OneCraftWidgetActions {
    const val EXTRA_DEEP_LINK_TOOL = "com.tanmaydatta.onecraft.extra.DEEP_LINK_TOOL"
    const val TOOL_NOW_PLAYING = "now_playing"
    const val TOOL_DOWNLOAD = "download"
    const val TOOL_PHOTO = "photo"
    const val TOOL_PDF = "pdf"
    const val TOOL_VOICE = "voice"
}

class OneCraftNowPlayingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences("onecraft_widget_state", Context.MODE_PRIVATE)
        val title = prefs.getString("title", "OneCraft").orEmpty().ifBlank { "OneCraft" }
        val subtitle = prefs.getString("subtitle", "Tap to open offline audio & media").orEmpty()
        val isPlaying = prefs.getBoolean("is_playing", false)
        appWidgetIds.forEach { widgetId ->
            updateWidget(context, appWidgetManager, widgetId, title, subtitle, isPlaying)
        }
    }

    companion object {
        fun pushPlaybackState(
            context: Context,
            title: String,
            subtitle: String,
            isPlaying: Boolean
        ) {
            runCatching {
                context.getSharedPreferences("onecraft_widget_state", Context.MODE_PRIVATE)
                    .edit()
                    .putString("title", title)
                    .putString("subtitle", subtitle)
                    .putBoolean("is_playing", isPlaying)
                    .apply()
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, OneCraftNowPlayingWidgetProvider::class.java)
                )
                ids.forEach { id ->
                    updateWidget(context, manager, id, title, subtitle, isPlaying)
                }
            }
        }

        private fun updateWidget(
            context: Context,
            manager: AppWidgetManager,
            widgetId: Int,
            title: String,
            subtitle: String,
            isPlaying: Boolean
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_onecraft_now_playing)
            views.setTextViewText(R.id.widget_track_title, title)
            views.setTextViewText(R.id.widget_track_subtitle, subtitle)
            views.setTextViewText(R.id.widget_play_btn, if (isPlaying) "❚❚" else "▶")

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(OneCraftWidgetActions.EXTRA_DEEP_LINK_TOOL, OneCraftWidgetActions.TOOL_NOW_PLAYING)
            }
            val pending = PendingIntent.getActivity(
                context,
                1001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_now_playing_root, pending)
            views.setOnClickPendingIntent(R.id.widget_play_btn, pending)
            manager.updateAppWidget(widgetId, views)
        }
    }
}

class OneCraftStudioWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.widget_onecraft_studio)
            views.setOnClickPendingIntent(
                R.id.widget_btn_download,
                buildToolPendingIntent(context, 2001, OneCraftWidgetActions.TOOL_DOWNLOAD)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_photo,
                buildToolPendingIntent(context, 2002, OneCraftWidgetActions.TOOL_PHOTO)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_pdf,
                buildToolPendingIntent(context, 2003, OneCraftWidgetActions.TOOL_PDF)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_voice,
                buildToolPendingIntent(context, 2004, OneCraftWidgetActions.TOOL_VOICE)
            )
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun buildToolPendingIntent(context: Context, reqCode: Int, tool: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(OneCraftWidgetActions.EXTRA_DEEP_LINK_TOOL, tool)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
