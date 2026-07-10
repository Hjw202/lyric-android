package com.lyric.app

import android.util.Log

/**
 * D-Bus 歌曲信息读取器
 *
 * 通过 busctl 命令读取 BlueZ MediaPlayer1 接口，
 * 获取当前播放歌曲的标题、歌手、播放位置、播放状态。
 *
 * ⚠️ 需要 Root 权限
 */
class MediaPlayerReader {

    companion object {
        private const val TAG = "MediaPlayerReader"
        private const val DBUS_PLAYER_PATH = "/org/bluez/hci0/dev_XX_XX_XX_XX_XX_XX/player0"
        private const val DBUS_INTERFACE = "org.bluez.MediaPlayer1"
    }

    data class TrackInfo(
        val title: String = "",
        val artist: String = "",
        val album: String = "",
        val position: Long = 0,
        val duration: Long = 0,
        val status: String = "Stopped",
    )

    /** 缓存（减少 Root 调用频率） */
    @Volatile
    private var cachedTrack: TrackInfo = TrackInfo()

    @Volatile
    private var lastCacheTime: Long = 0

    private val cacheTtlMs = 3000L

    /**
     * 获取完整歌曲信息（带缓存）
     */
    fun getTrackInfo(): TrackInfo {
        val now = System.currentTimeMillis()
        if (now - lastCacheTime < cacheTtlMs) return cachedTrack

        return try {
            val props = getAllProperties()
            cachedTrack = TrackInfo(
                title = props["Title"] ?: "",
                artist = props["Artist"] ?: "",
                album = props["Album"] ?: "",
                position = props["Position"]?.toLongOrNull() ?: 0,
                duration = props["Duration"]?.toLongOrNull() ?: 0,
                status = props["Status"] ?: "Stopped",
            )
            lastCacheTime = now
            cachedTrack
        } catch (e: Exception) {
            Log.e(TAG, "读取歌曲信息失败", e)
            cachedTrack
        }
    }

    fun getPosition(): Long {
        return try {
            val output = execRoot(
                "busctl get-property org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE Position"
            )
            parseDBusValue(output).toLongOrNull() ?: 0
        } catch (e: Exception) { 0 }
    }

    fun getPlaybackStatus(): String {
        return try {
            val output = execRoot(
                "busctl get-property org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE Status"
            )
            parseDBusValue(output)
        } catch (e: Exception) { "Stopped" }
    }

    fun isConnected(): Boolean {
        return try {
            val output = execRoot("dumpsys bluetooth_manager | grep 'state:'")
            output.contains("state: 12")
        } catch (e: Exception) { false }
    }

    fun togglePlayPause(): Boolean {
        return try {
            val method = if (getPlaybackStatus() == "Playing") "Pause" else "Play"
            execRoot("busctl call org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE $method")
            true
        } catch (e: Exception) { false }
    }

    fun next(): Boolean = try {
        execRoot("busctl call org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE Next")
        true
    } catch (e: Exception) { false }

    fun previous(): Boolean = try {
        execRoot("busctl call org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE Previous")
        true
    } catch (e: Exception) { false }

    // ==================== private ====================

    private fun getAllProperties(): Map<String, String> {
        val output = execRoot(
            "busctl call org.bluez $DBUS_PLAYER_PATH $DBUS_INTERFACE GetAll s ''"
        )
        return parseDBusProperties(output)
    }

    /**
     * 解析 busctl GetAll 输出: `a{sv} 6 "Title" s "歌曲名" "Artist" s "歌手" ...`
     */
    private fun parseDBusProperties(output: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val regex = Regex(""""(\w+)" s "?([^"]*?)"?\s""")
        regex.findAll(output).forEach { match ->
            result[match.groupValues[1]] = match.groupValues[2].trim()
        }
        return result
    }

    private fun parseDBusValue(output: String): String {
        val trimmed = output.trim()
        Regex("""s\s+"?([^"]+)"?""").find(trimmed)?.let { return it.groupValues[1] }
        Regex("""[ux]\s+(\d+)""").find(trimmed)?.let { return it.groupValues[1] }
        return trimmed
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
