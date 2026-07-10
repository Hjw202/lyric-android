# Android 蓝牙歌词显示器 — 混合方案搭建计划

> **日期**: 2026-07-09
> **方案**: uni-app (Vue 3) + Kotlin 蓝牙 Service
> **原则**: 前端部分由用户（Vue 开发者）编写，原生蓝牙部分由 Claude 辅助编写
> **状态**: 待执行

---

## 一、架构总览

```
┌───────────────────────────────────────────────────┐
│            前端 UI（用户编写 Vue）                  │
│  uni-app + Vue 3 + Composition API               │
│  ├─ 歌词显示页面（nvue 原生渲染）                  │
│  ├─ 设置页面                                      │
│  ├─ LRC 解析器（JavaScript）                       │
│  ├─ 歌词同步算法（JavaScript）                     │
│  ├─ 歌词 API 请求（uni.request）                   │
│  └─ WebSocket 通信（uni.connectSocket）           │
├───────────────────────────────────────────────────┤
│            原生桥接层（Claude 编写 Kotlin）         │
│  Android Service（后台常驻）                       │
│  ├─ A2DP Sink 配置（Root + BlueZ）                │
│  ├─ D-Bus 读取 MediaPlayer1（Root + busctl）       │
│  ├─ PulseAudio 蓝牙模块管理（Root）                │
│  └─ 暴露 Native.js 接口给前端调用                  │
├───────────────────────────────────────────────────┤
│            Android 系统层                          │
│  BlueZ 5.x + PulseAudio + Linux Kernel           │
└───────────────────────────────────────────────────┘
```

---

## 二、项目目录结构

```
lyric-android/
│
├─ app/                                    Android 原生模块（Kotlin）
│   ├─ src/main/
│   │   ├─ java/com/lyric/app/
│   │   │   ├─ LyricNativeService.kt       前台服务（蓝牙管理）
│   │   │   ├─ A2dpSinkManager.kt          A2DP Sink 配置
│   │   │   ├─ MediaPlayerReader.kt        D-Bus 歌曲信息读取
│   │   │   └─ PulseAudioManager.kt        PulseAudio 控制
│   │   ├─ AndroidManifest.xml
│   │   └─ res/
│   └─ build.gradle.kts
│
├─ src/
│   └─ main/
│       ├─ App.vue                          根组件
│       ├─ main.js                          入口文件
│       ├─ manifest.json                    App 配置（权限、打包）
│       ├─ pages.json                       页面路由
│       │
│       ├─ pages/
│       │   ├─ index/
│       │   │   └─ index.vue               ⭐ 歌词显示主页
│       │   └─ settings/
│       │       └─ settings.vue             设置页
│       │
│       ├─ components/
│       │   ├─ LyricLine.vue                单行歌词组件
│       │   ├─ SongInfoBar.vue              歌曲信息栏
│       │   └─ VolumeControl.vue            音量控制
│       │
│       ├─ utils/
│       │   ├─ lrc-parser.js                LRC 解析器
│       │   ├─ lyrics-fetcher.js            歌词 API 请求
│       │   ├─ lyric-sync.js                歌词同步算法
│       │   ├─ bluetooth-bridge.js          蓝牙原生桥接封装
│       │   └─ websocket-manager.js         WebSocket 管理
│       │
│       ├─ store/
│       │   └─ index.js                     Vuex/Pinia 全局状态
│       │
│       └─ static/
│           └─ icons/                       图标资源
│
├─ bluetooth-config/                        蓝牙配置文件
│   ├─ main.conf                            BlueZ 主配置
│   ├─ bt_profile.conf                      A2DP Sink Profile
│   ├─ pulseaudio-bluetooth.pa              PulseAudio 蓝牙模块
│   └─ bluetooth-init.sh                    开机初始化脚本
│
├─ scripts/
│   └─ install.sh                           一键部署脚本
│
└─ package.json                             npm 依赖
```

---

## 三、前端模块清单（用户编写）

### 3.1 核心工具模块

| 文件 | 对应 Python | 行数 | 说明 |
|------|------------|------|------|
| `utils/lrc-parser.js` | `lrc_parser.py` | ~30 行 | 正则解析 `[mm:ss.xx]` |
| `utils/lyrics-fetcher.js` | `lyrics_fetcher.py` | ~60 行 | 网易云 API 请求 |
| `utils/lyric-sync.js` | `lyric_sync.py` | ~25 行 | 二分查找匹配当前行 |
| `utils/bluetooth-bridge.js` | — | ~40 行 | 封装 Native.js 调用 |
| `utils/websocket-manager.js` | `web_server.py` | ~50 行 | WebSocket 客户端/服务 |

### 3.2 页面组件

| 文件 | 作用 | 行数 |
|------|------|------|
| `pages/index/index.vue` | 歌词显示主页（全屏） | ~150 行 |
| `pages/settings/settings.vue` | 设置页（字体/颜色/蓝牙） | ~100 行 |
| `components/LyricLine.vue` | 单行歌词（高亮+动画） | ~40 行 |
| `components/SongInfoBar.vue` | 顶部歌曲信息栏 | ~30 行 |
| `components/VolumeControl.vue` | 音量控制组件 | ~30 行 |

### 3.3 状态管理

```javascript
// store/index.js — 全局状态
{
  // 当前歌曲
  song: { title: '', artist: '', album: '' },

  // 歌词数据
  lyrics: [],           // [{ timeMs, text }, ...]
  currentLine: -1,      // 当前行索引

  // 播放状态
  isPlaying: false,
  position: 0,          // 播放位置（毫秒）

  // 蓝牙状态
  bluetoothConnected: false,
  deviceName: '',

  // 设置
  settings: {
    fontSize: 24,
    fontColor: '#FFFFFF',
    bgColor: '#000000',
    lineHeight: 1.8
  }
}
```

---

## 四、原生模块清单（Claude 编写 Kotlin）

### 4.1 文件清单

| 文件 | 作用 | 行数 |
|------|------|------|
| `LyricNativeService.kt` | 前台服务 + 蓝牙监听 | ~120 行 |
| `A2dpSinkManager.kt` | Root 命令配置 BlueZ | ~100 行 |
| `MediaPlayerReader.kt` | Root 命令读取 D-Bus | ~200 行 |
| `PulseAudioManager.kt` | Root 命令控制 PulseAudio | ~60 行 |

### 4.2 暴露给前端的接口

```kotlin
// 通过 Native.js 调用的接口

// 蓝牙管理
fun enableA2dpSink(): Boolean          // 启用 A2DP Sink
fun disableA2dpSink(): Boolean         // 禁用 A2DP Sink
fun getBluetoothStatus(): String        // 获取蓝牙状态
fun getConnectedDevice(): String?       // 获取已连接设备名

// 歌曲信息（通过 D-Bus 读取）
fun getTrackTitle(): String?            // 获取歌曲名
fun getTrackArtist(): String?           // 获取歌手名
fun getTrackPosition(): Long            // 获取播放位置（毫秒）
fun getPlaybackStatus(): String         // 获取播放状态

// PulseAudio
fun getVolume(): Int                    // 获取音量
fun setVolume(level: Int): Unit         // 设置音量
```

---

## 五、各模块实现代码

### 5.1 LRC 解析器（JavaScript）

```javascript
// utils/lrc-parser.js

/**
 * 解析 LRC 歌词文本
 * 对应 Python: lrc_parser.py → parse_lrc()
 * @param {string} lrcText - LRC 格式文本
 * @returns {Array<{timeMs: number, text: string}>}
 */
export function parseLrc(lrcText) {
  const regex = /\[(\d+):(\d+\.?\d*)](.*)/g
  const lines = []
  let match

  while ((match = regex.exec(lrcText)) !== null) {
    const min = parseInt(match[1])
    const sec = parseFloat(match[2])
    const timeMs = Math.floor(min * 60 * 1000 + sec * 1000)
    const text = match[3].trim()

    if (text) {
      lines.push({ timeMs, text })
    }
  }

  return lines.sort((a, b) => a.timeMs - b.timeMs)
}
```

### 5.2 歌词同步算法（JavaScript）

```javascript
// utils/lyric-sync.js

/**
 * 二分查找当前歌词行
 * 对应 Python: lyric_sync.py → find_line()
 * 算法完全相同，零改动
 * @param {Array} lines - 排序后的歌词行
 * @param {number} positionMs - 播放位置（毫秒）
 * @returns {number} 当前行索引
 */
export function findCurrentLine(lines, positionMs) {
  let lo = 0
  let hi = lines.length - 1

  while (lo <= hi) {
    const mid = (lo + hi) >> 1
    if (lines[mid].timeMs <= positionMs) {
      lo = mid + 1
    } else {
      hi = mid - 1
    }
  }

  return hi
}
```

### 5.3 歌词 API 请求（JavaScript）

```javascript
// utils/lyrics-fetcher.js

/**
 * 搜索歌曲并获取 LRC 歌词
 * 对应 Python: lyrics_fetcher.py → search() + fetch_lrc()
 */

// 搜索歌曲
export async function searchSong(title, artist) {
  const keywords = `${title} ${artist}`
  const res = await uni.request({
    url: 'http://music.163.com/api/search/get',
    method: 'GET',
    data: {
      keywords,
      type: 1,
      limit: 5
    }
  })

  const songs = res.data?.result?.songs
  if (!songs || songs.length === 0) return null

  // 优先匹配 title + artist 都一致的
  const exact = songs.find(s =>
    s.name === title &&
    s.artists.some(a => a.name === artist)
  )
  return exact || songs[0]
}

// 获取 LRC 歌词
export async function fetchLrc(songId) {
  const res = await uni.request({
    url: `http://music.163.com/api/song/lyric?id=${songId}&lv=1`,
    method: 'GET'
  })
  return res.data?.lrc?.lyric || ''
}

// 完整流程：搜索 + 获取
export async function getLyrics(title, artist) {
  const song = await searchSong(title, artist)
  if (!song) return null
  const lrc = await fetchLrc(song.id)
  return { song, lrc }
}
```

### 5.4 蓝牙桥接封装（JavaScript）

```javascript
// utils/bluetooth-bridge.js

/**
 * 封装 Native.js 调用 Kotlin 原生服务
 * 所有蓝牙底层操作通过此模块
 */

let nativeService = null

// 获取原生服务实例
function getService() {
  if (!nativeService) {
    // #ifdef APP-PLUS
    const main = plus.android.runtimeMainActivity()
    const Context = plus.android.importClass('android.content.Context')
    const Intent = plus.android.importClass('android.content.Intent')
    // 启动原生 Service
    const intent = new Intent(main, main.getClass().getName())
    intent.setAction('com.lyric.app.LYRIC_SERVICE')
    main.startService(intent)
    // #endif
  }
  return nativeService
}

// 启用 A2DP Sink
export function enableA2dpSink() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.enableA2dpSink()
  // #endif
  return false
}

// 获取歌曲信息（通过 D-Bus）
export function getTrackInfo() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) {
    return {
      title: service.getTrackTitle(),
      artist: service.getTrackArtist(),
      position: service.getTrackPosition(),
      status: service.getPlaybackStatus()
    }
  }
  // #endif
  return null
}

// 获取播放位置
export function getPosition() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getTrackPosition()
  // #endif
  return 0
}

// 获取蓝牙连接状态
export function getBluetoothStatus() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getBluetoothStatus()
  // #endif
  return 'disconnected'
}

// 获取/设置音量
export function getVolume() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getVolume()
  // #endif
  return 50
}

export function setVolume(level) {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) service.setVolume(level)
  // #endif
}
```

### 5.5 歌词显示主页（Vue）

```vue
<!-- pages/index/index.vue -->

<template>
  <view class="lyric-page" :style="{ backgroundColor: settings.bgColor }">

    <!-- 顶部：歌曲信息 -->
    <song-info-bar
      :title="song.title"
      :artist="song.artist"
      :is-playing="isPlaying"
    />

    <!-- 歌词列表 -->
    <scroll-view
      class="lyric-scroll"
      scroll-y
      :scroll-top="scrollTop"
      scroll-with-animation
    >
      <view
        v-for="(line, index) in lyrics"
        :key="index"
        class="lyric-line"
        :class="{ active: index === currentLine }"
        :style="lineStyle(index)"
      >
        {{ line.text }}
      </view>
    </scroll-view>

    <!-- 底部：音量控制 -->
    <volume-control />

  </view>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { parseLrc } from '@/utils/lrc-parser'
import { getLyrics } from '@/utils/lyrics-fetcher'
import { findCurrentLine } from '@/utils/lyric-sync'
import * as bt from '@/utils/bluetooth-bridge'

// 歌曲信息
const song = ref({ title: '', artist: '' })
const lyrics = ref([])
const currentLine = ref(-1)
const isPlaying = ref(false)
const scrollTop = ref(0)

// 设置
const settings = ref({
  fontSize: 24,
  fontColor: '#FFFFFF',
  bgColor: '#000000',
  activeColor: '#1DB954',
  lineHeight: 1.8
})

// 定时轮询播放位置
let syncTimer = null

function startSync() {
  syncTimer = setInterval(() => {
    const position = bt.getPosition()
    if (position > 0 && lyrics.value.length > 0) {
      const line = findCurrentLine(lyrics.value, position)
      if (line !== currentLine.value) {
        currentLine.value = line
        scrollToLine(line)
      }
    }
  }, 200) // 每 200ms 同步一次
}

function scrollToLine(index) {
  // 计算滚动位置，让当前行居中
  const lineHeight = settings.value.fontSize * settings.value.lineHeight
  const screenCenter = uni.getSystemInfoSync().windowHeight / 2
  scrollTop.value = index * lineHeight - screenCenter + lineHeight
}

// 歌曲变化时重新获取歌词
async function onSongChanged(title, artist) {
  song.value = { title, artist }
  const result = await getLyrics(title, artist)
  if (result?.lrc) {
    lyrics.value = parseLrc(result.lrc)
    currentLine.value = -1
  }
}

// 歌词行样式
function lineStyle(index) {
  const isActive = index === currentLine.value
  return {
    fontSize: isActive ? `${settings.value.fontSize * 1.2}px` : `${settings.value.fontSize}px`,
    color: isActive ? settings.value.activeColor : settings.value.fontColor,
    opacity: isActive ? 1 : 0.4,
    lineHeight: settings.value.lineHeight
  }
}

onMounted(() => {
  bt.enableA2dpSink() // 启用蓝牙音箱
  startSync()
})

onUnmounted(() => {
  if (syncTimer) clearInterval(syncTimer)
})
</script>

<style scoped>
.lyric-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
}
.lyric-scroll {
  flex: 1;
  padding: 40rpx;
}
.lyric-line {
  padding: 16rpx 0;
  text-align: center;
  transition: all 0.3s ease;
}
</style>
```

---

## 六、Kotlin 原生模块（Claude 编写）

### 6.1 A2DP Sink 管理

```kotlin
// A2dpSinkManager.kt

package com.lyric.app

class A2dpSinkManager {

    /**
     * 启用 A2DP Sink（需要 Root）
     * 对应 install.sh 中的蓝牙配置逻辑
     */
    fun enable(): Boolean {
        return try {
            // 1. 写入 BlueZ A2DP Sink 配置
            execRoot("echo '[A2dpSink]\nName = A2DP Sink\nEnable = true' > /system/etc/bluetooth/bt_profile.conf")

            // 2. 修改设备类型为音箱
            execRoot("sed -i 's/Class = 0x200420/Class = 0x200428/' /system/etc/bluetooth/main.conf")

            // 3. 重启蓝牙服务
            execRoot("svc bluetooth disable")
            Thread.sleep(1000)
            execRoot("svc bluetooth enable")

            // 4. 加载 PulseAudio 蓝牙模块
            execRoot("pulseaudio --start --daemonize=true")
            execRoot("pactl load-module module-bluetooth-discover")
            execRoot("pactl load-module module-bluetooth-policy")

            true
        } catch (e: Exception) {
            false
        }
    }

    private fun execRoot(command: String): String {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        return process.inputStream.bufferedReader().readText()
    }
}
```

### 6.2 D-Bus 歌曲信息读取

```kotlin
// MediaPlayerReader.kt

package com.lyric.app

import kotlinx.coroutines.*

class MediaPlayerReader {

    data class TrackInfo(
        val title: String = "",
        val artist: String = "",
        val position: Long = 0,
        val status: String = "Stopped"
    )

    /**
     * 通过 busctl 读取 BlueZ MediaPlayer1
     * 对应 Python: avrcp_controller.py → D-Bus 读取
     */
    fun getTrackInfo(): TrackInfo {
        return try {
            val title = execRoot("busctl call org.bluez /org/bluez/hci0/dev_XX_XX_XX_XX_XX_XX/player0 org.bluez.MediaPlayer1 GetAll s ''") // 解析输出
            TrackInfo(
                title = extractProperty("Title", title),
                artist = extractProperty("Artist", title),
                position = extractProperty("Position", title).toLongOrNull() ?: 0,
                status = extractProperty("Status", title) ?: "Stopped"
            )
        } catch (e: Exception) {
            TrackInfo()
        }
    }

    fun getPosition(): Long {
        return try {
            val output = execRoot("busctl get-property org.bluez /org/bluez/hci0/dev_XX/player0 org.bluez.MediaPlayer1 Position")
            output.trim().toLongOrNull() ?: 0
        } catch (e: Exception) { 0 }
    }

    private fun execRoot(command: String): String {
        val process = Runtime.getRuntime().exec(arrayOf("su", "-c", command))
        return process.inputStream.bufferedReader().readText()
    }

    private fun extractProperty(name: String, output: String): String {
        // 解析 busctl 输出格式
        val regex = Regex("""$name\s*[:=]\s*"?([^",\n]+)"?""")
        return regex.find(output)?.groupValues?.get(1)?.trim() ?: ""
    }
}
```

### 6.3 前台服务

```kotlin
// LyricNativeService.kt

package com.lyric.app

import android.app.*
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat

class LyricNativeService : Service() {

    private val a2dpManager = A2dpSinkManager()
    private val mediaPlayerReader = MediaPlayerReader()
    private val NOTIFICATION_ID = 1001

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, buildNotification("歌词服务已启动"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "ENABLE_A2DP" -> {
                a2dpManager.enable()
                updateNotification("A2DP Sink 已启用，等待蓝牙连接...")
            }
            "GET_TRACK" -> {
                val track = mediaPlayerReader.getTrackInfo()
                // 通过 LocalBroadcast 或 EventBus 传回前端
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(text: String): Notification {
        return NotificationCompat.Builder(this, "lyric_service")
            .setContentTitle("蓝牙歌词")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }
}
```

---

## 七、执行步骤

### Phase 1: 前端项目搭建（用户执行）

```
Step 1: 安装 HBuilderX + 创建 uni-app 项目
Step 2: 创建目录结构 + pages.json + manifest.json
Step 3: 实现 utils/ 工具模块
  ├─ lrc-parser.js        （纯 JS，无依赖）
  ├─ lyrics-fetcher.js    （uni.request）
  ├─ lyric-sync.js        （纯 JS 算法）
  └─ websocket-manager.js （uni.connectSocket）
Step 4: 实现 pages/index/index.vue（歌词主页）
Step 5: 实现 components/（歌词行、信息栏）
Step 6: 实现 pages/settings/settings.vue
Step 7: 真机调试（先用 MediaSession 模式，不接蓝牙）
```

### Phase 2: 原生模块（Claude 编写）

```
Step 8:  创建 Android 原生工程骨架（build.gradle.kts）
Step 9:  实现 A2dpSinkManager.kt（蓝牙配置）
Step 10: 实现 MediaPlayerReader.kt（D-Bus 读取）
Step 11: 实现 PulseAudioManager.kt（音量控制）
Step 12: 实现 LyricNativeService.kt（前台服务）
Step 13: 集成 Native.js 桥接接口
```

### Phase 3: 联调测试（协作）

```
Step 14: 前端调用原生接口测试
Step 15: 蓝牙连接 + 歌词显示联调
Step 16: 打包 APK + 真机部署
Step 17: 优化 + Bug 修复
```

---

## 八、工作量估算

### 用户工作量（前端 Vue）

| 任务 | 工作量 | 说明 |
|------|--------|------|
| 项目搭建 + 配置 | 0.5 天 | HBuilderX 创建项目 |
| LRC 解析器 | 0.5 天 | 纯 JS，约 30 行 |
| 歌词 API 请求 | 0.5 天 | uni.request，约 60 行 |
| 歌词同步算法 | 0.5 天 | 纯 JS，约 25 行 |
| 歌词显示主页 | 2 天 | 核心 UI + 动画 |
| 设置页面 | 1 天 | 配置项 UI |
| 蓝牙桥接封装 | 1 天 | Native.js 调用 |
| WebSocket 管理 | 1 天 | 局域网推送 |
| 联调测试 | 1-2 天 | 真机调试 |
| **前端总计** | **~8-9 天** | |

### Claude 工作量（Kotlin 原生）

| 任务 | 工作量 | 说明 |
|------|--------|------|
| Android 工程骨架 | 0.5 天 | Gradle + Manifest |
| A2dpSinkManager | 1 天 | Root 命令 |
| MediaPlayerReader | 1.5 天 | D-Bus 解析 |
| PulseAudioManager | 0.5 天 | 音量控制 |
| LyricNativeService | 1 天 | 前台服务 |
| Native.js 桥接 | 0.5 天 | 接口暴露 |
| 蓝牙配置脚本 | 0.5 天 | Shell 脚本 |
| **原生总计** | **~5.5 天** | |

### 总工作量

```
前端（用户）：~8-9 天
原生（Claude）：~5.5 天
联调：~2 天

总计：~15-17 天（约 3 周）
比纯 Kotlin 方案（18 天）略快，且前端工作量你很熟悉
```

---

## 九、执行入口

```
前端搭建（用户执行）：
  "开始搭建 uni-app 项目"
  → 我输出目录结构 + pages.json + manifest.json + package.json
  → 你按模板创建文件

原生模块（Claude 编写）：
  "开始写 Kotlin 原生模块"
  → 我创建 app/ 目录 + 所有 .kt 文件
  → 你集成到 uni-app 项目

联调测试：
  "开始联调"
  → 我帮你排查蓝牙 + 原生桥接问题
```

---

## 十、与老方案的关系

| 文档 | 方案 | 状态 |
|------|------|------|
| `docs/android-port-plan.md` | 纯 Kotlin + Compose 完整方案 | 保留，技术参考 |
| `docs/android-build-plan.md` | 纯 Kotlin 项目搭建计划 | 保留，原生模块参考 |
| **本文档** | **uni-app + Kotlin 混合方案** | **执行方案** |

> 本文档中的 Kotlin 原生模块代码参考了 `android-port-plan.md` 的技术设计，两个方案的蓝牙配置逻辑完全相同。
