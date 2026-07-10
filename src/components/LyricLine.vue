<template>
  <view
    class="lyric-line"
    :class="{ active: isActive }"
    :style="lineStyle"
  >
    {{ text }}
  </view>
</template>

<script>
import { computed } from 'vue'

export default {
  props: {
    text: { type: String, default: '' },
    isActive: { type: Boolean, default: false },
    fontSize: { type: Number, default: 24 },
    activeColor: { type: String, default: '#1DB954' },
    fontColor: { type: String, default: '#FFFFFF' },
    lineHeight: { type: Number, default: 1.8 }
  },

  setup(props) {
    const lineStyle = computed(() => ({
      fontSize: props.isActive
        ? `${props.fontSize * 1.2}px`
        : `${props.fontSize}px`,
      color: props.isActive ? props.activeColor : props.fontColor,
      opacity: props.isActive ? 1 : 0.4,
      lineHeight: props.lineHeight
    }))

    return { lineStyle }
  }
}
</script>

<style scoped>
.lyric-line {
  padding: 20rpx 0;
  text-align: center;
  transition: all 0.3s ease;
  word-break: break-all;
}

.lyric-line.active {
  font-weight: bold;
  transform: scale(1.05);
}
</style>
