/**
 * 蓝牙原生桥接模块
 *
 * 通过 Native.js (plus.android) 直接调用 Kotlin 原生服务。
 * 所有蓝牙底层操作通过此模块。
 *
 * 注意：仅在 APP-PLUS 环境下生效，H5/小程序环境返回降级值。
 */

let cachedService = null

/**
 * 获取原生服务实例
 *
 * 通过 Native.js 反射获取已运行的 LyricNativeService 实例。
 * 先启动服务，再通过 ActivityManager 获取正在运行的 Service。
 */
function getService() {
  // #ifdef APP-PLUS
  if (cachedService) return cachedService

  try {
    const main = plus.android.runtimeMainActivity()
    const Context = plus.android.importClass('android.content.Context')

    // 启动服务
    const Intent = plus.android.importClass('android.content.Intent')
    const intent = new Intent()
    intent.setClassName(main, 'com.lyric.app.LyricNativeService')
    main.startService(intent)

    // 通过 ActivityManager 获取运行中的服务（需要等服务启动）
    const AM = plus.android.importClass('android.app.ActivityManager')
    const am = main.getSystemService(Context.ACTIVITY_SERVICE)
    const runningServices = am.getRunningServices(100)

    for (let i = 0; i < runningServices.size(); i++) {
      const info = runningServices.get(i)
      if (info.service.getClassName() === 'com.lyric.app.LyricNativeService') {
        // 通过 Binder 获取服务实例
        const binder = info.service
        cachedService = plus.android.newObject('com.lyric.app.LyricNativeService$LocalBinder', 'getService', binder)
        console.log('[BT] 获取原生服务成功')
        return cachedService
      }
    }

    console.warn('[BT] 服务尚未启动，等待...')
  } catch (e) {
    console.error('[BT] 获取原生服务失败:', e)
  }
  // #endif
  return null
}

/**
 * 启用 A2DP Sink（蓝牙音箱模式）
 * @returns {boolean} 是否成功
 */
export function enableA2dpSink() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.enableA2dpSink()
  // #endif
  console.log('[BT] A2DP Sink 启用（非 APP 环境）')
  return false
}

/**
 * 禁用 A2DP Sink
 */
export function disableA2dpSink() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.disableA2dpSink()
  // #endif
  return false
}

/**
 * 获取歌曲信息
 * @returns {{ title: string, artist: string, album: string, position: number, duration: number, status: string }}
 */
export function getTrackInfo() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) {
    const info = service.getTrackInfo()
    return {
      title: info.title || '',
      artist: info.artist || '',
      album: info.album || '',
      position: info.position || 0,
      duration: info.duration || 0,
      status: info.status || 'Stopped'
    }
  }
  // #endif
  return { title: '', artist: '', album: '', position: 0, duration: 0, status: 'Stopped' }
}

/**
 * 获取播放位置
 * @returns {number} 毫秒
 */
export function getPosition() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getTrackPosition()
  // #endif
  return 0
}

/**
 * 获取播放状态
 * @returns {string} Playing / Paused / Stopped
 */
export function getPlaybackStatus() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getPlaybackStatus()
  // #endif
  return 'Stopped'
}

/**
 * 获取蓝牙连接状态
 * @returns {string} connected / disconnected
 */
export function getBluetoothStatus() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getBluetoothStatus()
  // #endif
  return 'disconnected'
}

/**
 * 获取已连接设备名称
 * @returns {string|null}
 */
export function getConnectedDevice() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getConnectedDevice()
  // #endif
  return null
}

/**
 * 播放/暂停切换
 */
export function togglePlayPause() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.togglePlayPause()
  // #endif
  return false
}

/**
 * 下一曲
 */
export function nextTrack() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.nextTrack()
  // #endif
  return false
}

/**
 * 上一曲
 */
export function previousTrack() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.previousTrack()
  // #endif
  return false
}

/**
 * 获取音量
 * @returns {number} 0-100
 */
export function getVolume() {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) return service.getVolume()
  // #endif
  return 50
}

/**
 * 设置音量
 * @param {number} level - 0-100
 */
export function setVolume(level) {
  // #ifdef APP-PLUS
  const service = getService()
  if (service) service.setVolume(level)
  // #endif
}
