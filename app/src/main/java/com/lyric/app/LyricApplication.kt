package com.lyric.app

import android.app.Application
import android.content.Intent
import android.util.Log

/**
 * Application 类
 *
 * 负责：
 * 1. 启动蓝牙前台服务
 * 2. 初始化全局配置
 */
class LyricApplication : Application() {

    companion object {
        private const val TAG = "LyricApplication"
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "LyricApplication 启动")
        startBluetoothService()
    }

    private fun startBluetoothService() {
        val intent = Intent(this, LyricNativeService::class.java).apply {
            action = LyricNativeService.ACTION_ENABLE_A2DP
        }
        startForegroundService(intent)
        Log.i(TAG, "蓝牙服务启动中...")
    }
}
