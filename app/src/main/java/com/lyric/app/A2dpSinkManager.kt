package com.lyric.app

import android.util.Log

/**
 * A2DP Sink 蓝牙配置管理器
 *
 * 通过 Root 命令配置 BlueZ，使设备可以作为蓝牙音箱（A2DP Sink）使用。
 *
 * 流程：写入配置 → 修改设备 Class → 重启蓝牙 → 加载 PulseAudio 模块
 * ⚠️ 需要 Root 权限
 */
class A2dpSinkManager {

    companion object {
        private const val TAG = "A2dpSinkManager"
        private const val BLUEZ_MAIN_CONF = "/system/etc/bluetooth/main.conf"
        private const val BT_PROFILE_CONF = "/system/etc/bluetooth/bt_profile.conf"
        private const val CLASS_SPEAKER = "0x200428"
        private const val CLASS_ORIGINAL = "0x200420"
    }

    @Volatile
    var isEnabled: Boolean = false
        private set

    /**
     * 启用 A2DP Sink
     */
    fun enable(): Boolean {
        if (isEnabled) return true
        return try {
            Log.i(TAG, "启用 A2DP Sink...")

            writeA2dpSinkConfig()
            updateDeviceClass()
            restartBluetooth()
            loadPulseAudioModules()

            isEnabled = true
            Log.i(TAG, "A2DP Sink 启用成功")
            true
        } catch (e: Exception) {
            Log.e(TAG, "启用失败", e)
            false
        }
    }

    /**
     * 禁用 A2DP Sink，恢复原始配置
     */
    fun disable(): Boolean {
        return try {
            execRoot("sed -i 's/Class = $CLASS_SPEAKER/Class = $CLASS_ORIGINAL/' $BLUEZ_MAIN_CONF")
            restartBluetooth()
            isEnabled = false
            true
        } catch (e: Exception) {
            Log.e(TAG, "禁用失败", e)
            false
        }
    }

    /**
     * 获取蓝牙连接状态
     */
    fun getBluetoothStatus(): String {
        return try {
            val output = execRoot("dumpsys bluetooth_manager | grep 'state:'")
            when {
                output.contains("state: 12") -> "connected"
                output.contains("state: 10") -> "disconnected"
                output.contains("state: 11") -> "turning_on"
                else -> "unknown"
            }
        } catch (e: Exception) {
            "error"
        }
    }

    /**
     * 获取已连接的蓝牙设备名称
     */
    fun getConnectedDevice(): String? {
        return try {
            val output = execRoot("dumpsys bluetooth_manager | grep 'name:'")
            Regex("""name:\s*(.+)""").find(output)?.groupValues?.get(1)?.trim()
        } catch (e: Exception) {
            null
        }
    }

    // ==================== private ====================

    private fun writeA2dpSinkConfig() {
        val config = "[A2dpSink]\nName = A2DP Sink\nEnable = true"
        execRoot("cp $BT_PROFILE_CONF ${BT_PROFILE_CONF}.bak 2>/dev/null || true")
        execRoot("echo '$config' > $BT_PROFILE_CONF")
    }

    private fun updateDeviceClass() {
        execRoot("sed -i 's/Class = $CLASS_ORIGINAL/Class = $CLASS_SPEAKER/' $BLUEZ_MAIN_CONF")
    }

    private fun restartBluetooth() {
        execRoot("svc bluetooth disable")
        Thread.sleep(1500)
        execRoot("svc bluetooth enable")
        Thread.sleep(2000)
    }

    private fun loadPulseAudioModules() {
        execRoot("pulseaudio --start --daemonize=true 2>/dev/null || true")
        Thread.sleep(500)
        execRoot("pactl load-module module-bluetooth-discover 2>/dev/null || true")
        execRoot("pactl load-module module-bluetooth-policy 2>/dev/null || true")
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
