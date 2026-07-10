# 蓝牙歌词显示器 - Android 版

> 手机蓝牙连接 Android 板子，播放音乐同时显示歌词

## 项目架构

```
lyric-android/
├─ lyric-android/               uni-app 前端项目（Vue 3）
│   ├─ src/
│   │   ├─ pages/               页面组件
│   │   ├─ components/          公共组件
│   │   ├─ utils/               工具函数
│   │   └─ store/               状态管理
│   └─ bluetooth-config/        蓝牙配置文件
│
├─ app/                         Kotlin 原生模块
│   └─ src/main/java/
│       └─ com/lyric/app/
│           ├─ LyricNativeService.kt     前台服务
│           ├─ A2dpSinkManager.kt        A2DP Sink 管理
│           ├─ MediaPlayerReader.kt      D-Bus 歌曲读取
│           └─ PulseAudioManager.kt      音量控制
│
└─ scripts/
    └─ install.sh               一键部署脚本
```

## 快速开始

### 1. 前端开发（uni-app）

```bash
cd lyric-android

# 安装依赖
npm install

# 开发模式
npm run dev:h5

# 构建 Android APK
npm run build:app
```

### 2. 部署蓝牙配置

```bash
# 连接 Android 板子
adb push scripts/install.sh /data/local/tmp/
adb shell "chmod +x /data/local/tmp/install.sh"
adb shell "su -c /data/local/tmp/install.sh"
```

### 3. 安装 App

```bash
# 构建 APK 后安装
adb install dist/build/app.apk
```

## 技术栈

| 层级 | 技术 | 说明 |
|------|------|------|
| UI 层 | Vue 3 + uni-app | 前端框架 |
| 业务逻辑 | JavaScript | LRC 解析、歌词同步 |
| 原生桥接 | Native.js | 调用 Kotlin 服务 |
| 蓝牙层 | Kotlin | A2DP Sink + D-Bus |
| 系统层 | BlueZ + PulseAudio | Linux 蓝牙栈 |

## 核心模块

### 前端模块（Vue）

- `utils/lrc-parser.js` - LRC 歌词解析
- `utils/lyrics-fetcher.js` - 网易云 API 请求
- `utils/lyric-sync.js` - 歌词同步算法
- `utils/bluetooth-bridge.js` - 蓝牙原生桥接
- `utils/websocket-manager.js` - WebSocket 管理

### 原生模块（Kotlin）

- `A2dpSinkManager.kt` - 蓝牙音箱配置
- `MediaPlayerReader.kt` - D-Bus 歌曲信息读取
- `PulseAudioManager.kt` - 音量控制
- `LyricNativeService.kt` - 前台服务

## 系统要求

- Android 8.0+ (API 26+)
- Root 权限（必须）
- Bluetooth 4.0+
- HDMI 输出（接屏幕）

## 硬件推荐

| 板子 | 价格 | 说明 |
|------|------|------|
| Orange Pi 3B | ￥150 | 首选，官方 Android 镜像 |
| Orange Pi Zero 3 | ￥130 | 体积小巧 |
| 闲鱼 Android 盒子 | ￥30-80 | 最便宜，需测试兼容性 |

## 工作流程

```
1. 手机蓝牙配对连接 Android 板子
2. 手机播放音乐 → 蓝牙音频传输到板子
3. 板子 BlueZ 接收音频 → PulseAudio 播放
4. D-Bus 读取歌曲信息（Title/Artist）
5. 调用网易云 API 获取 LRC 歌词
6. 二分查找匹配当前播放位置
7. UI 显示歌词滚动 + 高亮
```

## 开发计划

详见 [android-hybrid-plan.md](../docs/android-hybrid-plan.md)

## 许可证

MIT License
