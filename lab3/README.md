# 实验 3：Android 界面组件

按照《实验3_Android界面组件.pdf》实现 5 个可独立打开的示例。代码使用 Java 与 XML，首页提供入口，每页左上角可返回。

## 要求与实现

| 实验要求 | 实现入口 | 关键实现 |
| --- | --- | --- |
| SimpleAdapter 动物列表、点击 Toast、通知 | `AnimalListActivity` | `SimpleAdapter` 映射名称和图片；通知标题为选中的动物名称；通知使用与应用相同的图标资源 |
| 自定义布局 AlertDialog | `DialogActivity` / `SignInDialog` | `AlertDialog.Builder.setView()` 加载黄色标题、用户名和密码输入框；Cancel / Sign in 按钮 |
| XML 菜单 | `MenuActivity` / `res/menu/font_menu.xml` | 字号 10 / 16 / 20sp，红色 / 黑色，普通菜单 Toast；旋转后保留选择 |
| ActionMode 上下文菜单 | `ActionModeActivity` | 长按开启多选，显示已选数量，工具栏删除；倒序删除避免位置偏移 |
| RecyclerView 列表 | `RecyclerActivity` / `AnimalAdapter` | Adapter + ViewHolder；添加记录立即通知插入、滚动到新记录；点击时读取当前绑定位置 |

### 课程原始素材

以下 6 张图片全部直接来自 `实验3图片.zip`，未使用替代图或重绘图；同一组素材同时用于 ListView 和 RecyclerView。文件保存在 `src/main/res/drawable-nodpi/`，哈希与原始压缩包解压文件一致。

| Lion | Tiger | Monkey | Dog | Cat | Elephant |
| --- | --- | --- | --- | --- | --- |
| <img src="src/main/res/drawable-nodpi/lion.jpeg" width="80" alt="Lion 原始素材"> | <img src="src/main/res/drawable-nodpi/tiger.jpg" width="80" alt="Tiger 原始素材"> | <img src="src/main/res/drawable-nodpi/monkey.jpeg" width="80" alt="Monkey 原始素材"> | <img src="src/main/res/drawable-nodpi/dog.jpeg" width="80" alt="Dog 原始素材"> | <img src="src/main/res/drawable-nodpi/cat.png" width="80" alt="Cat 原始素材"> | <img src="src/main/res/drawable-nodpi/elephant.jpg" width="80" alt="Elephant 原始素材"> |

上表为课程素材预览，并非运行截图。应用图标由仓库内 `ic_android.xml` 矢量资源提供。

## 设备运行截图

下图由仪器测试通过 `UiAutomation.takeScreenshot()` 从设备采集。

| SimpleAdapter 动物列表 | 自定义 AlertDialog | XML 字体菜单 |
| --- | --- | --- |
| <img src="../docs/screenshots/lab3/01-simpleadapter.png" width="220" alt="SimpleAdapter 动物列表运行截图"> | <img src="../docs/screenshots/lab3/02-alertdialog.png" width="220" alt="自定义登录对话框运行截图"> | <img src="../docs/screenshots/lab3/03-xml-menu.png" width="220" alt="打开的 XML 菜单运行截图"> |

| ActionMode 多选 | RecyclerView 初始状态 | 新增记录并重建 Activity |
| --- | --- | --- |
| <img src="../docs/screenshots/lab3/04-actionmode.png" width="220" alt="选中两项的上下文操作模式运行截图"> | <img src="../docs/screenshots/lab3/05-recyclerview.png" width="220" alt="RecyclerView 六条初始记录运行截图"> | <img src="../docs/screenshots/lab3/06-recyclerview-added.png" width="220" alt="新增十条记录后的 RecyclerView 运行截图"> |

## 构建和启动

在仓库根目录使用 JDK 17、Android SDK 35：

```powershell
.\gradlew.bat :lab3:assembleDebug
.\gradlew.bat :lab3:installDebug
adb shell am start -n edu.android.experiments.lab3/.MainActivity
```

最低支持 Android 8.0（API 26）。目标为 API 35；主题保留课程示例的传统 ActionBar 布局。

## 操作与预期结果

1. **SimpleAdapter 列表与通知**：顺序显示 Lion、Tiger、Monkey、Dog、Cat、Elephant，文字在左、图片在右。点击任意项弹出该名称的 Toast，并发送同名通知。Android 13 及以上首次点击需允许通知权限；允许后会补发刚才选中的通知。拒绝权限时展示说明，列表仍可使用。系统关闭通知时也会提示。
2. **自定义 AlertDialog**：打开对话框，空白输入点击 Sign in 不关闭对话框并显示错误。输入用户名和任意非空密码后显示本地校验结果；Cancel 关闭。这里只演示界面与输入校验，不连接账号系统，不保存密码。
3. **XML 字体菜单**：打开右上角菜单，分别选择小、中、大，测试文字切换为 10、16、20sp；切换红、黑两种颜色。点击普通菜单项显示 Toast。旋转设备后字号和颜色保持。
4. **ActionMode**：长按 One，继续点选 Three，顶部显示“已选择 2 项”。点击删除按钮后仅剩 Two、Four、Five；旋转设备后删除结果仍保留。取消全部选中会退出 ActionMode。
5. **RecyclerView**：初始 6 条记录；连续点击“增加一条记录”可新增 Lion #7、Tiger #8 等记录。计数立即更新，自动滚动至新增记录；上下滚动后点击记录，Toast 应与当前名称一致。旋转设备后记录数量保留。离开该示例再重新打开会恢复默认演示数据。

## 实现说明

- `Animal` 统一维护名称、图片和稳定 ID，两个列表复用同一份初始映射。
- `AnimalAdapter` 在 `onBindViewHolder` 中重新绑定名称与图片，避免复用视图残留；点击监听使用 `getBindingAdapterPosition()` 并检查 `NO_POSITION`，不捕获过期位置。
- 新记录通过 `notifyItemInserted(index)` 更新，不依赖重建整个列表。
- 通知使用 API 26 通知渠道、不可变 `PendingIntent` 和 API 33 运行时权限。点击通知打开动物列表。每次选择更新同一条通知，避免刷满通知栏。
- 对话框使用 `DialogFragment` 管理生命周期；通过 Fragment Result 返回用户名，不返回密码。
- `Bundle` 保存本实验中需要跨 Activity 重建的字号、颜色、列表数量和删除结果。列表属于演示数据，不承诺跨全新启动持久化。

## 验证

设备或模拟器连接后，在仓库根目录运行：

```powershell
.\gradlew.bat :lab3:lintDebug :lab3:assembleDebugAndroidTest
.\gradlew.bat :lab3:connectedDebugAndroidTest
```

`ComponentBehaviorTest` 包含 7 个测试，覆盖 SimpleAdapter 名称顺序、通知标题及应用图标、动态增加 10 条记录并重建 Activity、滚动复用后点击对应的动物身份、精确删除非相邻多选项并重建、登录空值校验与正常结果、菜单样式在重建后恢复。通知测试在 API 33 及以上会为测试应用授予通知权限；拒绝权限的交互和视觉效果按上面的操作步骤进行设备验收。

测试会生成 6 张真实截图到应用外部专属目录 `files/screenshots/`，可通过 `adb pull /sdcard/Android/data/edu.android.experiments.lab3/files/screenshots/ docs/screenshots/lab3/` 导出。截图本身不替代功能断言。

测试源码存在不代表已执行；本次真实构建与设备验证情况以仓库根 README 的验证记录为准。
