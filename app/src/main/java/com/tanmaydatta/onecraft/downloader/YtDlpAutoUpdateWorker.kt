/*
 * OneCraft — Unified Offline Creative, Document & Media Suite
 * Copyright (C) 2025-2026 Tanmay Datta
 * Seal-style WorkManager periodic yt-dlp updater supporting Stable & Nightly channels.
 * Licensed under the GNU General Public License v3.0 (GPL-3.0).
 */
package com.tanmaydatta.onecraft.downloader

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.tanmaydatta.onecraft.data.local.YtDlpAutoUpdatePref
import com.tanmaydatta.onecraft.data.local.YtDlpChannelPref
import com.yausername.youtubedl_android.YoutubeDL
import java.util.concurrent.TimeUnit

class YtDlpAutoUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val channelName = inputData.getString(KEY_CHANNEL) ?: YtDlpChannelPref.STABLE.name
        val channel = runCatching { YtDlpChannelPref.valueOf(channelName) }
            .getOrDefault(YtDlpChannelPref.STABLE)
        val ytChannel = when (channel) {
            YtDlpChannelPref.STABLE -> YoutubeDL.UpdateChannel._STABLE
            YtDlpChannelPref.NIGHTLY -> YoutubeDL.UpdateChannel._NIGHTLY
        }
        return runCatching {
            YtDlpEngine.ensureGlobalInitialized(applicationContext).getOrThrow()
            YoutubeDL.getInstance().updateYoutubeDL(applicationContext, ytChannel)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "onecraft_ytdlp_auto_update"
        private const val KEY_CHANNEL = "ytdlp_channel"

        fun schedule(
            context: Context,
            channel: YtDlpChannelPref,
            interval: YtDlpAutoUpdatePref
        ) {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (interval == YtDlpAutoUpdatePref.OFF || interval.intervalDays <= 0L) {
                wm.cancelUniqueWork(UNIQUE_WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<YtDlpAutoUpdateWorker>(
                interval.intervalDays,
                TimeUnit.DAYS
            )
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_CHANNEL to channel.name))
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }
    }
}
