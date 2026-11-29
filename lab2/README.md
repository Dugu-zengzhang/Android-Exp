# 实验 2：Android 界面布局

本模块按照《实验2_Android界面布局.pdf》第 3–7 页实现五个页面。Java/XML 用于传统 View 布局，Kotlin/Jetpack Compose 用于课程学习任务。应用标识：`edu.android.experiments.lab2`。

## 运行方式

在 Android Studio 中打开仓库根目录，同步 Gradle，选择 `lab2` 运行。运行环境及 SDK 安装说明见[根目录 README](../README.md)。命令行也可使用：

```powershell
.\gradlew.bat :lab2:assembleDebug :lab2:testDebugUnitTest
.\gradlew.bat :lab2:installDebug
```

启动后点击目录中的五个按钮；系统返回键或页面左上角返回按钮可回到目录。

## 要求与实现

| 实验要求 | 实现位置 | 可观察的结果 |
| --- | --- | --- |
| 线性布局 | `activity_linear.xml` | 外层纵向 `LinearLayout` 包含四个横向 `LinearLayout`，展示 One–Four 的 16 个单元格；`layout_weight` 控制每行列宽，文字自动缩放避免窄屏截断。 |
| 表格布局 | `activity_table.xml` | `TableLayout`/`TableRow` 对齐标记、菜单名、快捷键三列，第二列拉伸，含两条分隔线。点击菜单显示布局演示提示，Quit 返回目录。 |
| 约束布局 1 | `activity_calculator.xml` | 使用三个竖直 Guideline 和水平/竖直约束布局输入框、结果栏及 4×4 按键。支持计算、清空、键盘输入、括号和运算优先级。 |
| 约束布局 2 | `activity_space.xml` | 单个 `ConstraintLayout` 约束导航、目的地、交换箭头、单程开关、人数、火箭/星球及底部按钮，使用全部六张实验素材。 |
| Compose 布局 | `TasksActivity.kt` | 使用 `Column`、`Row`、`LazyColumn`、`Checkbox`、`OutlinedTextField` 和 `Button`，完成任务添加、删除、完成状态及删除线同步更新。 |

### 线性布局与表格布局

线性布局按参考图保留黑底、灰色边框和每行文字。表格布局保留 `Open...`、`Save...`、`Save As...`、`Import...`、`Export...`、`Quit` 及右侧快捷键。它是布局实验，菜单项不执行文件读写。

| 线性布局 | 表格布局 |
| --- | --- |
| ![线性布局运行截图](../docs/screenshots/lab2/linear.png) | ![表格布局运行截图](../docs/screenshots/lab2/table.png) |

### ConstraintLayout

计算器在保持参考图 4×4 按键布局的基础上增加交互。可输入 `2+3×4` 得到 `14`，输入 `1.5÷2` 得到 `0.75`；长按加号输入减号，或直接使用键盘输入。`C` 清空输入和结果。`ExpressionEvaluator` 使用递归下降解析加减乘除、括号和负数；无效输入及除以零显示错误提示。

太空旅行页面的三项顶部入口显示选中提示。点击箭头交换 DCA/MARS；单程开关切换单箭头/双箭头；人数按钮在 1–6 人间循环；DEPART 显示当前行程摘要。页面为本地交互演示，不会产生真实预订。

| 计算器约束布局 | 太空旅行约束布局 |
| --- | --- |
| ![计算器运行截图](../docs/screenshots/lab2/calculator.png) | ![太空旅行运行截图](../docs/screenshots/lab2/space.png) |

### Compose：课程学习任务

初始任务为“学习 Column 和 Row”“学习状态管理”“完成 Compose 实验”，第一项默认完成，因此计数为 `1 / 3`。输入“复习 LazyColumn”并点击添加后为 `1 / 4`；勾选第二项和新增任务后为 `3 / 4`，对应文字显示删除线。点击删除后，任务数及完成数重新计算。

`tasks` 为可观察的不可变列表，每次添加、勾选、删除都产生新列表，触发重组；`LazyColumn` 使用稳定的任务 ID 作为 key，避免增删后状态错位。`rememberSaveable` 配合 `listSaver` 保存任务、输入内容与下一个 ID，横竖屏切换和系统重建 Activity 时保留状态。此处是界面状态保存，不包含长期数据库存储；退出后重新进入实验会恢复默认三项任务。拒绝纯空白任务，标题限制 80 字、列表限制 200 项，避免无限扩张保存状态。

| 初始三项任务 | 添加和勾选后 |
| --- | --- |
| ![Compose 初始状态运行截图](../docs/screenshots/lab2/compose-initial.png) | ![Compose 添加勾选运行截图](../docs/screenshots/lab2/compose-added-checked.png) |

## 原始图片素材

六个 PNG 原样复制自教师提供的 `实验2图片.rar`，存放在 `src/main/res/drawable/`。源文件和仓库文件的 SHA-256 已逐一比对，一致。没有以生成图片替换实验素材。

| 文件 | 使用位置 |
| --- | --- |
| `space_station_icon.png` | Space Stations 入口 |
| `rocket_icon.png` | Flights 入口、星球左侧火箭、应用图标 |
| `rover_icon.png` | Rovers 入口 |
| `double_arrows.png` | 往返模式的交换箭头 |
| `single_arrow.png` | 单程模式的交换箭头 |
| `galaxy.png` | 中央星球图案 |

## 验证与截图

自动化测试位于 `src/test` 和 `src/androidTest`：

- `ExpressionEvaluatorTest`：运算优先级、括号与负数、小数除法、除零、残缺表达式及非法字符。
- `TasksUiTest`：检查 `1/3 → 1/4 → 3/4`，横竖屏切换后状态仍为 `3/4`，删除新增任务后为 `2/3`，同时记录 Compose 两个状态截图。
- `LayoutScreenshotTest`：启动四个 XML 页面，通过设备 `UiAutomation.takeScreenshot()` 获取真实运行截图。

连接模拟器或真机后运行：

```powershell
.\gradlew.bat :lab2:connectedDebugAndroidTest
adb pull /sdcard/Android/data/edu.android.experiments.lab2/files/screenshots/. docs/screenshots/lab2/
```

截图应来自上述设备测试；最终实际执行结果见根目录的验证记录。手工复核时还应点击单程开关，检查单/双箭头素材变化；切换旅客人数和出发地，再点击 DEPART 核对摘要；输入空白任务确认添加按钮不可用。

## 参考资料

- [Android 官方：ConstraintLayout](https://developer.android.com/develop/ui/views/layout/constraint-layout)
- [Android 官方：Compose 状态保存](https://developer.android.com/develop/ui/compose/state-saving)

两种约束布局中的每个视图均有水平和竖直定位约束；Compose 使用 `rememberSaveable` 保存可恢复的界面状态。
