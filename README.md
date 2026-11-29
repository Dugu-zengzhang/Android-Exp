# Android-Exp：移动软件开发实验

本仓库用于持续整理移动软件开发课程的实验源码、报告和验证资料。当前已收录实验 1、2、3 和期中 NotePad，后续实验按独立模块追加。现有模块以 Java/XML 为主，实验 2 的 Compose 任务清单使用 Kotlin。

## 当前实验目录

| 实验 | 报告入口 | 建议检查的运行结果 |
| --- | --- | --- |
| 实验 1：开发基础 | [工程入口、按钮事件与状态保存](lab1/README.md) | 点击问候按钮，观察计数与 Toast |
| 实验 2：界面布局 | [五个布局页面及 Compose 状态更新](lab2/README.md) | 对照线性/表格/约束布局；添加、勾选和删除任务 |
| 实验 3：界面组件 | [列表、通知、对话框、菜单与多选操作](lab3/README.md) | 点击动物发送通知；修改字体；多选删除；新增并滚动列表 |
| 期中实验：NotePad | [时间戳、搜索、数据迁移和扩展功能](midterm/README.md) | 新建笔记后按正文检索，再检查分类、待办、置顶和导出 |

各实验报告包含对应源码链接、关键代码和实际运行截图。实验 2 的六张航天图片与实验 3 的六张动物图片均取自课程附件，已逐一校验原始 SHA-256，见[素材清单](docs/ASSETS.md)。

## 工程结构

```text
Android-Exp/
├── lab1/                 第一个 Android 应用
├── lab2/                 传统布局与 Compose 任务列表
├── lab3/                 Android 界面组件
├── midterm/              NotePad 记事本
├── docs/README.md        公共文档索引与新增实验维护规则
├── docs/screenshots/     按实验模块归档的实际运行截图
├── docs/VERIFICATION.md  构建和测试结果、未覆盖的验证范围
├── gradle/               共享构建工具说明与 Gradle Wrapper
├── tools/                仓库维护与素材校验工具
└── licenses/             第三方许可原文及索引
```

各实验使用不同应用 ID，可以同时安装。期中模块保留上游 `com.example.android.notepad` Java 包名，其安装 ID 为 `edu.android.experiments.midterm`。公共目录服务于整个仓库，不归属于某一个实验。

共享资料入口：[文档索引](docs/README.md)、[构建工具](gradle/README.md)、[校验工具](tools/README.md)、[许可索引](licenses/README.md)。

## 在其他电脑上检查

1. 克隆公开仓库：`git clone https://github.com/Dugu-zengzhang/Android-Exp.git`。
2. 在 Android Studio 打开克隆后的**根目录**，选择 JDK 17；安装 SDK Platform 35、Build Tools 34.0.0。
3. 等待 Gradle 同步。Android Studio 会生成本机 `local.properties`；命令行构建也可自行设置 `sdk.dir`。
4. 选择 `lab1`、`lab2`、`lab3` 或 `midterm` 运行配置，使用 Android 8.0（API 26）及以上设备。

构建工具固定为 Gradle 8.9、AGP 8.7.3；Kotlin 和 Compose Compiler 为 2.0.21。首次解析依赖需要访问 Google Maven、Maven Central 和 Gradle 分发站点。

Windows PowerShell：

```powershell
.\gradlew.bat assembleDebug lintDebug testDebugUnitTest
```

macOS/Linux：

```bash
chmod +x gradlew
./gradlew assembleDebug lintDebug testDebugUnitTest
```

生成的 APK 位于 `<模块>/build/outputs/apk/debug/`。若只检查一个实验，可使用 `:lab2:assembleDebug` 等模块任务。模块报告中提供了相应操作步骤。

## 现有实验的验证结果（2026-11-29）

| 项目 | 结果 |
| --- | --- |
| 四个模块 Debug 构建 | 全部成功 |
| 四个模块 Lint | 全部 0 error；warning 数量及范围已记录 |
| 实验 2 算术单元测试 | 6 项通过 |
| API 28 设备测试 | 实验 2：2 项；实验 3：7 项；期中：4 项，均通过 |
| 实验 1 手动交互 | 安装、启动、按钮计数与 Toast 验证通过 |
| 指定图片 | 12 张 SHA-256 与课程附件一致 |

以上结果仅覆盖表中已有模块。详细证据及未覆盖项见[验证记录](docs/VERIFICATION.md)，图片见[运行截图索引](docs/screenshots/README.md)。新增实验应单独记录实际执行的验证，不沿用旧模块的通过结论。

## 追加后续实验

新增实验时建立独立模块，在 [settings.gradle](settings.gradle) 注册，并使用独立的 namespace 和 applicationId。模块自己的 README 记录题目要求、实现、截图和结果；随后在本页实验目录添加入口。

截图放入 `docs/screenshots/<模块名>/`。如使用新的课程素材，同步更新素材清单和校验记录；具体步骤见[公共文档维护规则](docs/README.md)。共享构建版本在根目录统一维护，模块不复制另一套 Wrapper。

## 源码来源与版本管理

期中实验基于 [fjnu-cse/NotePad](https://github.com/fjnu-cse/NotePad)，保留其数据契约、ContentProvider 和原始版权说明。复用文件及修改范围见[第三方来源说明](THIRD_PARTY_NOTICES.md)。

[`.gitignore`](.gitignore) 排除 Android/Java 编译输出、Python 缓存、IDE 文件、日志、本机配置与环境密钥。Gradle Wrapper JAR 是构建所需文件，保留在仓库；APK 和 PAT 不上传。

提交备注按改动用途区分：

| 改动范围 | 备注示例 |
| --- | --- |
| 单个实验的实现或报告 | `lab4: 完成该次实验的具体功能`，期中沿用 `midterm:` |
| 首页、公共文档和截图索引 | `docs: 更新项目文档索引` |
| 构建工具的使用说明 | `docs(build): 补充共享构建工具说明` |
| 构建配置或依赖版本 | `build: 更新共享构建配置` |
| 校验脚本的实现 | `chore(tooling): 改进素材校验工具` |
| 测试代码 | `test(lab4): 补充该实验的行为测试` |

`lab4` 在此仅作命名示例，不表示该实验已经完成。公共改动单独提交，不混入 `lab1:` 等实验备注。提交前查看状态和 diff，得到确认后正常推送，不使用强制推送。
