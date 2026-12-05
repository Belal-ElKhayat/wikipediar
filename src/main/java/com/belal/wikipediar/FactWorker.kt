package com.belal.wikipediar

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class FactWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        if (WikiRepository.isSnoozed(applicationContext)) return Result.success()
        if (!Settings.canDrawOverlays(applicationContext)) return Result.success()

        val intent = Intent(applicationContext, OverlayService::class.java)
        ContextCompat.startForegroundService(applicationContext, intent)
        return Result.success()
    }
}