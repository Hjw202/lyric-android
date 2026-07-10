<template>
  <view class="song-info-bar">
    <view class="song-details">
      <text class="song-title">{{ title || '等待播放...' }}</text>
      <text class="song-artist">{{ artist || '' }}</text>
    </view>
    <view class="play-status">
      <text v-if="isPlaying" class="status-icon playing">▶</text>
      <text v-else class="status-icon paused">⏸</text>
    </view>
  </view>
</template>

<script>
export default {
  props: {
    title: { type: String, default: '' },
    artist: { type: String, default: '' },
    isPlaying: { type: Boolean, default: false }
  }
}
</script>

<style scoped>
.song-info-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 30rpx 40rpx;
  background-color: rgba(0, 0, 0, 0.8);
  border-bottom: 1rpx solid rgba(255, 255, 255, 0.1);
}

.song-details {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.song-title {
  font-size: 36rpx;
  font-weight: bold;
  color: #FFFFFF;
}

.song-artist {
  font-size: 28rpx;
  color: #CCCCCC;
}

.play-status {
  display: flex;
  align-items: center;
}

.status-icon {
  font-size: 48rpx;
}

.playing {
  color: #1DB954;
}

.paused {
  color: #CCCCCC;
}
</style>
