package com.lyric.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * 歌词蓝牙前台服务
 *
 * 职责：
 * 1. 前台服务保活（Android 8.0+ 要求）
 * 2. 监听蓝牙连接/断开事件
 * 3. 定时轮播歌曲信息（通过 D-Bus）
 * 4. 向 JS 端广播蓝牙状态和歌曲信息
 */
class LyricNativeService : Service() {

    companion object {
        private const val TAG = "LyricNativeService"
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "lyric_bluetooth_service"
        private const val CHANNEL_NAME = "蓝牙歌词服务"

        /** 歌曲信息轮询间隔（毫秒） */
        private const val POLL_INTERVAL_MS = 1000L

        /** Action 常量 */
        const val ACTION_ENABLE_A2DP = "com.lyric.app.ENABLE_A2DP"
        const val ACTION_GET_TRACK = "com.lyric.app.GET_TRACK"
        const val ACTION_START_POLLING = "com.lyric.app.START_POLLING"
        const val ACTION_STOP_POLLING = "com.lyric.app.STOP_POLLING"
    }

    private lateinit var a2dpManager: A2dpSinkManager
    private lateinit var mediaPlayerReader: MediaPlayerReader
    private lateinit var pulseAudioManager: PulseAudioManager

    /** 蓝牙广播接收器 */
    private var bluetoothReceiver: BroadcastReceiver? = null

    /** 歌曲信息轮询 Job */
    private var pollingJob: Thread? = null

    @Volatile
    private var isPolling = false

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "LyricNativeService 创建")

        // 创建通知渠道（Android 8.0+）
        createNotificationChannel()

        // 启动前台服务
        startForeground(NOTIFICATION_ID, buildNotification("蓝牙歌词服务已启动"))

        // 初始化管理器
        a2dpManager = A2dpSinkManager()
        mediaPlayerReader = MediaPlayerReader()
        pulseAudioManager = PulseAudioManager()

        // 注册蓝牙广播接收器
        registerBluetoothReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ENABLE_A2DP -> {
                enableA2dpSink()
            }
            ACTION_GET_TRACK -> {
                val track = mediaPlayerReader.getTrackInfo()
                broadcastTrackInfo(track)
            }
            ACTION_START_POLLING -> {
                startPolling()
            }
            ACTION_STOP_POLLING -> {
                stopPolling()
            }
        }

        return START_STICKY
    }

    /** Local Binder —— 允许 Activity 获取 Service 实例 */
    inner class LocalBinder : android.os.Binder() {
        fun getService(): LyricNativeService = this@LyricNativeService
    }

    private val binder = LocalBinder()

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "LyricNativeService 销毁")

        stopPolling()
        unregisterBluetoothReceiver()
    }

    // ==================== 公开 API（供 Native.js 调用） ====================

    fun enableA2dpSink(): Boolean {
        val result = a2dpManager.enable()
        updateNotification(
            if (result) "A2DP Sink 已启用，等待连接..."
            else "A2DP Sink 启用失败"
        )
        return result
    }

    fun disableA2dpSink(): Boolean {
        val result = a2dpManager.disable()
        updateNotification("A2DP Sink 已禁用")
        return result
    }

    fun getBluetoothStatus(): String = a2dpManager.getBluetoothStatus()
    fun getConnectedDevice(): String? = a2dpManager.getConnectedDevice()
    fun getTrackInfo(): MediaPlayerReader.TrackInfo = mediaPlayerReader.getTrackInfo()
    fun getPlaybackStatus(): String = mediaPlayerReader.getPlaybackStatus()
    fun getTrackPosition(): Long = mediaPlayerReader.getPosition()
    fun getVolume(): Int = pulseAudioManager.getVolume()
    fun setVolume(level: Int) = pulseAudioManager.setVolume(level)
    fun togglePlayPause(): Boolean = mediaPlayerReader.togglePlayPause()
    fun nextTrack(): Boolean = mediaPlayerReader.next()
    fun previousTrack(): Boolean = mediaPlayerReader.previous()

    // ==================== 歌曲信息轮询 ====================

    private fun startPolling() {
        if (isPolling) return
        isPolling = true

        pollingJob = Thread({
            Log.d(TAG, "开始轮询歌曲信息")
            var lastTitle = ""

            while (isPolling) {
                try {
                    val track = mediaPlayerReader.getTrackInfo()

                    // 歌曲切换时发送完整信息
                    if (track.title != lastTitle && track.title.isNotEmpty()) {
                        lastTitle = track.title
                        broadcastTrackInfo(track)
                    }

                    // 广播播放位置
                    broadcastPosition(track.position)
                } catch (e: Exception) {
                    Log.e(TAG, "轮询异常", e)
                }

                Thread.sleep(POLL_INTERVAL_MS)
            }
        }, "lyric-polling").apply {
            isDaemon = true
            start()
        }
    }

    private fun stopPolling() {
        isPolling = false
        pollingJob?.interrupt()
        pollingJob = null
    }

    // ==================== 蓝牙广播监听 ====================

    private fun registerBluetoothReceiver() {
        bluetoothReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        Log.i(TAG, "蓝牙设备已连接")
                        updateNotification("蓝牙已连接: ${a2dpManager.getConnectedDevice()}")
                        broadcastEvent("bluetooth.connected")
                        startPolling()
                    }
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        Log.i(TAG, "蓝牙设备已断开")
                        updateNotification("蓝牙已断开，等待连接...")
                        broadcastEvent("bluetooth.disconnected")
                        stopPolling()
                    }
                    BluetoothAdapter.ACTION_STATE_CHANGED -> {
                        val state = intent.getIntExtra(
                            BluetoothAdapter.EXTRA_STATE,
                            BluetoothAdapter.STATE_OFF,
                        )
                        Log.d(TAG, "蓝牙适配器状态: $state")
                    }
                }
            }
        }

        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        registerReceiver(bluetoothReceiver, filter)
    }

    private fun unregisterBluetoothReceiver() {
        bluetoothReceiver?.let {
            try { unregisterReceiver(it) } catch (_: Exception) {}
        }
        bluetoothReceiver = null
    }

    // ==================== 通知 ====================

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "蓝牙歌词显示服务运行中"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        // 点击通知打开 MainActivity
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("蓝牙歌词")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    // ==================== 事件广播（供 Native.js 轮询使用） ====================

    private fun broadcastTrackInfo(track: MediaPlayerReader.TrackInfo) {
        // Native.js 模式下前端直接轮询 getTrackInfo()，此处仅记录日志
        Log.d(TAG, "歌曲切换: ${track.title} - ${track.artist}")
    }

    private fun broadcastPosition(position: Long) {
        // Native.js 模式下前端直接轮询 getPosition()，无需额外广播
    }

    private fun broadcastEvent(eventName: String) {
        Log.d(TAG, "事件: $eventName")
    }
}
