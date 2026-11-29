# 实验 3：列表、对话框与菜单组件

本实验完成《Android 界面组件实验》中的五项任务：用 `SimpleAdapter` 显示动物列表并发送通知、自定义登录对话框、通过 XML 菜单修改文字样式、使用 `ActionMode` 多选删除，以及用 `RecyclerView` 展示可以动态增加的数据。

实验重点是把用户操作连接到组件状态：点击哪一行，Toast 和通知就显示哪一行的名称；选择哪些行，删除时就只移除这些行；列表滚动复用后，点击结果仍要对应当前显示的数据。实现采用 Java 与 XML，入口为 [MainActivity.java](src/main/java/edu/android/experiments/lab3/MainActivity.java)，首页的五个按钮分别进入以下示例。

## 运行本实验

在 Android Studio 中打开仓库根目录，选择 `lab3` 运行配置；也可在根目录执行：

```powershell
.\gradlew.bat :lab3:assembleDebug
.\gradlew.bat :lab3:installDebug
adb shell am start -n edu.android.experiments.lab3/.MainActivity
```

编译使用 JDK 17、SDK Platform 35 和 Build Tools 34.0.0。应用包名为 `edu.android.experiments.lab3`，最低支持 API 26。本次实际运行设备为 Android 9 / API 28 模拟器，截图尺寸 1080 × 1920、密度 420 dpi。

## 一、SimpleAdapter：从一行数据到一条通知

### 列表数据与行布局

进入“1. SimpleAdapter 列表与通知”，可以看到 Lion、Tiger、Monkey、Dog、Cat、Elephant 六行。每行左侧为名称，右侧为课程附件中的图片。

[Animal.java](src/main/java/edu/android/experiments/lab3/Animal.java) 维护名称与图片资源的一一对应关系；[row_animal.xml](src/main/res/layout/row_animal.xml) 使用横向 `LinearLayout`，名称设置 `layout_width="0dp"`、`layout_weight="1"`，占用图片以外的剩余宽度；右侧 `ImageView` 固定为 56dp × 56dp，使用 `centerCrop` 显示图片。

[AnimalListActivity.java](src/main/java/edu/android/experiments/lab3/AnimalListActivity.java) 将每个动物转换成包含 `name`、`image` 的 Map，再建立字段与控件的映射：

```java
SimpleAdapter adapter = new SimpleAdapter(this, rows, R.layout.row_animal,
        new String[]{"name", "image"}, new int[]{R.id.animal_name, R.id.animal_image});
list.setAdapter(adapter);
```

这里两个数组的顺序必须一致：`name` 对应 `animal_name`，`image` 对应 `animal_image`。行点击回调从 `rows.get(position)` 取得本次选中的名称，先显示 Toast，再进入通知处理逻辑。

### 通知标题、图标与权限

点击 Lion 后，Toast 显示 `Lion`，通知标题也为 `Lion`，正文为“你选择了 Lion，点击通知可再次查看动物列表。”。通知的小图标使用 `R.drawable.ic_android`，与 [AndroidManifest.xml](src/main/AndroidManifest.xml) 中应用的 `android:icon` 一致：

```java
manager.notify(1, new NotificationCompat.Builder(this, CHANNEL)
        .setSmallIcon(R.drawable.ic_android)
        .setContentTitle(name)
        .setContentText(getString(R.string.notification_body, name))
        .setContentIntent(content)
        .setAutoCancel(true)
        .build());
```

通知渠道 ID 为 `animal_selection`，在 Activity 创建时注册。固定通知 ID 为 `1`，因此再次选择 Tiger 会更新同一条通知。`content` 是打开动物列表的不可变 `PendingIntent`，点击通知后可回到列表。

API 33 及以上先检查 `POST_NOTIFICATIONS` 权限。没有权限时，保存本次选择的 `pendingName` 并请求权限；允许后补发该动物的通知，拒绝后提示“通知权限未开启”，列表和 Toast 仍可使用。系统整体关闭应用通知时，`areNotificationsEnabled()` 会触发另一条提示。本次 API 28 测试验证了通知内容与图标，**API 33 的允许、拒绝交互尚未在对应版本设备上执行**。

<img src="../docs/screenshots/lab3/01-simpleadapter.png" width="300" alt="SimpleAdapter显示六种动物，名称在左、原始图片在右" />

## 二、AlertDialog：加载自定义布局并保留错误输入

进入“2. 自定义 AlertDialog”，点击“显示登录对话框”。[dialog_sign_in.xml](src/main/res/layout/dialog_sign_in.xml) 定义黄色 `ANDROID APP` 标题、Username 和 Password 输入框；密码框使用 `textPassword` 输入类型。Cancel 直接关闭对话框，Sign in 执行本地输入校验。

[SignInDialog.java](src/main/java/edu/android/experiments/lab3/SignInDialog.java) 继承 `DialogFragment`，通过课件要求的 `setView()` 将该布局放进对话框：

```java
View form = getLayoutInflater().inflate(R.layout.dialog_sign_in, null);
// 省略用户名、密码输入框的引用，以下展示自定义布局的装入过程。
AlertDialog dialog = new AlertDialog.Builder(requireContext())
        .setView(form)
        .setNegativeButton(R.string.cancel, null)
        .setPositiveButton(R.string.sign_in, null)
        .create();
```

正按钮最初不绑定监听器，等对话框显示后，再通过 `getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(...)` 设置校验。这样空输入时可以在 `EditText` 上显示错误并直接返回，不会像默认正按钮行为那样立即关闭对话框。

操作结果如下：

- 用户名为空或只有空格：提示“请输入用户名”，焦点回到用户名框。
- 密码为空：提示“请输入密码”，保留对话框。
- 两项均非空：通过 Fragment Result 返回用户名，页面显示“输入校验通过，欢迎 Android（本地演示）”一类结果，随后关闭对话框。

这一部分只实现对话框和输入校验，没有连接账号服务，也不判断密码是否属于某个真实账号。返回数据不含密码；密码框通过 `android:saveEnabled="false"` 禁止保存视图状态，成功处理后清空文本。

<img src="../docs/screenshots/lab3/02-alertdialog.png" width="300" alt="黄色ANDROID APP标题、用户名与密码输入框组成的自定义对话框" />

## 三、XML 菜单：改变测试文字的字号与颜色

进入“3. XML 字体菜单”，打开选项菜单。菜单结构定义在 [font_menu.xml](src/main/res/menu/font_menu.xml)，包括“字体大小”“普通菜单项”“字体颜色”。字号和颜色子菜单均使用 `checkableBehavior="single"`，用于显示当前选择。

[MenuActivity.java](src/main/java/edu/android/experiments/lab3/MenuActivity.java) 在 `onCreateOptionsMenu()` 中加载 XML，并按菜单项 ID 修改状态：

```java
if (id == R.id.font_small) fontSize = 10;
else if (id == R.id.font_medium) fontSize = 16;
else if (id == R.id.font_large) fontSize = 20;
else if (id == R.id.color_red) fontColor = Color.RED;
else if (id == R.id.color_black) fontColor = Color.BLACK;
```

随后 `updateText()` 调用 `sample.setTextSize(fontSize)` 和 `sample.setTextColor(fontColor)`。此处单参数 `setTextSize()` 的单位为 sp，与课件要求的 10、16、20 号显示选项对应。普通菜单项单独显示“你点击了普通菜单项”的 Toast，不修改文字样式。

初始状态为 16sp、黑色。选择“大（20sp）”和“红色”后，测试文字变为红色大字；旋转设备时，`font_size` 和 `font_color` 通过 `Bundle` 保存和恢复，菜单勾选状态也据此更新。截图展示红色测试文字及已打开的菜单。

<img src="../docs/screenshots/lab3/03-xml-menu.png" width="300" alt="测试文字显示红色，选项菜单包含字体大小、普通菜单项与字体颜色" />

## 四、ActionMode：多选状态与精确删除

进入“4. ActionMode 多选菜单”，列表初始为 One、Two、Three、Four、Five。长按 One 后进入上下文操作模式，再点击 Three，顶部显示“已选择 2 项”，两项背景变蓝。点击垃圾桶后应只剩 Two、Four、Five。

[ActionModeActivity.java](src/main/java/edu/android/experiments/lab3/ActionModeActivity.java) 使用 `ListView.CHOICE_MODE_MULTIPLE_MODAL` 和 `MultiChoiceModeListener`：创建操作模式时加载 [selection_menu.xml](src/main/res/menu/selection_menu.xml)，选中状态变化时通过 `getCheckedItemCount()` 更新标题，取消全部选中则结束模式。

删除时不能从头到尾直接移除选中位置，否则前一项删除后，后一项的索引会发生偏移。实现从列表末尾倒序删除：

```java
SparseBooleanArray selected = list.getCheckedItemPositions();
int count = list.getCheckedItemCount();
for (int i = items.size() - 1; i >= 0; i--) {
    if (selected.get(i)) items.remove(i);
}
mode.finish();
adapter.notifyDataSetChanged();
```

剩余条目保存在 `onSaveInstanceState()` 中，因此 Activity 重建后仍保留删除结果。这里保存的是演示页面的临时状态；退出页面后重新进入，会重新建立五项初始数据。

<img src="../docs/screenshots/lab3/04-actionmode.png" width="300" alt="ActionMode选中One和Three，顶部显示已选择2项以及删除按钮" />

## 五、RecyclerView：新增记录、视图复用与点击对象

进入“5. RecyclerView 动态列表”，初始仍为六种动物。页面采用 `LinearLayoutManager`，行布局继续复用 `row_animal.xml`。[AnimalAdapter.java](src/main/java/edu/android/experiments/lab3/AnimalAdapter.java) 的 `AnimalViewHolder` 保存名称和图片控件；每次 `onBindViewHolder()` 都重新设置名称、图片和选中状态，避免旧行的显示状态残留到新行。

点击“增加一条记录”，第七条为 `Lion #7`，随后为 `Tiger #8`、`Monkey #9` 等，图片按六种动物循环使用，ID 则随记录递增。新增操作直接通知插入位置：

```java
void append(Animal animal) {
    int index = animals.size();
    animals.add(animal);
    notifyItemInserted(index);
}
```

[RecyclerActivity.java](src/main/java/edu/android/experiments/lab3/RecyclerActivity.java) 随后更新总数，并调用 `smoothScrollToPosition()` 滚动至新记录。这里不需要重建整个 Adapter。

滚动复用后，ViewHolder 原先绑定的位置可能已经改变，所以点击监听不捕获绑定时的 `position`，而是在点击发生时读取当前位置：

```java
view.setOnClickListener(clicked -> {
    int position = getBindingAdapterPosition();
    if (position != RecyclerView.NO_POSITION) listener.onClick(animals.get(position));
});
```

点击记录时，Toast 和页面“最近点击”文字同时显示当前动物名称。记录数量及最近点击名称会跨 Activity 重建恢复；重新打开一个全新的示例页面则回到六条初始记录。

| 初始六条记录 | 连续新增十条并重建后的十六条记录 |
| --- | --- |
| <img src="../docs/screenshots/lab3/05-recyclerview.png" width="300" alt="RecyclerView初始六条动物记录" /> | <img src="../docs/screenshots/lab3/06-recyclerview-added.png" width="300" alt="RecyclerView共16条记录，已滚动到新增记录区域" /> |

## 课程图片的使用

`实验3图片.zip` 中的六张原图均已使用，保存在 `src/main/res/drawable-nodpi/`。SimpleAdapter 与 RecyclerView 共用这组资源，没有替换图片或重绘。以下是素材本身的预览，应用的真实运行截图见上文。

| Lion | Tiger | Monkey | Dog | Cat | Elephant |
| --- | --- | --- | --- | --- | --- |
| <img src="src/main/res/drawable-nodpi/lion.jpeg" width="80" alt="Lion原始素材" /> | <img src="src/main/res/drawable-nodpi/tiger.jpg" width="80" alt="Tiger原始素材" /> | <img src="src/main/res/drawable-nodpi/monkey.jpeg" width="80" alt="Monkey原始素材" /> | <img src="src/main/res/drawable-nodpi/dog.jpeg" width="80" alt="Dog原始素材" /> | <img src="src/main/res/drawable-nodpi/cat.png" width="80" alt="Cat原始素材" /> | <img src="src/main/res/drawable-nodpi/elephant.jpg" width="80" alt="Elephant原始素材" /> |

文件 SHA-256 已与附件逐一比对，结果一致，详见 [素材清单](../docs/ASSETS.md)。应用与通知使用的 [ic_android.xml](src/main/res/drawable/ic_android.xml) 是独立的安卓图标资源，动物图片不充当通知小图标。

## 已执行的验证与结果

2026-11-29 在 API 28 模拟器上运行了 [ComponentBehaviorTest.java](src/androidTest/java/edu/android/experiments/lab3/ComponentBehaviorTest.java)，最终结果为 **`OK (7 tests)`**。六张运行截图均由测试调用 `UiAutomation.takeScreenshot()` 采集。

| 测试内容 | 实际检查结果 |
| --- | --- |
| SimpleAdapter 数据 | 共有6条，首项为 Lion，末项为 Elephant |
| 动物通知 | 点击 Lion 后存在一条通知；标题为 Lion，小图标与应用图标资源一致，且具有打开页面的 PendingIntent |
| 动态新增及重建 | 从6条增至16条；Activity重建后仍为16条，最后一条稳定ID为15 |
| 滚动后的点击对象 | 新增至18条，依次定位索引17、0、12、5，绑定名称和点击结果分别为 Elephant #18、Lion、Lion #13、Elephant |
| ActionMode 删除 | 选中索引0和2后删除，精确剩下 Two、Four、Five；重建后数量仍为3 |
| 对话框校验 | 空表单点击 Sign in 后仍显示输入框；填写后返回用户名对应的本地校验结果 |
| 菜单状态恢复 | 设置20sp及红色，重建后字号和颜色保持 |

本模块 APK、测试 APK 已编译成功，Lint 为 0 error、2 warning。Android 13+ 通知权限弹窗和 Android 15 系统栏效果不在本次 API 28 运行验证范围内。完整环境与构建记录见 [验证记录](../docs/VERIFICATION.md)。

连接设备后，可在仓库根目录复现：

```powershell
.\gradlew.bat :lab3:assembleDebug :lab3:lintDebug :lab3:assembleDebugAndroidTest
.\gradlew.bat :lab3:connectedDebugAndroidTest
```

截图输出到应用外部专属目录 `files/screenshots/`，可导出到仓库文档目录：

```powershell
adb pull /sdcard/Android/data/edu.android.experiments.lab3/files/screenshots/. docs/screenshots/lab3/
```

## 本实验的实现结论

SimpleAdapter 适合这里固定的字段映射，RecyclerView 则把创建视图、绑定数据和局部更新明确分开。两种列表都能显示同一组动物，但动态列表还需要处理稳定 ID、插入通知和点击时的位置变化。ActionMode 的关键在于把选中状态和实际数据删除对应起来；对话框的关键在于让校验失败时仍能继续输入。
