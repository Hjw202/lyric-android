#!/system/bin/sh

# 蓝牙音箱模式初始化脚本
# 需要 Root 权限执行

echo "=== 初始化蓝牙音箱模式 ==="

# 1. 创建 A2DP Sink Profile
echo "配置 A2DP Sink..."
mkdir -p /system/etc/bluetooth
cat > /system/etc/bluetooth/bt_profile.conf << 'EOF'
[A2dpSink]
Name = A2DP Sink
Enable = true
EOF

# 2. 修改主配置
echo "修改蓝牙主配置..."
if grep -q "Class = 0x200420" /system/etc/bluetooth/main.conf; then
    sed -i 's/Class = 0x200420/Class = 0x200428/' /system/etc/bluetooth/main.conf
    echo "已更新设备类型"
else
    echo "设备类型已配置或文件不存在"
fi

# 3. 重启蓝牙服务
echo "重启蓝牙服务..."
svc bluetooth disable
sleep 2
svc bluetooth enable

# 4. 启动 PulseAudio
echo "启动 PulseAudio..."
pulseaudio --start --daemonize=true 2>/dev/null || true

# 5. 加载蓝牙音频模块
echo "加载蓝牙音频模块..."
pactl load-module module-bluetooth-discover 2>/dev/null || true
pactl load-module module-bluetooth-policy 2>/dev/null || true

echo "=== 蓝牙音箱模式初始化完成 ==="
echo "请在手机上搜索并配对此设备"
