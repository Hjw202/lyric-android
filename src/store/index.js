import { createStore } from 'vuex'

const store = createStore({
  state() {
    return {
      // 当前歌曲
      song: {
        title: '',
        artist: '',
        album: ''
      },

      // 歌词数据
      lyrics: [],           // [{ timeMs, text }, ...]
      currentLine: -1,      // 当前行索引

      // 播放状态
      isPlaying: false,
      position: 0,          // 播放位置（毫秒）

      // 蓝牙状态
      bluetoothConnected: false,
      deviceName: '',

      // 设置
      settings: {
        fontSize: 24,
        fontColor: '#FFFFFF',
        bgColor: '#000000',
        activeColor: '#1DB954',
        lineHeight: 1.8
      }
    }
  },

  mutations: {
    // 设置歌曲信息
    SET_SONG(state, song) {
      state.song = {
        title: song.title || '',
        artist: song.artist || '',
        album: song.album || ''
      }
    },

    // 设置歌词
    SET_LYRICS(state, lyrics) {
      state.lyrics = lyrics
      state.currentLine = -1  // 重置当前行
    },

    // 设置当前行
    SET_CURRENT_LINE(state, index) {
      state.currentLine = index
    },

    // 设置播放状态
    SET_PLAYING(state, isPlaying) {
      state.isPlaying = isPlaying
    },

    // 设置播放位置
    SET_POSITION(state, position) {
      state.position = position
    },

    // 设置蓝牙连接状态
    SET_BLUETOOTH_CONNECTED(state, connected) {
      state.bluetoothConnected = connected
    },

    // 设置蓝牙设备名
    SET_DEVICE_NAME(state, name) {
      state.deviceName = name
    },

    // 更新设置
    UPDATE_SETTINGS(state, settings) {
      state.settings = { ...state.settings, ...settings }
      // 持久化到本地存储
      uni.setStorageSync('lyric_settings', JSON.stringify(state.settings))
    },

    // 从本地存储加载设置
    LOAD_SETTINGS(state) {
      try {
        const saved = uni.getStorageSync('lyric_settings')
        if (saved) {
          state.settings = { ...state.settings, ...JSON.parse(saved) }
        }
      } catch (e) {
        console.error('加载设置失败:', e)
      }
    }
  },

  actions: {
    // 初始化
    init({ commit }) {
      commit('LOAD_SETTINGS')
    },

    // 歌曲变化
    onSongChanged({ commit }, song) {
      commit('SET_SONG', song)
    },

    // 歌词加载完成
    onLyricsLoaded({ commit }, lyrics) {
      commit('SET_LYRICS', lyrics)
    },

    // 播放位置更新
    onPositionUpdate({ commit }, position) {
      commit('SET_POSITION', position)
    }
  },

  getters: {
    // 当前歌词文本
    currentLineText(state) {
      if (state.currentLine >= 0 && state.currentLine < state.lyrics.length) {
        return state.lyrics[state.currentLine].text
      }
      return ''
    },

    // 歌词总行数
    totalLines(state) {
      return state.lyrics.length
    },

    // 是否有歌词
    hasLyrics(state) {
      return state.lyrics.length > 0
    }
  }
})

export default store
