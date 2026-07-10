<template>
  <view class="settings-page">
    <view class="settings-header">
      <text class="settings-title">设置</text>
      <text class="back-btn" @click="goBack">返回</text>
    </view>

    <scroll-view class="settings-scroll" scroll-y>
      <!-- 字体大小 -->
      <view class="setting-item">
        <text class="setting-label">字体大小</text>
        <view class="setting-control">
          <slider
            :value="settings.fontSize"
            :min="16"
            :max="48"
            :step="2"
            @change="onFontSizeChange"
            activeColor="#1DB954"
            style="width: 100%;"
          />
          <text class="setting-value">{{ settings.fontSize }}px</text>
        </view>
      </view>

      <!-- 行间距 -->
      <view class="setting-item">
        <text class="setting-label">行间距</text>
        <view class="setting-control">
          <slider
            :value="settings.lineHeight"
            :min="1.2"
            :max="3.0"
            :step="0.1"
            @change="onLineHeightChange"
            activeColor="#1DB954"
            style="width: 100%;"
          />
          <text class="setting-value">{{ settings.lineHeight }}</text>
        </view>
      </view>

      <!-- 字体颜色 -->
      <view class="setting-item">
        <text class="setting-label">字体颜色</text>
        <view class="color-options">
          <view
            v-for="color in fontColors"
            :key="color"
            class="color-dot"
            :style="{ backgroundColor: color }"
            :class="{ active: settings.fontColor === color }"
            @click="onFontColorChange(color)"
          />
        </view>
      </view>

      <!-- 高亮颜色 -->
      <view class="setting-item">
        <text class="setting-label">高亮颜色</text>
        <view class="color-options">
          <view
            v-for="color in highlightColors"
            :key="color"
            class="color-dot"
            :style="{ backgroundColor: color }"
            :class="{ active: settings.activeColor === color }"
            @click="onActiveColorChange(color)"
          />
        </view>
      </view>

      <!-- 背景颜色 -->
      <view class="setting-item">
        <text class="setting-label">背景颜色</text>
        <view class="color-options">
          <view
            v-for="color in bgColors"
            :key="color"
            class="color-dot"
            :style="{ backgroundColor: color }"
            :class="{ active: settings.bgColor === color }"
            @click="onBgColorChange(color)"
          />
        </view>
      </view>

      <!-- 蓝牙状态 -->
      <view class="setting-item">
        <text class="setting-label">蓝牙状态</text>
        <view class="bluetooth-status">
          <text :class="bluetoothConnected ? 'connected' : 'disconnected'">
            {{ bluetoothConnected ? '已连接' : '未连接' }}
          </text>
          <text v-if="deviceName" class="device-name">{{ deviceName }}</text>
        </view>
      </view>

      <!-- 启用 A2DP Sink -->
      <view class="setting-item">
        <text class="setting-label">启用蓝牙音箱模式</text>
        <switch
          :checked="a2dpEnabled"
          @change="toggleA2dp"
          color="#1DB954"
        />
      </view>
    </scroll-view>
  </view>
</template>

<script>
import { ref, computed } from 'vue'
import { useStore } from 'vuex'
import * as bt from '@/utils/bluetooth-bridge'

export default {
  setup() {
    const store = useStore()
    const settings = computed(() => store.state.settings)
    const bluetoothConnected = computed(() => store.state.bluetoothConnected)
    const deviceName = ref('')
    const a2dpEnabled = ref(false)

    // 颜色选项
    const fontColors = ['#FFFFFF', '#F0F0F0', '#CCCCCC', '#FFD700', '#00FF00', '#FF6B6B']
    const highlightColors = ['#1DB954', '#FFD700', '#FF6B6B', '#4ECDC4', '#45B7D1', '#96CEB4']
    const bgColors = ['#000000', '#1A1A1A', '#2D2D2D', '#0D1117', '#1E1E2E', '#282A36']

    function onFontSizeChange(e) {
      store.commit('UPDATE_SETTINGS', { fontSize: e.detail.value })
    }

    function onLineHeightChange(e) {
      store.commit('UPDATE_SETTINGS', { lineHeight: e.detail.value })
    }

    function onFontColorChange(color) {
      store.commit('UPDATE_SETTINGS', { fontColor: color })
    }

    function onActiveColorChange(color) {
      store.commit('UPDATE_SETTINGS', { activeColor: color })
    }

    function onBgColorChange(color) {
      store.commit('UPDATE_SETTINGS', { bgColor: color })
    }

    function toggleA2dp(e) {
      const enabled = e.detail.value
      a2dpEnabled.value = enabled
      // #ifdef APP-PLUS
      if (enabled) {
        bt.enableA2dpSink()
      } else {
        bt.disableA2dpSink()
      }
      // #endif
    }

    function goBack() {
      uni.navigateBack()
    }

    // 初始化蓝牙状态
    async function checkBluetooth() {
      try {
        const status = await bt.getBluetoothStatus()
        store.commit('SET_BLUETOOTH_CONNECTED', status === 'connected')
      } catch (e) {}
    }

    // #ifdef APP-PLUS
    checkBluetooth()
    // #endif

    return {
      settings,
      bluetoothConnected,
      deviceName,
      a2dpEnabled,
      fontColors,
      highlightColors,
      bgColors,
      onFontSizeChange,
      onLineHeightChange,
      onFontColorChange,
      onActiveColorChange,
      onBgColorChange,
      toggleA2dp,
      goBack
    }
  }
}
</script>

<style scoped>
.settings-page {
  min-height: 100vh;
  background-color: #0D1117;
}

.settings-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 40rpx;
  border-bottom: 1rpx solid rgba(255, 255, 255, 0.1);
}

.settings-title {
  font-size: 40rpx;
  font-weight: bold;
  color: #FFFFFF;
}

.back-btn {
  font-size: 32rpx;
  color: #1DB954;
}

.settings-scroll {
  padding: 20rpx 40rpx;
}

.setting-item {
  padding: 30rpx 0;
  border-bottom: 1rpx solid rgba(255, 255, 255, 0.05);
}

.setting-label {
  font-size: 30rpx;
  color: #CCCCCC;
  margin-bottom: 20rpx;
  display: block;
}

.setting-control {
  display: flex;
  align-items: center;
}

.setting-value {
  font-size: 28rpx;
  color: #1DB954;
  margin-left: 20rpx;
  min-width: 80rpx;
}

.color-options {
  display: flex;
  gap: 20rpx;
  flex-wrap: wrap;
}

.color-dot {
  width: 60rpx;
  height: 60rpx;
  border-radius: 50%;
  border: 4rpx solid transparent;
}

.color-dot.active {
  border-color: #FFFFFF;
  transform: scale(1.1);
}

.bluetooth-status {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.connected {
  color: #44FF44;
}

.disconnected {
  color: #FF4444;
}

.device-name {
  font-size: 28rpx;
  color: #CCCCCC;
}
</style>
