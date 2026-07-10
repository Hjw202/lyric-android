<template>
  <view class="volume-control">
    <text class="volume-icon" @click="decreaseVolume">🔊</text>
    <slider
      :value="volume"
      :min="0"
      :max="100"
      :step="5"
      @change="onVolumeChange"
      activeColor="#1DB954"
      style="width: 200rpx;"
    />
    <text class="volume-value">{{ volume }}%</text>
  </view>
</template>

<script>
import { ref } from 'vue'
import * as bt from '@/utils/bluetooth-bridge'

export default {
  setup() {
    const volume = ref(50)

    // 初始化音量
    const initVolume = () => {
      // #ifdef APP-PLUS
      volume.value = bt.getVolume()
      // #endif
    }

    const onVolumeChange = (e) => {
      const newVolume = e.detail.value
      volume.value = newVolume
      // #ifdef APP-PLUS
      bt.setVolume(newVolume)
      // #endif
    }

    const decreaseVolume = () => {
      if (volume.value > 0) {
        volume.value = Math.max(0, volume.value - 10)
        // #ifdef APP-PLUS
        bt.setVolume(volume.value)
        // #endif
      }
    }

    initVolume()

    return {
      volume,
      onVolumeChange,
      decreaseVolume
    }
  }
}
</script>

<style scoped>
.volume-control {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.volume-icon {
  font-size: 36rpx;
}

.volume-value {
  font-size: 24rpx;
  color: #CCCCCC;
  min-width: 80rpx;
}
</style>
