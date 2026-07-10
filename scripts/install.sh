#!/bin/bash

# 蓝牙歌词显示器 - Android 板子安装脚本
# 使用方法: adb push install.sh /data/local/tmp/ && adb shell "chmod +x /data/local/tmp/install.sh && su -c /data/local/tmp/install.sh"

set -e

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
BLUETOOTH_CONFIG="$SCRIPT_DIR/bluetooth-config"

echo "=== 蓝牙歌词显示器安装脚本 ==="
echo ""

# 检查 Root 权限
if ! id -u >/dev/null 2>&1; then
    echo "错误: 需要 Root 权限执行"
    echo "请使用: su -c $0"
    exit 1
fi

# 检查蓝牙配置文件
if [ ! -d "$BLUETOOTH_CONFIG" ]; then
    echo "错误: 找不到 bluetooth-config 目录"
    echo "请确保在项目根目录执行此脚本"
    exit 1
fi

echo "[1/4] 部署蓝牙配置文件..."
cp "$BLUETOOTH_CONFIG/main.conf" /system/etc/bluetooth/main.conf
cp "$BLUETOOTH_CONFIG/bt_profile.conf" /system/etc/bluetooth/bt_profile.conf
chmod 644 /system/etc/bluetooth/main.conf
chmod 644 /system/etc/bluetooth/bt_profile.conf
echo "      ✓ 蓝牙配置已部署"

echo "[2/4] 配置 PulseAudio..."
if [ -f "$BLUETOOTH_CONFIG/pulseaudio-bluetooth.pa" ]; then
    mkdir -p /etc/pulse
    cp "$BLUETOOTH_CONFIG/pulseaudio-bluetooth.pa" /etc/pulse/default.pa.d/
    echo "      ✓ PulseAudio 蓝牙模块已配置"
else
    echo "      ⚠ 跳过 PulseAudio 配置"
fi

echo "[3/4] 重启蓝牙服务..."
svc bluetooth disable 2>/dev/null || true
sleep 2
svc bluetooth enable 2>/dev/null || true
echo "      ✓ 蓝牙服务已重启"

echo "[4/4] 启动 PulseAudio..."
pulseaudio --kill 2>/dev/null || true
sleep 1
pulseaudio --start --daemonize=true 2>/dev/null || true
pactl load-module module-bluetooth-discover 2>/dev/null || true
pactl load-module module-bluetooth-policy 2>/dev/null || true
echo "      ✓ PulseAudio 已启动"

echo ""
echo "=== 安装完成 ==="
echo ""
echo "下一步操作："
echo "1. 手机蓝牙设置中搜索设备"
echo "2. 找到 'Android A2DP Sink' 并配对"
echo "3. 配对成功后，手机播放音乐将通过板子播放"
echo "4. 打开歌词显示器 App 查看歌词"
echo ""
echo "测试蓝牙连接："
echo "  bluetoothctl devices          # 查看已配对设备"
echo "  bluetoothctl info <MAC>       # 查看设备信息"
echo ""
echo "测试音频输出："
echo "  pactl list sinks short        # 查看音频输出设备"
echo ""
