# 实验 4：Android Intent

本实验完成《Android Intent 实验》中的两项任务：用系统照片选择器（Photo Picker）选图并预览，以及用隐式 Intent 搭建一个调用浏览器、拨号、短信、地图、邮件、分享和系统设置的“Intent 工具箱”。

实验重点是理解显式 / 隐式 Intent 的启动方式、Action / Data / MIME Type 的匹配规则，以及 Activity Result API 在“启动—返回结果”中的用法；同时演示目标应用缺失时的异常处理。实现采用 Java 与 XML，入口为 [MainActivity.java](src/main/java/edu/android/experiments/lab4/MainActivity.java)。

<p align="center"><img src="screenshots/01-home.png" width="300" alt="实验4首页：两个入口" /></p>

## 运行本实验

在 Android Studio 中打开仓库根目录，选择 `lab4` 运行配置；也可在根目录执行：

```powershell
.\gradlew.bat :lab4:assembleDebug
.\gradlew.bat :lab4:installDebug
adb shell am start -n edu.android.experiments.lab4/.MainActivity
```

编译使用 JDK 17、SDK Platform 35。应用包名为 `edu.android.experiments.lab4`，最低支持 API 26。

## 一、Photo Picker：选图与预览

入口在 [PhotoPickerActivity.java](src/main/java/edu/android/experiments/lab4/PhotoPickerActivity.java)。用 Activity Result API 注册 `ActivityResultContracts.PickVisualMedia`，点击按钮时以 `ImageOnly` 发起选择：

```java
private final ActivityResultLauncher<PickVisualMediaRequest> picker =
        registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) { selected = uri; render(); }
        });
```

- 系统在 Android 13+ 打开系统照片选择器；更低版本自动回退到 `ACTION_OPEN_DOCUMENT` 的文件选择界面。
- 选中后回到本页，用 `ContentResolver.openInputStream()` + `BitmapFactory.decodeStream()` 解码显示预览；再次选择会覆盖上一次结果。
- 初始状态显示“暂无图片”和“选择图片”按钮；已有图片时改为“已选图片 + 重新选择”按钮。
- 选中的 URI 写入 `onSaveInstanceState`，旋转屏幕后仍能恢复预览。

<p align="center">
  <img src="screenshots/02-photo-empty.png" width="240" alt="暂无图片" />
  <img src="screenshots/03-photo-picker.png" width="240" alt="系统照片选择器" />
  <img src="screenshots/04-photo-selected.png" width="240" alt="已选图片并预览" />
</p>

## 二、Intent 工具箱：隐式 Intent

入口在 [IntentToolboxActivity.java](src/main/java/edu/android/experiments/lab4/IntentToolboxActivity.java)，七个按钮分别发出不同的隐式 Intent：

| 按钮 | Action | Data / 说明 |
| --- | --- | --- |
| 打开网页 | `ACTION_VIEW` | `https://www.android.com/` |
| 打开拨号界面 | `ACTION_DIAL` | `tel:10086`，只填入号码不直接拨打 |
| 编辑短信 | `ACTION_SENDTO` | `smsto:10086` + `sms_body` 预填内容 |
| 打开地图 | `ACTION_VIEW` | `geo:0,0?q=天安门` 搜索位置 |
| 编辑邮件 | `ACTION_SENDTO` | `mailto:` + 主题与正文 |
| 分享文本 | `ACTION_SEND` | `text/plain` + `EXTRA_TEXT` |
| 打开系统设置 | `Settings.ACTION_SETTINGS` | 设备设置页 |

所有跳转都用 `try / startActivity / catch (ActivityNotFoundException)` 包起来，设备上没有能处理该操作的应用时弹出提示，而不是崩溃。

<p align="center"><img src="screenshots/05-toolbox.png" width="300" alt="Intent 工具箱：七个按钮" /></p>
