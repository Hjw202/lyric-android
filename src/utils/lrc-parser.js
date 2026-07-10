/**
 * LRC 歌词解析器
 * 对应 Python: lrc_parser.py → parse_lrc()
 */

/**
 * 解析 LRC 格式歌词文本
 * @param {string} lrcText - LRC 格式文本
 * @returns {Array<{timeMs: number, text: string}>} 排序后的歌词行
 */
export function parseLrc(lrcText) {
  if (!lrcText) return []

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

  // 按时间戳排序
  return lines.sort((a, b) => a.timeMs - b.timeMs)
}

/**
 * 格式化时间戳为 mm:ss.xx
 * @param {number} timeMs - 毫秒时间戳
 * @returns {string} 格式化后的时间字符串
 */
export function formatTime(timeMs) {
  const min = Math.floor(timeMs / 60000)
  const sec = Math.floor((timeMs % 60000) / 1000)
  const ms = Math.floor((timeMs % 1000) / 10)

  return `${min.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}.${ms.toString().padStart(2, '0')}`
}
