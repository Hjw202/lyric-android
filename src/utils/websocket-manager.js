/**
 * WebSocket 管理模块
 * 支持局域网内其他设备访问歌词页面
 */

let wsSocket = null
let isConnected = false
let heartbeatTimer = null

/**
 * 连接 WebSocket 服务
 * @param {string} url - WebSocket 地址，如 ws://192.168.1.100:8080
 */
export function connect(url) {
  // #ifdef APP-PLUS
  wsSocket = uni.connectSocket({
    url,
    success: () => {
      console.log('WebSocket 连接中...')
    }
  })

  uni.onSocketOpen(() => {
    console.log('WebSocket 已连接')
    isConnected = true
    startHeartbeat()
  })

  uni.onSocketClose(() => {
    console.log('WebSocket 已断开')
    isConnected = false
    stopHeartbeat()
    // 自动重连
    setTimeout(() => connect(url), 3000)
  })

  uni.onSocketError((err) => {
    console.error('WebSocket 错误:', err)
  })
  // #endif
}

/**
 * 发送消息
 * @param {Object} data - 消息对象
 */
export function send(data) {
  if (!isConnected) return

  // #ifdef APP-PLUS
  uni.sendSocketMessage({
    data: JSON.stringify(data)
  })
  // #endif
}

/**
 * 接收消息回调
 * @param {Function} callback - 消息处理函数
 */
export function onMessage(callback) {
  // #ifdef APP-PLUS
  uni.onSocketMessage((res) => {
    try {
      const data = JSON.parse(res.data)
      callback(data)
    } catch (e) {
      console.error('解析 WebSocket 消息失败:', e)
    }
  })
  // #endif
}

/**
 * 开始心跳
 */
function startHeartbeat() {
  heartbeatTimer = setInterval(() => {
    send({ type: 'ping' })
  }, 30000) // 每 30 秒
}

/**
 * 停止心跳
 */
function stopHeartbeat() {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

/**
 * 断开连接
 */
export function disconnect() {
  stopHeartbeat()
  // #ifdef APP-PLUS
  uni.closeSocket()
  // #endif
  isConnected = false
}

/**
 * 广播歌曲变化
 * @param {string} title - 歌曲名
 * @param {string} artist - 歌手名
 */
export function broadcastSong(title, artist) {
  send({ type: 'song', title, artist })
}

/**
 * 广播歌词数据
 * @param {Array<string>} lines - 歌词行文本数组
 */
export function broadcastLyrics(lines) {
  send({ type: 'lyrics', lines })
}

/**
 * 广播当前行索引
 * @param {number} index - 行索引
 */
export function broadcastLine(index) {
  send({ type: 'line', index })
}

/**
 * 广播样式更新
 * @param {Object} data - 样式数据
 */
export function broadcastStyle(data) {
  send({ type: 'style', data })
}
