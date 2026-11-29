# 验证记录

验证日期：2026-11-29（Asia/Shanghai）。本记录仅覆盖 `lab1`、`lab2`、`lab3` 和 `midterm` 当时的实现，不代表课程评分，也不覆盖后续新增实验。其他验证批次在[公共文档索引](README.md)中单独登记。

## 构建

Windows、JDK 17.0.12、Gradle 8.9、Android Gradle Plugin 8.7.3，SDK Platform 35 / Build Tools 34.0.0。

```text
gradlew --no-daemon assembleDebug lintDebug testDebugUnitTest assembleDebugAndroidTest --continue
BUILD SUCCESSFUL
```

- 四个应用 APK 和三个具有测试内容的模块测试 APK 均编译成功。
- 四模块 Lint 均为 **0 error**。仍存在非阻断 warning（实验1：2，实验2：76，实验3：2，期中：23），主要为教学示例的硬编码文字、资源放置、自动填充和界面建议；未通过关闭 Lint 掩盖错误。
- 实验2的 6 项算术单元测试：6 passed，0 failed，0 skipped。
- 本机构建时发现宿主 PATH 中多余引号会破坏测试 JVM 参数，仅在构建进程临时移除引号；未修改系统环境或把本机路径写入受版本控制的配置。

## 模拟器验证

设备：Android 9 / API 28，1080 × 1920，420 dpi。

| 模块 | 实际执行 | 结果 |
| --- | --- | --- |
| 实验1 | ADB 安装、启动、点击欢迎按钮，检查计数为1和Toast | 通过，截图已保存 |
| 实验2 | `LayoutScreenshotTest`、`TasksUiTest` | 2项通过 |
| 实验3 | `ComponentBehaviorTest` | 7项通过 |
| 期中 | `NotePadIntegrationTest`、`NotePadUiTest` | 4项通过 |

共 **13 项设备测试通过**。设备测试通过 `adb shell am instrument -w <applicationId>.test/androidx.test.runner.AndroidJUnitRunner` 执行；也可通过 Gradle 的 `connectedDebugAndroidTest` 任务复现。

覆盖范围：

- 实验2：四种XML布局启动，Compose初始1/3、新增1/4、勾选3/4、横竖屏旋转后状态保留、删除后2/3。
- 实验3：原始动物顺序，通知标题/应用图标/PendingIntent，列表新增与重建、滚动复用后的点击身份、多选精确删除及重建、登录输入校验、字体与颜色恢复。
- 期中：SQLite增删改查、创建/修改时间、标题与正文搜索、单引号/百分号/下划线搜索、v2升级保留数据、单条URI更新范围隔离、真实列表/编辑/搜索UI、草稿重建恢复。

## 素材与仓库检查

- `python tools/verify_assets.py`：12张课程指定图片全部与原始附件SHA-256一致。
- 图文README收录16张实际运行截图，来源见 [截图索引](screenshots/README.md)。截图等待页面转场与勾选动画结束后再采集。
- `.gitignore` 实测排除 `.env`、`environment.txt`、本地SDK路径、APK、IDE缓存、Python缓存和日志。
- 编译输出、SDK、Gradle缓存、原始实验资料和含PAT的环境文件均位于忽略目录或仓库外。

## 验证范围限制

当前运行验证覆盖 API 28。Android 13+ 通知权限允许/拒绝、Android 15 系统栏行为未在对应版本设备上执行；实现包含版本判断并通过 compileSdk 35 的编译及 Lint。

TXT 导出通过系统 Storage Access Framework 实现，取消、写入失败有反馈；本轮自动测试未操作系统文件选择器。不同厂商的文档提供器仍可按期中README步骤手动验收。未验证云备份，因为项目不包含云功能。

本地构建与测试已执行，命令可按本文复现。本次未启用 GitHub Actions：上传使用的 PAT 未授予 `workflow` 权限，自动构建配置保留在提交者本地，未纳入仓库。
