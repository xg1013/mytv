# MyTV - Android TV 直播应用

基于 Jetpack Compose for TV 开发的 Android TV 直播应用，支持 M3U 播放列表，自动过滤不可用的源。

## 功能特性

- 📺 **M3U 源支持**：自动解析 M3U 播放列表
- 🔍 **自动检测**：启动时自动检查频道可用性
- 🎯 **稳定源过滤**：一键过滤不可用的直播源
- ⭐ **收藏功能**：收藏常用频道
- 🔄 **自动更新**：后台自动更新频道列表
- 🎨 **现代 UI**：专为 TV 遥控器优化的界面
- 🇨🇳 **中文优先**：频道列表优先显示国内频道

## 技术栈

- **语言**：Kotlin
- **UI**：Jetpack Compose for TV
- **架构**：MVVM + Repository
- **数据库**：Room (SQLite)
- **播放器**：ExoPlayer (Media3)
- **网络**：Ktor Client
- **后台任务**：WorkManager

## 项目结构

```
app/src/main/java/com/mytv/app/
├── data/
│   ├── model/          # 数据模型 (Channel, Source)
│   ├── db/             # Room 数据库
│   ├── network/        # HTTP 客户端
│   ├── parser/         # M3U 解析器
│   └── repository/     # 数据仓库
├── player/             # 视频播放器
├── ui/
│   ├── screens/        # UI 页面
│   └── theme/          # 主题配置
├── utils/              # 工具类
└── worker/             # 后台任务
```

## 开发环境

- Android Studio Hedgehog 或更高版本
- Android SDK 34+
- JDK 17

## 构建与安装

### 构建 Debug 版本

```bash
./gradlew assembleDebug
```

### 安装到设备

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

或使用 Windows 的 adb：
```cmd
adb install app\build\outputs\apk\debug\app-debug.apk
```

## 使用说明

1. **添加直播源**：点击设置图标 → Add Source → 输入名称和 M3U 链接
2. **更新频道**：设置 → Update All
3. **检查频道**：设置 → Check Channels（自动过滤不可用频道）
4. **只看稳定源**：点击顶部 Stable 按钮
5. **收藏频道**：点击频道卡片右侧的心形图标

## 默认直播源

应用内置以下默认源（首次启动自动添加）：
- IPTV-org (Global)
- IPTV-org (China)

## 注意事项

- 需要 Android TV 设备或模拟器（API 23+）
- 仅支持 D-pad / 遥控器操作，不支持触屏
- 需要在电视设置中开启 USB 调试
- 直播源质量取决于源提供者

## License

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！
