# 实验 2：用四种布局方式实现五个界面

本实验对应《实验2_Android界面布局.pdf》第 3–7 页：四行四列的线性布局、文件菜单表格、计算器约束布局、太空旅行约束布局，以及 Compose 课程任务清单。五个页面集中在 `lab2` 应用中，包名为 `edu.android.experiments.lab2`。

实验的重点是分别处理行内空间分配、跨行列对齐、控件之间的位置关系和状态变化后的界面更新。前四个页面使用 Java 与 XML，第五个页面使用 Kotlin 与 Jetpack Compose。

## 运行本实验

本次构建使用 JDK 17、Gradle 8.9、Android Gradle Plugin 8.7.3、Kotlin 2.0.21、SDK Platform 35 和 Build Tools 34.0.0。模块最低支持 API 26；实际运行和截图使用 Android 9 / API 28 模拟器，分辨率为 1080 × 1920、密度为 420 dpi。

在 Android Studio 中打开仓库根目录，选择 `lab2` 运行。也可在根目录执行：

```powershell
.\gradlew.bat :lab2:assembleDebug
.\gradlew.bat :lab2:installDebug
```

生成的安装包为 `lab2/build/outputs/apk/debug/lab2-debug.apk`。进入应用后，首页依次提供以下五个入口；页面返回键可回到目录。[MainActivity.java](src/main/java/edu/android/experiments/lab2/MainActivity.java) 通过显式 Intent 打开各 Activity。

| 首页入口 | 界面文件 | 交互代码 |
| --- | --- | --- |
| LinearLayout 线性布局 | [activity_linear.xml](src/main/res/layout/activity_linear.xml) | [LinearActivity.java](src/main/java/edu/android/experiments/lab2/LinearActivity.java) |
| TableLayout 表格布局 | [activity_table.xml](src/main/res/layout/activity_table.xml) | [TableActivity.java](src/main/java/edu/android/experiments/lab2/TableActivity.java) |
| ConstraintLayout 计算器 | [activity_calculator.xml](src/main/res/layout/activity_calculator.xml) | [CalculatorActivity.java](src/main/java/edu/android/experiments/lab2/CalculatorActivity.java) |
| ConstraintLayout 太空旅行 | [activity_space.xml](src/main/res/layout/activity_space.xml) | [SpaceActivity.java](src/main/java/edu/android/experiments/lab2/SpaceActivity.java) |
| Compose 课程学习任务 | 布局和状态写在同一 Kotlin 文件中 | [TasksActivity.kt](src/main/java/edu/android/experiments/lab2/TasksActivity.kt) |

## 1. LinearLayout：按行分配四列宽度

课件中的 16 个单元格由一个纵向 `LinearLayout` 和四个横向 `LinearLayout` 组成。纵向容器决定四行的上下顺序；每行再独立分配四个 `TextView` 的宽度。黑色背景、灰色边框以及 `One,One` 到 `Four,Four` 的文字均在 XML 中定义。

单元格共用 [LinearCell 样式](src/main/res/values/styles.xml)：宽度为 `0dp`、高度为 `54dp`，通过 `layout_weight` 分配每行的剩余宽度。第一、二行采用 `20:32:24:24`，第三行使用默认的等权重，第四行采用 `21:32:25:22`，对应参考图中不同的列宽。

```xml
<!-- activity_linear.xml 第一行的前两个单元格 -->
<TextView style="@style/LinearCell"
    android:layout_weight="20" android:text="One,One" />
<TextView style="@style/LinearCell"
    android:layout_weight="32" android:text="One,Two" />
```

这里的权重只在同一个父容器内生效，因此某一行的宽度比例不会约束其他行。对于 `Three,Three` 这类较长文字，样式启用 `autoSizeTextType="uniform"`，允许字号在 9–18sp 之间调整，以保留单行显示。

## 2. TableLayout：让菜单名与快捷键跨行对齐

表格页面将每一项写成一个 `TableRow`。从左到右三列分别是标记、菜单文字和快捷键；`Import...`、`Export...` 的第一列显示 `X`，没有快捷键的条目可以省略第三个单元格。`Save As...` 后、`Export...` 后各添加一条分隔线。

下面摘取容器声明中与尺寸和列伸展有关的属性，省略命名空间、背景、内边距和子行：

```xml
<TableLayout
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:stretchColumns="1">
```

`stretchColumns="1"` 指定从 0 开始计数的第二列，即菜单文字列承担剩余宽度；快捷键列使用 `end|center_vertical` 对齐。与上一页各行独立分配权重不同，这里的同列宽度由 `TableLayout` 统一计算，所以 `Ctrl-O`、`Ctrl-S` 和 `Ctrl-Shift-S` 能保持右侧对齐。

点击 Open、Save、Save As、Import 或 Export 会显示对应名称的 Toast，点击 Quit 返回目录。该页面用于演示表格排版，没有连接文件读写功能。

| 线性布局：每行独立分配宽度 | 表格布局：同列跨行对齐 |
| --- | --- |
| <img src="../docs/screenshots/lab2/linear.png" width="280" alt="四行四列的线性布局实际界面" /> | <img src="../docs/screenshots/lab2/table.png" width="280" alt="文件菜单与快捷键对齐的表格实际界面" /> |

## 3. ConstraintLayout：输入框、结果栏和计算器按键

计算器页面用三个垂直 `Guideline` 在容器宽度的 25%、50%、75% 处划分四列。按键宽度为 `0dp`，由左右约束确定实际宽度；同一行按键的顶部与该行第一个按键对齐。输入框约束在父容器顶部，结果栏紧接输入框，后续按键通过上一行的底部确定垂直位置。

以下是第二列按键 `8` 的横向定位方式，完整定义见 [计算器布局](src/main/res/layout/activity_calculator.xml)：

```xml
<Button android:id="@+id/key8" style="@style/CalcKey" android:text="8"
    app:layout_constraintTop_toTopOf="@id/key7"
    app:layout_constraintStart_toStartOf="@id/col1"
    app:layout_constraintEnd_toStartOf="@id/col2" />
```

页面保留四行四列按键，同时增加实际计算交互。数字和运算符按钮在光标处插入文字，`=` 或软键盘完成键触发计算，`C` 同时清空算式和结果。长按 `+` 输入减号，也可以直接用键盘输入括号和负数。

[ExpressionEvaluator.java](src/main/java/edu/android/experiments/lab2/ExpressionEvaluator.java) 采用递归下降解析：`sum()` 处理加减，`product()` 处理乘除，`number()` 处理数字、正负号和括号。因此 `2+3×4` 先计算乘法，结果为 `14`；`-(2+3)*2` 为 `-10`；`1.5÷2` 为 `0.75`。除零、残缺算式和非法字符会抛出 `IllegalArgumentException`，由 Activity 在输入框显示错误，并将结果栏置为 `—`。

## 4. ConstraintLayout：组合太空旅行界面与原始素材

第二个约束布局包含顶部三个入口、DCA/MARS 行程块、交换按钮、单程开关、旅客人数、中央星球与火箭、底部 DEPART 按钮。

顶部 Space Stations、Flights、Rovers 相互约束，形成水平链；交换按钮水平居中，并约束到起点区域的顶部和底部。中央星球的左右边连接父容器，上边连接人数按钮、下边连接 DEPART；DEPART 则固定到父容器底部。外层 `ScrollView` 使较矮窗口仍能滚动查看控件。

`SpaceActivity` 用 `reversed`、`travellers` 和单程开关状态保存当前行程。交换按钮翻转起终点，人数按钮按 1–6 人循环，DEPART 用 Toast 显示当前行程摘要。这些操作属于本地界面演示，不产生真实订单。

单程状态直接决定使用哪一张教师提供的箭头图片：

```java
((ImageButton) findViewById(R.id.swap)).setImageResource(
        oneWay.isChecked() ? R.drawable.single_arrow : R.drawable.double_arrows);
```

本页使用了 `实验2图片.rar` 中的全部六张素材，原始字节保留在 `src/main/res/drawable/`，SHA-256 已与附件逐一核对。完整校验值见[素材清单](../docs/ASSETS.md)。

| 原始图片 | 在本实验中的用途 |
| --- | --- |
| [space_station_icon.png](src/main/res/drawable/space_station_icon.png) | Space Stations 顶部入口 |
| [rocket_icon.png](src/main/res/drawable/rocket_icon.png) | Flights 入口、星球旁的火箭以及本模块应用图标 |
| [rover_icon.png](src/main/res/drawable/rover_icon.png) | Rovers 顶部入口 |
| [double_arrows.png](src/main/res/drawable/double_arrows.png) | 往返状态的交换按钮 |
| [single_arrow.png](src/main/res/drawable/single_arrow.png) | 单程状态的交换按钮 |
| [galaxy.png](src/main/res/drawable/galaxy.png) | 页面中央的星球图案 |

| 计算器：Guideline 划分四列 | 太空旅行：控件与父容器共同约束 |
| --- | --- |
| <img src="../docs/screenshots/lab2/calculator.png" width="280" alt="计算器四列按键实际界面" /> | <img src="../docs/screenshots/lab2/space.png" width="280" alt="使用六张课程素材的太空旅行实际界面" /> |

## 5. Compose：让任务状态驱动计数和删除线

任务清单初始包含“学习 Column 和 Row”“学习状态管理”“完成 Compose 实验”三项，第一项已完成，计数为 `1 / 3`。页面使用 `Column` 纵向排列标题、输入区、计数和列表；输入区用 `Row` 放置文本框与添加按钮；任务列表用 `LazyColumn` 按需创建条目。

每个任务具有稳定的 `id`、标题 `title` 和完成状态 `done`。勾选时通过 `map` 生成新列表，替换被点击任务的 `done`：

```kotlin
tasks = tasks.map {
    if (it.id == task.id) it.copy(done = checked) else it
}
```

计数直接从 `tasks.count { it.done }` 和 `tasks.size` 计算，文字的 `TextDecoration.LineThrough` 同样取决于 `task.done`，所以复选框、完成数和删除线读取的是同一份状态。添加使用 `tasks + StudyTask(nextId++, title)`；删除使用 `tasks.filterNot { it.id == task.id }`。`LazyColumn` 的 `items(tasks, key = { it.id })` 使删除中间条目后，其余任务仍按 ID 对应原来的状态。

为了保留横竖屏切换后的清单，任务列表通过 `rememberSaveable(stateSaver = TaskSaver)` 保存，`TaskSaver` 把任务转换为可恢复的字符串列表。输入框内容和下一个任务 ID 也使用 `rememberSaveable`。这是 Activity 的界面状态恢复；返回目录并重新进入任务页时，会重新初始化默认三项任务，没有数据库长期保存。

可按课件顺序复核：

1. 首次进入，看到三项任务和 `已完成：1 / 3`。
2. 输入“复习 LazyColumn”并添加，出现第四项，计数变为 `1 / 4`。
3. 勾选第二项及新增任务，计数变为 `3 / 4`，三项文字显示删除线。
4. 横屏后再恢复竖屏，确认仍为 `3 / 4`。
5. 删除新增的已完成任务，清单恢复三项，计数变为 `2 / 3`。

输入全为空白时添加按钮不可用。标题最多 80 字、清单最多 200 项，达到上限后会提示先删除任务，避免无限增大需要保存的界面状态。

| 初始状态：完成 1 / 3 | 新增并勾选：完成 3 / 4 |
| --- | --- |
| <img src="../docs/screenshots/lab2/compose-initial.png" width="280" alt="Compose初始三项任务，一项完成" /> | <img src="../docs/screenshots/lab2/compose-added-checked.png" width="280" alt="新增复习LazyColumn并勾选后，三项完成" /> |

## 实际结果与复核范围

2026-11-29 已完成本模块 APK 编译，Lint 为 0 error、76 warning；其中主要为课件示例中的硬编码文字和资源使用建议。上述六张图片来自 API 28 模拟器的实际运行截图。

| 已执行的验证 | 检查内容 | 结果 |
| --- | --- | --- |
| [ExpressionEvaluatorTest](src/test/java/edu/android/experiments/lab2/ExpressionEvaluatorTest.java) | 运算优先级、括号与负数、小数除法、除零、残缺表达式、非法字符 | 6 项通过，0 失败、0 跳过 |
| [LayoutScreenshotTest](src/androidTest/java/edu/android/experiments/lab2/LayoutScreenshotTest.java) | 启动四个 XML 布局页面并采集设备画面 | 1 项通过，生成 4 张截图 |
| [TasksUiTest](src/androidTest/java/edu/android/experiments/lab2/TasksUiTest.kt) | 添加、勾选、横竖屏切换、删除及计数更新 | 1 项通过，生成 2 张截图 |

复现测试时在仓库根目录执行以下命令，设备测试需先连接模拟器或真机：

```powershell
.\gradlew.bat :lab2:testDebugUnitTest :lab2:lintDebug
.\gradlew.bat :lab2:connectedDebugAndroidTest
```

算术测试验证了解析结果，布局截图测试验证了四个页面能够启动并渲染；它没有逐项点击太空旅行页面的单程、交换、人数和 DEPART 控件。这部分可按第 4 节操作核对：人数应在 1–6 之间循环，起终点交换后摘要应跟随变化，单程开关应切换箭头图片。API 35 已通过编译和 Lint，运行验证目前覆盖 API 28，未在 API 35 设备上验证系统栏表现。全工程验证记录见 [VERIFICATION.md](../docs/VERIFICATION.md)。

## 本实验的布局比较

线性布局适合按行或列排列控件，权重的作用范围是当前行；表格布局适合菜单和快捷键这类需要跨行对齐的内容。计算器和太空旅行页面通过约束直接描述相邻控件及父容器的关系，减少为了对齐而增加的嵌套。任务清单进一步把完成数、复选框和文字样式都绑定到任务状态，使增删和勾选之后的界面更新由同一份数据驱动。
