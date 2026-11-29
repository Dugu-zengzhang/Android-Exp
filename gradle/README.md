# 共享 Gradle 构建工具

本目录中的 Wrapper 为整个多模块工程提供固定的 Gradle 入口，现有和后续实验共同使用。它不属于实验 1，也无需为每个模块单独复制。

## 配置与文件职责

| 文件 | 职责 |
| --- | --- |
| [根 build.gradle](../build.gradle) | 统一声明 Android、Kotlin 和 Compose 插件版本；模块按需应用插件 |
| [settings.gradle](../settings.gradle) | 配置依赖仓库并注册实验模块 |
| [gradle.properties](../gradle.properties) | 设置 JVM、AndroidX 和 Kotlin 等共享构建选项 |
| [wrapper/gradle-wrapper.properties](wrapper/gradle-wrapper.properties) | 指定 Gradle 8.9 下载地址、分发包 SHA-256 和缓存位置 |
| [wrapper/gradle-wrapper.jar](wrapper/gradle-wrapper.jar) | 官方 Wrapper 启动程序 |
| [gradlew](../gradlew)、[gradlew.bat](../gradlew.bat) | Linux/macOS 与 Windows 启动脚本 |

当前共享环境为 JDK 17、AGP 8.7.3、SDK Platform 35、Build Tools 34.0.0；Kotlin 与 Compose Compiler 为 2.0.21。各模块的 SDK、应用 ID 和依赖声明位于模块自己的 `build.gradle` 中。

## 调用方法

在仓库根目录执行 `./gradlew :lab2:assembleDebug`，可单独构建实验 2；Windows 使用 `.\gradlew.bat :lab2:assembleDebug`。不带模块前缀的 `assembleDebug` 会构建已注册的相关模块。

新增实验后在 `settings.gradle` 注册模块，再执行对应模块的构建任务。本机 SDK 路径通过被忽略的 `local.properties` 配置；SDK 安装目录和 Gradle 缓存不提交。

更新 Wrapper 时应一并核对分发地址、版本和校验值，使用官方文件。说明文档的修改使用 `docs(build):`；真正修改版本或构建行为时使用 `build:`，并记录受影响模块的验证结果。
