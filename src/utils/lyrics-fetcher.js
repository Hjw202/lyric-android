/**
 * 歌词 API 请求模块
 * 对应 Python: lyrics_fetcher.py → search() + fetch_lrc()
 * 使用网易云音乐 API
 */

/**
 * 搜索歌曲
 * @param {string} title - 歌曲名
 * @param {string} artist - 歌手名
 * @returns {Promise<Object|null>} 歌曲信息
 */
export async function searchSong(title, artist) {
  const keywords = `${title} ${artist}`

  try {
    const res = await uni.request({
      url: 'http://music.163.com/api/search/get',
      method: 'GET',
      data: {
        keywords,
        type: 1,
        limit: 5
      }
    })

    const songs = res.data?.result?.songs
    if (!songs || songs.length === 0) return null

    // 优先匹配 title + artist 都一致的
    const exact = songs.find(s =>
      s.name === title &&
      s.artists.some(a => a.name === artist)
    )

    return exact || songs[0]
  } catch (e) {
    console.error('搜索歌曲失败:', e)
    return null
  }
}

/**
 * 获取 LRC 歌词
 * @param {number} songId - 歌曲 ID
 * @returns {Promise<string>} LRC 格式文本
 */
export async function fetchLrc(songId) {
  try {
    const res = await uni.request({
      url: `http://music.163.com/api/song/lyric?id=${songId}&lv=1`,
      method: 'GET'
    })

    return res.data?.lrc?.lyric || ''
  } catch (e) {
    console.error('获取歌词失败:', e)
    return ''
  }
}

/**
 * 完整流程：搜索 + 获取歌词
 * @param {string} title - 歌曲名
 * @param {string} artist - 歌手名
 * @returns {Promise<{song: Object, lrc: string}|null>}
 */
export async function getLyrics(title, artist) {
  const song = await searchSong(title, artist)
  if (!song) return null

  const lrc = await fetchLrc(song.id)
  return { song, lrc }
}
