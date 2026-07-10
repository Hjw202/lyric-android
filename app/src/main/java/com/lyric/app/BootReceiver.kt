package com.lyric.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

/**
 * 开机自启动接收器
 *
 * 监听 BOOT_COMPLETED 广播，设备启动后自动拉起 LyricNativeService。
 * 用于确保蓝牙歌词服务在设备重启后自动恢复运行。
 */
class BootReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i(TAG, "设备启动完成，拉起蓝牙歌词 App")

            // 1. 启动主 Activity（显示 UI）
            val activityIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            context.startActivity(activityIntent)

            // 2. 启动前台服务（后台运行）
            val serviceIntent = Intent(context, LyricNativeService::class.java).apply {
                action = LyricNativeService.ACTION_START_POLLING
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        }
    }
}
