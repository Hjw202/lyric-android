/**
 * 歌词同步算法
 * 对应 Python: lyric_sync.py → find_line()
 * 二分查找匹配当前播放位置对应的歌词行
 */

/**
 * 二分查找当前歌词行
 * @param {Array<{timeMs: number, text: string}>} lines - 排序后的歌词行
 * @param {number} positionMs - 播放位置（毫秒）
 * @returns {number} 当前行索引，-1 表示无匹配
 */
export function findCurrentLine(lines, positionMs) {
  if (!lines || lines.length === 0) return -1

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

/**
 * 获取下一行歌词
 * @param {Array} lines - 歌词行
 * @param {number} currentIndex - 当前行索引
 * @returns {Object|null} 下一行歌词
 */
export function getNextLine(lines, currentIndex) {
  if (currentIndex < lines.length - 1) {
    return lines[currentIndex + 1]
  }
  return null
}

/**
 * 获取上一行歌词
 * @param {Array} lines - 歌词行
 * @param {number} currentIndex - 当前行索引
 * @returns {Object|null} 上一行歌词
 */
export function getPrevLine(lines, currentIndex) {
  if (currentIndex > 0) {
    return lines[currentIndex - 1]
  }
  return null
}
