# 实验1：Android 开发基础

本实验创建一个可安装的 Android 应用，展示 Java Activity、XML 布局、资源文件与点击事件，并纳入 Git 版本管理。入口为 `MainActivity`，应用名为“实验1 · Android基础”。

## 运行截图

以下为 API 28 模拟器上的实际运行结果：点击按钮后计数变为 1，同时显示 Toast。

<img src="../docs/screenshots/lab1/hello.png" alt="实验1按钮计数与Toast" width="280" />

## 实现

- 首页显示 `Hello, Android!` 和实验说明。
- 点击“向 Android 打个招呼”显示 Toast，并更新计数。
- 计数通过 `onSaveInstanceState` 保存，旋转屏幕后保留。
- 应用图标为项目内的矢量资源，界面文字集中在 `strings.xml`。

## 工程结构

| 文件 | 作用 |
| --- | --- |
| `src/main/AndroidManifest.xml` | 声明应用与启动 Activity |
| `src/main/java/edu/android/experiments/lab1/MainActivity.java` | 生命周期、按钮事件与状态恢复 |
| `src/main/res/layout/activity_main.xml` | XML 界面 |
| `src/main/res/values/strings.xml` | 中文与英文显示文字 |
| `build.gradle` | 应用 ID、SDK 与 Java 编译配置 |

## 构建与运行

1. 安装 Android Studio；通过 SDK Manager 安装 Android SDK Platform 35 和 Build-Tools 34.0.0。
2. 在 Android Studio 打开仓库根目录，选择 JDK 17，等待 Gradle 同步。
3. 选择 `lab1` 运行配置，连接 Android 8.0（API 26）或更高版本设备后运行。
4. 命令行也可在仓库根目录运行 `./gradlew :lab1:assembleDebug`；Windows 使用 `gradlew.bat :lab1:assembleDebug`。
5. APK 位于 `lab1/build/outputs/apk/debug/lab1-debug.apk`，编译产物不进入 Git。

## 验收步骤

启动应用，检查欢迎文字；点击按钮检查 Toast 和计数；旋转设备检查计数保留。运行环境与实际验证结果见根目录 README。

## Git 提交

根目录 `.gitignore` 排除编译产物、IDE 缓存、日志与密钥。提交前先查看 `git status` 与 `git diff`；得到确认后，按 `lab1: 完成Android开发基础实验` 格式提交，再正常推送，禁止强制推送。

参考：[Android 应用基础](https://developer.android.com/guide/components/fundamentals)、[布局资源](https://developer.android.com/develop/ui/views/layout/declaring-layout)。
