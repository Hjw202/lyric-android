package com.lyric.app

import android.util.Log

/**
 * PulseAudio 音量管理器
 *
 * 通过 Root 命令控制 PulseAudio 音量、静音切换。
 *
 * ⚠️ 需要 Root 权限
 */
class PulseAudioManager {

    companion object {
        private const val TAG = "PulseAudioManager"
    }

    /** 音量变化回调 */
    var onVolumeChanged: ((Int) -> Unit)? = null

    /** 静音状态变化回调 */
    var onMuteChanged: ((Boolean) -> Unit)? = null

    @Volatile
    private var lastVolume: Int = 50

    @Volatile
    private var isMuted: Boolean = false

    /**
     * 获取当前音量 (0-100)
     */
    fun getVolume(): Int {
        return try {
            val output = execRoot("pactl get-sink-volume @DEFAULT_SINK@")
            val regex = Regex("""(\d+)%""")
            val match = regex.find(output)
            val volume = match?.groupValues?.get(1)?.toIntOrNull() ?: 50
            lastVolume = volume
            volume
        } catch (e: Exception) {
            lastVolume
        }
    }

    /**
     * 设置音量 (0-100)
     */
    fun setVolume(level: Int) {
        val volume = level.coerceIn(0, 100)
        try {
            execRoot("pactl set-sink-volume @DEFAULT_SINK@ ${volume}%")
            lastVolume = volume
            onVolumeChanged?.invoke(volume)
            Log.d(TAG, "音量设置为: $volume%")
        } catch (e: Exception) {
            Log.e(TAG, "设置音量失败", e)
        }
    }

    /**
     * 增加音量（步进5%）
     */
    fun volumeUp(): Int {
        val newVolume = (lastVolume + 5).coerceAtMost(100)
        setVolume(newVolume)
        return newVolume
    }

    /**
     * 减少音量（步进5%）
     */
    fun volumeDown(): Int {
        val newVolume = (lastVolume - 5).coerceAtLeast(0)
        setVolume(newVolume)
        return newVolume
    }

    /**
     * 静音切换
     *
     * @return 切换后的静音状态
     */
    fun toggleMute(): Boolean {
        return try {
            execRoot("pactl set-sink-mute @DEFAULT_SINK@ toggle")
            isMuted = !isMuted
            onMuteChanged?.invoke(isMuted)
            Log.d(TAG, "静音状态: $isMuted")
            isMuted
        } catch (e: Exception) {
            Log.e(TAG, "静音切换失败", e)
            isMuted
        }
    }

    /**
     * 获取当前静音状态
     */
    fun getMuteStatus(): Boolean {
        return try {
            val output = execRoot("pactl get-sink-mute @DEFAULT_SINK@")
            isMuted = output.contains("yes")
            isMuted
        } catch (e: Exception) {
            isMuted
        }
    }

    private fun execRoot(command: String): String {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        val output = process.inputStream.bufferedReader().readText()
        val error = process.errorStream.bufferedReader().readText()
        val exitCode = process.waitFor()
        if (exitCode != 0 && error.isNotEmpty()) {
            Log.w(TAG, "Root 命令失败 [$exitCode]: $error")
        }
        return output
    }
}
