# Android-Exp · 移动软件开发实验

实验 1、实验 2、实验 3 和期中 NotePad 的完整 Android Studio 多模块工程。前三个实验相互独立，期中实验基于课程提供的 NotePad 扩展。以 Java/XML 为主；实验 2 的 Compose 页面使用 Kotlin。

仓库：<https://github.com/Dugu-zengzhang/Android-Exp>

## 实验导航

| 模块 | 实验内容 | 说明 |
| --- | --- | --- |
| [lab1](lab1/README.md) | Android 开发基础 | 可运行的第一个应用、工程结构和 Git 工作流 |
| [lab2](lab2/README.md) | Android 界面布局 | LinearLayout、TableLayout、两个 ConstraintLayout 页面、Compose 任务清单 |
| [lab3](lab3/README.md) | Android 界面组件 | SimpleAdapter + Toast + 通知、自定义 AlertDialog、XML 菜单、ActionMode、RecyclerView |
| [midterm](midterm/README.md) | NotePad 记事本 | 时间戳、标题/正文搜索、分类、待办、置顶排序、TXT 导出 |

每个模块单独生成 APK，可同时安装。实验 2 的六张航天图片和实验 3 的六张动物图片均使用题目给定素材，来源及 SHA-256 见 [素材清单](docs/ASSETS.md)。

## 构建与运行

环境：JDK 17、Android SDK Platform 35、Build Tools 34.0.0，运行设备 Android 8.0 / API 26 及以上。固定使用 Gradle 8.9、Android Gradle Plugin 8.7.3 和 Kotlin / Compose Compiler 2.0.21；不要求追踪最新版本。

1. 克隆本仓库，在 Android Studio 中打开**仓库根目录**。
2. SDK Manager 安装 Android SDK Platform 35 与 Build Tools 34.0.0。将 Gradle JDK 设为 17。
3. Android Studio 自动生成本机 `local.properties`；命令行使用时可在该文件填写 `sdk.dir=你的SDK路径`。此文件被 Git 忽略。
4. 等待 Gradle 同步，在运行配置中选择 `lab1` / `lab2` / `lab3` / `midterm`，启动模拟器或连接开启 USB 调试的设备。

Windows PowerShell：

```powershell
.\gradlew.bat :lab1:assembleDebug :lab2:assembleDebug :lab3:assembleDebug :midterm:assembleDebug
.\gradlew.bat lintDebug
.\gradlew.bat :midterm:connectedDebugAndroidTest
```

macOS / Linux：

```bash
chmod +x gradlew
./gradlew assembleDebug lintDebug
./gradlew :midterm:connectedDebugAndroidTest
```

首次构建需要访问 Google Maven、Maven Central 和 Gradle 分发站点。APK 输出到各模块 `build/outputs/apk/debug/`，不加入版本控制。

## 阅读与验收

- 各模块 README：要求对应、界面入口、实现逻辑及操作步骤。
- [验证记录](docs/VERIFICATION.md)：区分已执行的检查与需要在设备上验证的内容。
- [运行截图](docs/screenshots/README.md)：仅收录从实际应用采集的截图，不将题目参考图当作运行结果。
- [期中实现与评分对应](midterm/README.md)：时间戳 5 分、搜索 5 分、扩展最高 8 分、README 2 分；不自行宣称评分。
- [第三方来源](THIRD_PARTY_NOTICES.md)：课程 NotePad 源码及指定图片素材。

## 版本控制

`.gitignore` 覆盖 Java/Android 和 Python 检查脚本的编译产物、Gradle / IDE 缓存、日志、本机路径、环境文件与密钥。Gradle Wrapper JAR 是构建入口，保留在仓库。

提交前检查 `git status` 和 `git diff`。按实验使用 `lab1: 完成Android开发基础实验`、`lab2: 完成Android界面布局实验`、`lab3: 完成Android界面组件实验`、`midterm: 完成NotePad记事本实验` 的提交信息。推送前由仓库所有者确认，不使用强制推送。

## 参考

- [Android 布局文档](https://developer.android.com/develop/ui/views/layout/declaring-layout)
- [AGP 8.7 兼容性说明](https://developer.android.com/build/releases/agp-8-7-0-release-notes)
- [课程 NotePad 源码](https://github.com/fjnu-cse/NotePad)
