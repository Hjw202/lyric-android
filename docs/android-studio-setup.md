# Android Studio 安装与环境配置指南

> 基于当前项目 `lyric-android` 的构建需求编写，确保每一步都有据可依，无遗漏。

---

## 项目构建环境要求（先看这个）

| 依赖项 | 版本要求 | 说明 |
|--------|---------|------|
| **JDK** | **17** | `build.gradle.kts` 中 `jvmTarget = "17"` |
| **Android Gradle Plugin** | **8.2.2** | `libs.versions.toml` 中 `agp = "8.2.2"` |
| **Gradle** | **8.5** | `gradle-wrapper.properties` 指定 |
| **Kotlin** | **1.9.22** | `libs.versions.toml` 中 `kotlin = "1.9.22"` |
| **Android SDK** | **compileSdk 34** (Android 14) | `build.gradle.kts` 中 `compileSdk = 34` |
| **Min SDK** | **26** (Android 8.0) | `minSdk = 26` |
| **NDK** | 本项目暂不需要 | 无 C/C++ 原生代码 |

---

## 第一步：确认系统环境

### 1.1 确认操作系统

```
Windows 11 Home China
```

✅ 满足要求。

### 1.2 确认磁盘空间

Android Studio + SDK 最少需要 **15~20 GB** 空间：

| 组件 | 大约占用 |
|------|---------|
| Android Studio 安装包 | ~1 GB |
| Android Studio 安装后 | ~2 GB |
| Android SDK (compileSdk 34) | ~5 GB |
| Build Tools、Platform Tools | ~1 GB |
| 模拟器镜像（可选） | ~8 GB |
| Gradle 缓存 | ~3 GB |

> **建议**：如果 C 盘空间紧张，将 SDK 和模拟器安装到 D 盘。

---

## 第二步：安装 JDK 17

> Android Gradle Plugin 8.x 要求 JDK 17，不能用 JDK 11 或 JDK 21。

### 方式 A：通过 Android Studio 自带 JDK（推荐，最省心）

Android Studio 自带 JetBrains Runtime（JDK 17），安装完成后**不需要单独安装 JDK**。

路径示例：
```
C:\Program Files\Android\Android Studio\jbr
```

验证命令（安装 Android Studio 后执行）：
```powershell
& "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" -version
```

预期输出：
```
openjdk version "17.x.x" ...
```

### 方式 B：单独安装 JDK 17（如果你想系统级安装）

推荐 **Eclipse Temurin JDK 17**（免费，长期支持）：

1. 访问：https://adoptium.net/temurin/releases/?version=17
2. 选择：
   - **Operating System**: Windows
   - **Architecture**: x64
   - **Package Type**: JDK
   - **Version**: 17 (LTS)
3. 下载 `.msi` 安装包
4. 运行安装，勾选以下选项：
   - ✅ Add to PATH
   - ✅ Set JAVA_HOME variable
   - ✅ JavaSoft (Oracle) registry keys
5. 安装完成后打开新的 PowerShell 窗口验证：

```powershell
java -version
# 预期：openjdk version "17.x.x"

echo $env:JAVA_HOME
# 预期：C:\Program Files\Eclipse Adoptium\jdk-17.x.x-hotspot
```

---

## 第三步：下载 Android Studio

### 3.1 选择版本

本项目 AGP 版本为 **8.2.2**，对应最低 Android Studio 版本要求：

| Android Studio 版本 | 代号 | AGP 兼容性 | 推荐 |
|---------------------|------|-----------|------|
| **2023.2.1** | Iguana | AGP 8.2.x | ✅ 首选（精确匹配） |
| 2023.3.1 | Koala | AGP 8.3.x | ✅ 可用（向下兼容） |
| 2024.1.1 | Ladybug | AGP 8.4.x | ✅ 可用（向下兼容） |
| 2024.3.1 | Meerkat | AGP 8.7.x | ⚠️ 可用但可能有兼容提示 |

> **推荐安装最新稳定版**（如 Ladybug 或 Meerkat），AGP 向下兼容，不会有问题。

### 3.2 下载

官方下载地址：
```
https://developer.android.com/studio
```

文件名示例：
```
android-studio-2024.1.1.2-windows.exe   （约 1.1 GB）
```

> 国内网络慢可使用镜像：
> - 腾讯镜像：https://mirrors.cloud.tencent.com/AndroidSDK/

---

## 第四步：安装 Android Studio

### 4.1 运行安装程序

1. 双击下载的 `.exe` 文件
2. 点击 **Next**

### 4.2 选择安装组件

```
✅ Android Virtual Device    （勾选，即使你现在不用模拟器，以后可能需要）
```

其他默认即可，点击 **Next**。

### 4.3 选择安装路径

```
默认：C:\Program Files\Android\Android Studio
```

> **可自定义**，但路径中**不要有中文、空格或特殊字符**。

### 4.4 选择开始菜单文件夹

默认即可，点击 **Install**。

### 4.5 安装完成

- ✅ **Start Android Studio** → 勾选 → 点击 **Finish**

---

## 第五步：Android Studio 首次启动配置

### 5.1 导入设置

选择 **Do not import settings** → **OK**

### 5.2 Setup Wizard（关键步骤）

#### 选择安装类型
```
Standard（推荐）   ← 自动安装推荐的 SDK 组件
Custom（高级）     ← 可自定义 SDK 安装路径
```

**如果你的 C 盘空间不够（<20GB 可用），选 Custom：**

- SDK Location 改为：`D:\Android\SDK`（或其他非系统盘路径）

**如果 C 盘空间充足，直接选 Standard。**

#### 确认设置

Review Settings 页面会显示：
- SDK Folder 路径
- 将要下载的组件

点击 **Next → Finish** 开始下载。

### 5.6 等待组件下载（5~15分钟）

需要下载的组件：

| 组件 | 说明 |
|------|------|
| Android SDK Platform 34 | compileSdk 34 对应 |
| Android SDK Build-Tools 34.0.0 | 编译工具 |
| Android SDK Platform-Tools | adb 等调试工具 |
| Android Emulator（可选） | 模拟器 |
| Intel HAXM / Android Emulator Hypervisor Driver | 模拟器加速（可选） |

下载完成后点击 **Finish**。

---

## 第六步：配置 SDK（关键）

进入 Android Studio 后，打开 SDK Manager：

### 菜单路径
```
File → Settings → Languages & Frameworks → Android SDK
```

或工具栏图标（带向下箭头的蓝色方块）

### 6.1 SDK Platforms 标签页

确保安装：
```
✅ Android API 34 (UpsideDownCake)    ← compileSdk = 34
```

### 6.2 SDK Tools 标签页

确保以下项都被勾选安装：

```
✅ Android SDK Build-Tools 34         ← 编译所需
✅ Android SDK Command-line Tools     ← 命令行工具（gradle 需要）
✅ Android SDK Platform-Tools         ← adb 调试工具
✅ Android Emulator（可选）           ← 如果要跑模拟器
✅ Google USB Driver                  ← 真机调试需要
```

点击 **Apply** → 等待安装完成 → **OK**。

---

## 第七步：环境变量配置（可选但推荐）

如果你希望在 **CMD / PowerShell / Git Bash** 中直接使用 `adb`、`gradle` 等命令，需要配置环境变量。

### 7.1 打开环境变量设置

```powershell
# PowerShell 中打开（管理员权限）
Start-Process SystemPropertiesAdvanced
```

或：右键此电脑 → 属性 → 高级系统设置 → 环境变量

### 7.2 设置 ANDROID_HOME

在 **系统变量** 中新建：

```
变量名：ANDROID_HOME
变量值：C:\Users\复数前端张广治\AppData\Local\Android\Sdk
```

> 如果你在 Custom 安装时改了 SDK 路径，用你自己的路径。

### 7.3 设置 JAVA_HOME（如果单独装了 JDK）

```
变量名：JAVA_HOME
变量值：C:\Program Files\Eclipse Adoptium\jdk-17.x.x-hotspot
```

> 如果用 Android Studio 自带 JBR，这步可跳过，项目 Gradle 会自动找到。

### 7.4 更新 Path 变量

在 **系统变量** 中找到 `Path`，编辑，添加以下条目：

```
%ANDROID_HOME%\platform-tools
%ANDROID_HOME%\cmdline-tools\latest\bin
%ANDROID_HOME%\emulator
```

### 7.5 验证环境变量

**新开一个** PowerShell 窗口（必须新开，旧窗口不加载新变量）：

```powershell
# 验证 adb
adb version
# 预期：Android Debug Bridge version x.x.x

# 验证 SDK 路径
echo $env:ANDROID_HOME
# 预期：C:\Users\复数前端张广治\AppData\Local\Android\Sdk
```

---

## 第八步：生成 Gradle Wrapper 文件（关键！）

项目缺少 `gradlew` 和 `gradlew.bat`，需要生成：

### 方式 A：在 Android Studio 中打开项目（自动修复）

1. **File → Open** → 选择 `D:\myCode\lyric-android` 目录
2. Android Studio 检测到 `gradle-wrapper.properties` 存在但 wrapper 脚本缺失时，**会自动提示生成**
3. 点击 **OK** 确认即可

> ✅ **推荐此方式**，Android Studio 会自动处理一切。

### 方式 B：手动命令行生成

在项目根目录打开 PowerShell 执行：

```powershell
# 1. 先确认 gradle-wrapper.jar 是否在
ls gradle\wrapper\

# 2. 如果 gradle-wrapper.jar 也缺失，需要手动下载
# 下载地址：https://github.com/gradle/gradle/raw/v8.5/gradle/wrapper/gradle-wrapper.jar
# 放入 gradle/wrapper/ 目录

# 3. 生成 wrapper 脚本（需要系统安装了 Gradle）
gradle wrapper --gradle-version 8.5
```

---

## 第九步：在 Android Studio 中同步项目

### 9.1 打开项目

```
File → Open → D:\myCode\lyric-android → OK
```

### 9.2 等待 Gradle Sync

底部状态栏会显示：
```
Gradle sync started ...
```

首次同步需要下载依赖，耗时 **3~10分钟**（取决于网速）。

> ⚠️ 如果下载很慢，配置国内镜像（见第十一节）。

### 9.3 同步成功标志

- 左下角显示 **BUILD SUCCESSFUL**
- Project 视图中能看到所有模块（app、android-hybrid-sdk）
- 无红色波浪线错误

---

## 第十步：验证编译

### 10.1 编译整个项目

```
Build → Make Project    （快捷键 Ctrl+F9）
```

预期输出：
```
BUILD SUCCESSFUL in x s
```

### 10.2 编译 SDK 模块单独验证

在底部 Terminal 标签页中执行：

```powershell
.\gradlew.bat :android-hybrid-sdk:compileDebugKotlin
```

预期：
```
BUILD SUCCESSFUL
```

---

## 第十一节：国内镜像加速（强烈推荐）

Android 依赖默认从 Google Maven 和 Maven Central 下载，国内访问较慢。

### 修改 settings.gradle.kts 镜像

编辑 `settings.gradle.kts`，在 repositories 块中**最前面**添加国内镜像：

```kotlin
pluginManagement {
    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        google()
        mavenCentral()
    }
}
```

> 修改后重新 Sync 即可生效。

---

## 常见问题排查

### Q1：Gradle Sync 报 "Could not resolve..."

**原因**：网络问题或 JDK 版本不对

**解决**：
1. 检查 JDK 版本：`File → Settings → Build → Gradle → Gradle JDK` → 选择 JDK 17
2. 配置镜像（见第十一节）
3. 检查代理设置：`File → Settings → Appearance → HTTP Proxy`

### Q2：报 "Minimum supported Gradle version is 8.x"

**原因**：系统安装了旧版 Gradle

**解决**：让 Gradle Wrapper 自动管理，不要用系统全局 Gradle。在 Settings 中：
```
Build → Build Tools → Gradle → Gradle JDK → 选择 JDK 17
```

### Q3：SDK location not found

**原因**：`local.properties` 文件缺失或路径错误

**解决**：在项目根目录创建 `local.properties` 文件：
```properties
sdk.dir=C\:\\Users\\复数前端张广治\\AppData\\Local\\Android\\Sdk
```
> ⚠️ 注意路径中反斜杠要转义为 `\\`

### Q4：Kotlin 版本与 AGP 版本不兼容

本项目已正确配置（Kotlin 1.9.22 + AGP 8.2.2），一般不会出现此问题。

### Q5：Android Studio 启动很慢

**解决**：修改 Android Studio VM 选项：
```
Help → Edit Custom VM Options
```
建议内容：
```
-Xmx4096m
-Xms512m
```

---

## 最终检查清单

安装完成后，逐项确认：

- [ ] Android Studio 已安装并能正常启动
- [ ] JDK 17 可用（通过 AS 自带或单独安装）
- [ ] SDK Platform 34 已安装
- [ ] SDK Build-Tools 34 已安装
- [ ] SDK Platform-Tools 已安装
- [ ] `ANDROID_HOME` 环境变量已配置（可选但推荐）
- [ ] Gradle wrapper 文件已生成（`gradlew` + `gradlew.bat` + `gradle-wrapper.jar`）
- [ ] 项目 Gradle Sync 成功（BUILD SUCCESSFUL）
- [ ] `Build → Make Project` 编译成功
- [ ] 国内镜像已配置（推荐）

全部 ✅ 后，即可正常开发！
