# 实验 1：创建并运行第一个 Android 工程

本实验对应“Android 开发基础”：建立 Android 应用工程，完成构建、安装和启动，并将源码同步到 GitHub。应用显示 `Hello, Android!`；点击按钮后弹出问候 Toast，同时更新页面上的点击次数，用来验证 XML 资源、Activity 和事件监听之间的连接。

## 一、实验要求与完成内容

| 课件要求 | 本工程中的对应内容 |
| --- | --- |
| 准备 Android 开发环境 | JDK 17、SDK Platform 35、Build Tools 34.0.0；工程支持 Android Studio 导入 |
| 创建第一个 Android 工程 | 独立的 `lab1` 应用模块，包名 `edu.android.experiments.lab1` |
| 将工程同步到 GitHub | 源码位于公开仓库 [Android-Exp/lab1](https://github.com/Dugu-zengzhang/Android-Exp/tree/main/lab1) |
| 编写工程忽略文件 | 根目录 [`.gitignore`](../.gitignore) 排除构建目录、IDE 缓存、日志、本机 SDK 路径和环境密钥 |

本次构建验证使用 Gradle 命令行和 Android 模拟器。使用 Android Studio 时，可打开仓库根目录导入工程。

## 二、从启动入口到界面

桌面点击应用图标后，系统通过 [AndroidManifest.xml](src/main/AndroidManifest.xml) 中的 `MAIN` 和 `LAUNCHER` 声明找到 `MainActivity`。`onCreate()` 再调用 `setContentView(R.layout.activity_main)` 加载布局。

界面使用 [activity_main.xml](src/main/res/layout/activity_main.xml) 定义：外层 `ScrollView` 容纳窄屏或较大字体下的内容，内层纵向 `LinearLayout` 依次放置实验标签、欢迎文字、实验说明、按钮和计数。文字资源集中在 [strings.xml](src/main/res/values/strings.xml)，Java 代码通过资源 ID 查找和更新控件。

| 文件 | 在此次实验中承担的工作 |
| --- | --- |
| [build.gradle](build.gradle) | 声明 Android 应用插件、包名、SDK 和 Java 17 编译选项 |
| [MainActivity.java](src/main/java/edu/android/experiments/lab1/MainActivity.java) | 加载界面，响应按钮，保存并恢复计数 |
| [activity_main.xml](src/main/res/layout/activity_main.xml) | 定义控件顺序、尺寸、间距和资源引用 |
| [AndroidManifest.xml](src/main/AndroidManifest.xml) | 声明应用名称、图标和可由桌面启动的 Activity |

## 三、按钮事件与状态保存

按钮的行为由 `MainActivity.onCreate()` 注册。每次点击先增加计数，再刷新页面，最后显示 Toast：

```java
findViewById(R.id.hello_button).setOnClickListener(view -> {
    clickCount++;
    updateCount();
    Toast.makeText(this, R.string.welcome_message, Toast.LENGTH_SHORT).show();
});
```

`updateCount()` 把 `clickCount` 填入字符串资源，显示为“已打招呼 1 次”等文字。Toast 是短暂反馈，计数则保留在当前界面，便于观察事件是否执行。

为了处理 Activity 重建，代码将计数放进 `Bundle`：

```java
@Override
protected void onSaveInstanceState(Bundle state) {
    state.putInt(STATE_COUNT, clickCount);
    super.onSaveInstanceState(state);
}
```

`onCreate()` 中对应的恢复语句为：

```java
clickCount = state == null ? 0 : state.getInt(STATE_COUNT);
```

这保存的是 Activity 的实例状态，适用于旋转屏幕等重建场景。计数没有写入数据库或偏好设置，用户结束任务后重新打开应用时不保证保留。

## 四、构建和运行过程

在 Android Studio 中打开**仓库根目录**，将 Gradle JDK 设为 17，配置 SDK 后选择 `lab1` 运行。仓库已包含 Gradle Wrapper，无需另装指定版本的系统 Gradle。

也可以在仓库根目录执行以下 PowerShell 命令：

```powershell
.\gradlew.bat :lab1:assembleDebug
adb install -r .\lab1\build\outputs\apk\debug\lab1-debug.apk
adb shell am start -n edu.android.experiments.lab1/.MainActivity
```

需要 SDK 的 `platform-tools` 已加入当前进程 PATH，且 `adb devices` 能看到设备。macOS/Linux 将构建命令替换为 `./gradlew :lab1:assembleDebug`。最低运行版本为 Android 8.0（API 26）。

## 五、运行结果

以下截图取自 Android 9（API 28）模拟器。按钮已点击一次，页面显示“已打招呼 1 次”，底部同时出现“你好，Android!”的 Toast。

<img src="../docs/screenshots/lab1/hello.png" alt="实验1：点击一次后，页面计数为1并出现问候Toast" width="300" />

| 检查项目 | 实际结果 |
| --- | --- |
| Debug 构建 | 成功生成 `lab1-debug.apk` |
| 安装与启动 | 安装成功，进入 `MainActivity`，欢迎文字与按钮正常显示 |
| 点击事件 | 点击后计数从 0 变为 1，Toast 正常显示 |
| Lint | 0 error、2 warning，详见[统一验证记录](../docs/VERIFICATION.md) |
| 旋转恢复 | 已实现 Bundle 保存/恢复；本模块本轮未单独执行旋转验收 |

## 六、实验分析

这个应用把最基本的开发过程串起来：Gradle 负责将源码和资源打包，Manifest 指定系统入口，XML 定义界面结构，Activity 负责事件和状态。通过同时观察 Toast 和计数，可以区分“按钮点击已响应”与“页面数据已更新”。

工程同步时只上传可复现构建所需的源码、资源和 Wrapper。APK、`local.properties`、构建缓存和 PAT 不进入仓库，其他设备克隆后应配置自己的 SDK 路径再构建。
