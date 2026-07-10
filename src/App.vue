<script>
import store from './store'

export default {
  onLaunch() {
    console.log('蓝牙歌词显示器 App 启动')
    // 从本地存储加载设置
    store.dispatch('init')
  },
  onShow() {
    console.log('App Show')
  },
  onHide() {
    console.log('App Hide')
  }
}
</script>

<style>
/* 全局样式 */
page {
  background-color: #000000;
  color: #ffffff;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
}

/* 隐藏滚动条 */
::-webkit-scrollbar {
  display: none;
}

/* 禁止文本选中（歌词屏场景） */
view, text {
  -webkit-user-select: none;
  user-select: none;
}
</style>
