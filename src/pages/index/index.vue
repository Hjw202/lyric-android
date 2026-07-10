<template>
  <view class="lyric-page">
    <!-- 顶部：歌曲信息栏 -->
    <SongInfoBar
      :title="store.state.song.title"
      :artist="store.state.song.artist"
      :is-playing="store.state.isPlaying"
    />

    <!-- 歌词列表 -->
    <scroll-view
      class="lyric-scroll"
      scroll-y
      :scroll-top="scrollTop"
      scroll-with-animation
      :style="{ backgroundColor: store.state.settings.bgColor }"
    >
      <view class="lyric-container">
        <LyricLine
          v-for="(line, index) in store.state.lyrics"
          :key="index"
          :text="line.text"
          :is-active="index === store.state.currentLine"
          :font-size="store.state.settings.fontSize"
          :active-color="store.state.settings.activeColor"
          :font-color="store.state.settings.fontColor"
          :line-height="store.state.settings.lineHeight"
        />
      </view>
    </scroll-view>

    <!-- 底部：控制栏 -->
    <view class="control-bar">
      <VolumeControl />
      <view class="status-info">
        <text class="status-text" :class="{ connected: store.state.bluetoothConnected }">
          {{ store.state.bluetoothConnected ? '已连接' : '未连接' }}
        </text>
      </view>
    </view>

    <!-- 设置按钮 -->
    <view class="settings-btn" @tap="goSettings">
      <text class="settings-icon">⚙</text>
    </view>
  </view>
</template>

<script>
import { ref, watch } from 'vue'
import { onUnload } from '@dcloudio/uni-app'
import { useStore } from 'vuex'
import { parseLrc } from '@/utils/lrc-parser'
import { getLyrics } from '@/utils/lyrics-fetcher'
import { findCurrentLine } from '@/utils/lyric-sync'
import * as bt from '@/utils/bluetooth-bridge'
import SongInfoBar from '@/components/SongInfoBar.vue'
import LyricLine from '@/components/LyricLine.vue'
import VolumeControl from '@/components/VolumeControl.vue'

export default {
  components: { SongInfoBar, LyricLine, VolumeControl },

  setup() {
    const store = useStore()
    const scrollTop = ref(0)
    let syncTimer = null

    // 同步播放位置
    function syncPosition() {
      const position = bt.getPosition()
      if (position > 0 && store.state.lyrics.length > 0) {
        const line = findCurrentLine(store.state.lyrics, position)
        if (line !== store.state.currentLine) {
          store.commit('SET_CURRENT_LINE', line)
          scrollToLine(line)
        }
      }
    }

    // 滚动到当前行（居中显示）
    function scrollToLine(index) {
      const systemInfo = uni.getSystemInfoSync()
      const lineHeight = store.state.settings.fontSize * store.state.settings.lineHeight
      const screenCenter = systemInfo.windowHeight / 2
      scrollTop.value = index * lineHeight - screenCenter + lineHeight
    }

    // 歌曲变化时获取歌词
    async function onSongChanged(title, artist) {
      if (!title) return
      const result = await getLyrics(title, artist)
      if (result && result.lrc) {
        store.commit('SET_LYRICS', parseLrc(result.lrc))
      }
    }

    // 监听歌曲变化
    watch(
      () => [store.state.song.title, store.state.song.artist],
      ([title, artist]) => onSongChanged(title, artist)
    )

    // 监听蓝牙连接状态
    watch(
      () => store.state.bluetoothConnected,
      (connected) => {
        if (connected) {
          syncTimer = setInterval(syncPosition, 200)
        } else {
          if (syncTimer) clearInterval(syncTimer)
        }
      }
    )

    // 页面挂载时初始化
    // 轮询播放状态（Native.js 调用是同步的，直接轮询最可靠）
    let statusTimer = null
    let lastTitle = ''

    function pollTrackInfo() {
      const info = bt.getTrackInfo()
      if (info.title && info.title !== lastTitle) {
        lastTitle = info.title
        store.commit('SET_SONG', {
          title: info.title,
          artist: info.artist,
          album: info.album
        })
        store.commit('SET_PLAYING', info.status === 'Playing')
      }
      // 持续更新播放位置
      const pos = bt.getPosition()
      if (pos > 0) {
        store.commit('SET_POSITION', pos)
      }
    }

    // 蓝牙状态轮询
    function pollBluetoothStatus() {
      const status = bt.getBluetoothStatus()
      store.commit('SET_BLUETOOTH_CONNECTED', status === 'connected')
    }

    // #ifdef APP-PLUS
    // 启动轮询（每秒检查一次）
    pollTrackInfo()
    pollBluetoothStatus()
    statusTimer = setInterval(() => {
      pollTrackInfo()
      pollBluetoothStatus()
    }, 1000)
    // #endif

    // 页面卸载时清理定时器
    onUnload(() => {
      if (syncTimer) clearInterval(syncTimer)
      if (statusTimer) clearInterval(statusTimer)
    })

    return {
      store,
      scrollTop,
      goSettings: () => uni.navigateTo({ url: '/pages/settings/settings' })
    }
  }
}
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
  overflow: hidden;
}

.lyric-container {
  padding: 60rpx 40rpx;
  min-height: 100vh;
}

.control-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 40rpx;
  background-color: rgba(0, 0, 0, 0.8);
  border-top: 1rpx solid rgba(255, 255, 255, 0.1);
}

.status-info {
  display: flex;
  align-items: center;
}

.status-text {
  font-size: 24rpx;
  color: #ff4444;
}

.status-text.connected {
  color: #44ff44;
}

.settings-btn {
  position: fixed;
  right: 30rpx;
  bottom: 120rpx;
  width: 80rpx;
  height: 80rpx;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.1);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.settings-icon {
  font-size: 40rpx;
  color: rgba(255, 255, 255, 0.5);
}
</style>
