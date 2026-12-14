# 期中实验：NotePad 记事本功能扩展

本实验以课程提供的 NotePad 为基础，完成笔记列表时间戳、标题或正文查询两项基本功能，并扩展出分类、待办与提醒、置顶、收藏、最近删除、批量管理、主题色和 TXT 导出等能力。应用名称为“一滴记”，使用 Java、XML、ContentProvider 和 SQLite 实现，数据保存在设备本地。

## 从课程 NotePad 到本实验

课程指定源码为 [fjnu-cse/NotePad](https://github.com/fjnu-cse/NotePad)，本次读取的版本是 `9279eab943f50012dd299df3417259e3478c8364`。本实验保留了原工程的数据契约和 Provider 主体，重新编写列表与编辑页面，并调整构建配置。

| 代码部分 | 沿用的内容 | 本实验的修改 |
| --- | --- | --- |
| [NotePad.java](src/main/java/com/example/android/notepad/NotePad.java) | 笔记字段、URI、MIME 类型的数据契约 | 更换 Provider authority，补充分类、完成状态和置顶字段 |
| [NotePadProvider.java](src/main/java/com/example/android/notepad/NotePadProvider.java) | URI 路由、SQLiteOpenHelper、增删改查接口 | 数据库升为 v5，保留旧记录，更新修改时间，调整变更通知及单条记录的条件组合 |
| [NotesList.java](src/main/java/com/example/android/notepad/NotesList.java) | 通过 ContentResolver 访问笔记的方式 | 重写列表，加入时间、摘要、搜索、分类筛选、排序、待办、批量与最近删除 |
| [NoteEditor.java](src/main/java/com/example/android/notepad/NoteEditor.java) | 使用单条笔记 URI 编辑记录的方式 | 重写编辑器，增加分类、导出及未保存提示 |

Java 包名保留为 `com.example.android.notepad`，安装包 ID 改为 `edu.android.experiments.midterm`，Provider authority 为 `edu.android.experiments.midterm.notes`。原代码中的 AOSP 版权头和 Apache 2.0 许可保留，来源说明见 [第三方说明](../THIRD_PARTY_NOTICES.md)。

## 数据结构：增加字段时保留旧笔记

数据文件仍为 `note_pad.db`，笔记表为 `notes`。列表和编辑器均经由 ContentResolver 调用 Provider，再由 Provider 操作 SQLite。

| 字段 | 含义 | 来源或默认值 |
| --- | --- | --- |
| `_id` | 笔记唯一标识 | 原工程主键；打开笔记时使用这个 ID |
| `title`、`note` | 标题、正文 | 原工程字段 |
| `created`、`modified` | 创建和修改时间 | 原工程字段，存储毫秒时间戳 |
| `category` | 分类 | 新增，默认“未分类” |
| `done` | 待办状态：`0` 普通、`1` 未完成、`2` 已完成 | 新增，默认 `0` |
| `pinned` | 是否置顶 | 新增，默认 `0` |
| `remind_at` / `remind_repeat` / `remind_days` | 提醒时间与循环方式 | 新增，默认 `0` |
| `deleted` / `deleted_at` | 软删除标记与删除时间（最近删除、30 天保留） | 新增，默认 `0` |
| `favorite` | 是否收藏 | 新增，默认 `0` |

原示例的升级逻辑会删除表后重建。本实验将 v2 起改为逐版本增加列，保留已有 `_id`、正文和时间数据；数据库当前版本为 v5，新增列包括分类、待办状态、置顶、提醒、软删除和收藏等字段。迁移逻辑位于 `NotePadProvider.DatabaseHelper.onUpgrade()`。迁移针对应用自身的旧数据库；由于安装包 ID 已更改，它不会自动读取另一个包名下的课程旧应用数据，也没有提供跨应用导入功能。

## 基本功能一：笔记条目显示时间戳

首页每条笔记显示标题、正文摘要、分类和“修改于 …”。列表时间采用相对显示：5 分钟内为“x 分钟前”，今天为“今天 HH:mm”，今年内为“M月d日”，更早为“yyyy年M月d日”；设置过提醒的待办还会在时间后追加“提醒 M月d日 HH:mm”。进入编辑器可以同时看到精确的创建与修改时间，相关代码在 [NoteUi.java](src/main/java/com/example/android/notepad/NoteUi.java)。

新增笔记时，Provider 用同一个当前时间补齐 `created` 和 `modified`。编辑保存时，`NoteEditor.save()` 提交标题、正文和扩展字段，Provider 的 `update()` 统一补写修改时间：

```java
values = new ContentValues(values);
values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
```

编辑器不会在普通保存操作中改写 `created`。因此创建时间用于记录笔记的起点，修改时间用于列表显示和“最近修改”排序。再次保存也会更新修改时间，包括先保存再导出的操作。

下图为列表截图，展示置顶、待办状态和修改时间。

<img src="../docs/screenshots/midterm/midterm-list.png" width="320" alt="笔记列表展示置顶、待办状态和修改时间" />

## 基本功能二：按标题或正文查询

搜索框的 `TextWatcher` 在输入变化后触发 `refresh()`。查询条件由 [NoteQuery.java](src/main/java/com/example/android/notepad/NoteQuery.java) 生成，同一个关键词同时匹配标题和正文：

```java
clauses.add("(title LIKE ? ESCAPE '\\' OR note LIKE ? ESCAPE '\\')");
String escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
values.add("%" + escaped + "%");
values.add("%" + escaped + "%");
```

`?` 对应 `selectionArgs`，输入的单引号不会被拼接进 SQL。`%`、`_` 和反斜杠被转义，输入 `100%_` 时查找的是这些字符本身。选定分类后，再附加 `AND category = ?`，因此关键词与分类可以同时使用。

清空关键词会取消文字筛选；如果仍选定某个分类，则继续显示该分类。没有匹配记录时，列表显示空结果提示。查询在单线程执行器中运行，每次查询记录递增序号，只接受最新序号的结果，避免快速输入时旧结果覆盖新结果。

下图输入“Android”，只剩一条正文包含该词的笔记，展示正文查询的实际效果（截图为演示数据：临时把“读书摘抄”的正文改为 Android note 后搜索；首次安装的示例数据仍为原摘抄）。

<img src="../docs/screenshots/midterm/midterm-search.png" width="320" alt="搜索正文中的 Android，列表只保留匹配的笔记" />

## 扩展功能：分类、待办、置顶与更多

### 分类

默认分类为“未分类、生活、学习、工作”，分类支持自定义管理：

- 在主页分类下拉或编辑器分类里点“＋ 新建分类”，可为新分类选择**颜色**和**图标**；
- 在“管理分类”里**长按自定义分类**可改名（改名后该分类下的笔记一并跟随）或删除（删除后该分类下的笔记移到“未分类”）；默认分类不可修改删除。

每条笔记左侧有一条与分类颜色一致的色条，分类名和图标也按分类着色。主页可按下拉框筛选分类，也可按“查看”下拉（修改时间/分类方式/创建时间/是否待办）配合正序/逆序图标排序。

<p align="center"><img src="../docs/screenshots/midterm/midterm-ext-category.png" width="320" alt="编辑器分类下拉：带颜色图标的分类与新建分类" /></p>

### 待办与提醒

长按笔记选择“设为待办”后，条目右侧出现空心圆。点击空心圆弹出完成对话框（长按按钮 1.5 秒，进度条+震动），完成后待办进入“最近删除”。已完成待办在最近删除里可“取消完成”，取消后回到主页列表。完成对话框内可“设置提醒时间”，支持日期/时间、日循环/周循环/持续几天；到点发出通知，点击通知自动置顶该笔记。日期与时间选择器整体较高，因此放在可滚动区域内，取消/确定按钮固定在底部，窄屏上也能点到。

<p align="center"><img src="../docs/screenshots/midterm/midterm-ext-todo.png" width="320" alt="待办完成对话框：长按完成、设置提醒时间" /></p>

### 置顶、收藏与最近删除

置顶笔记在所有排序方式下优先展示，标题右侧有深灰图钉。笔记可收藏，收藏页单独列出。删除笔记进入“最近删除”，保留 30 天后自动彻底删除；最近删除里可逐条或批量“还原/彻底删除”，已完成待办还可“取消完成”。

<p align="center"><img src="../docs/screenshots/midterm/midterm-ext-trash.png" width="320" alt="最近删除：剩余天数、还原/彻底删除" /></p>

### 批量管理与主题色

主页四点菜单可进入“批量管理”，勾选后批量删除、批量修改分类；最近删除里也可批量还原或批量彻底删除。“设置主题色”提供多套柔和背景色与配套按钮强调色，主页与编辑器同步生效。

<p align="center"><img src="../docs/screenshots/midterm/midterm-ext-theme.png" width="320" alt="设置主题色：背景色与按钮强调色" /></p>

列表条目的 ID 来自数据库 `_id`。点击条目时通过 `ContentUris.withAppendedId()` 打开对应记录，排序、搜索后不会把显示位置误当成笔记 ID。首次启动会生成一批覆盖上述状态的示例笔记，便于直接查看效果。

## 扩展功能：导出 UTF-8 文本

在编辑器点击“导出 TXT”时，应用先调用 `save()`，保存成功后再发出 `ACTION_CREATE_DOCUMENT`，由系统文件选择器决定保存位置。文件名取自标题，非法文件名字符替换为下划线；导出文本包含标题、分类、导出时间和正文。

用户选定 URI 后，写入方式如下，完整流程见 [NoteEditor.export() / onActivityResult()](src/main/java/com/example/android/notepad/NoteEditor.java)：

```java
try (OutputStream stream = getContentResolver().openOutputStream(data.getData(), "wt")) {
    if (stream == null) throw new java.io.IOException("No stream");
    stream.write(pendingExport.getBytes(StandardCharsets.UTF_8));
    pendingExport = null;
    toast("已导出 UTF-8 文本");
}
```

应用没有申请广泛的文件存储权限。取消文件选择时不写文件，但前一步已经保存的笔记仍然保留；设备缺少文件保存服务或写入失败时给出提示。本功能只导出单条笔记，不提供云备份或恢复。

## 编辑过程中的状态处理

“新建笔记”只打开空编辑器，点“保存”后才插入数据库，避免仅浏览编辑页就留下空记录。标题不能为空；布局中给标题设置 `maxLength="200"`，给正文设置 `maxLength="20000"`，以限制草稿状态大小。

返回时比较当前内容与进入页面或上次保存时的快照。有变动则提供“保存、放弃、继续编辑”三个选择。删除已保存笔记需要二次确认。草稿内容、当前笔记 URI 和分类写入 `onSaveInstanceState()`，供 Activity 重建恢复；这不是长期草稿备份，未保存内容不保证在强制结束后恢复。

页面布局见 [note_editor.xml](src/main/res/layout/note_editor.xml) 和 [notes_list.xml](src/main/res/layout/notes_list.xml)。编辑器外层使用 ScrollView，标题下有主题色分割线，正文有独立输入区域；列表条目采用白色圆角背景，把正文摘要和较小字号的时间信息区分开。Android 15 的系统栏和键盘 inset 在 `NoteUi.insets()` 中按版本处理。列表与编辑两个 Activity 在 AndroidManifest 中锁定竖屏；列表的“分类/查看”筛选栏在窄屏上缩小了字号并限制单行，避免文字折到第二行被裁切。

<p align="center"><img src="../docs/screenshots/midterm/midterm-editor.png" width="320" alt="编辑页：标题、分类下拉、时间与正文" /></p>

## 运行与复现

使用仓库根目录的 JDK 17 / Android SDK 35 构建环境，运行模块 `midterm`，应用入口为 `NotesList`。Windows 命令行可以执行：

```powershell
.\gradlew.bat :midterm:installDebug
.\gradlew.bat :midterm:connectedDebugAndroidTest
```

用于人工复核的操作路径如下；其中导出文件选择器尚未纳入本次自动设备测试：

1. 新建“复习 Android 数据存储”，正文填写“今晚练习参数化查询”，分类选“学习”并置顶，保存后观察列表的时间戳。
2. 再新建一条“待办”笔记并标记完成；回到首页检查两个条目的分类与完成状态。
3. 输入“参数化查询”，确认只保留第一条；清空文字，再选择“待办”分类，检查分类筛选。
4. 编辑第一条的正文并保存，检查创建时间保留、修改时间更新；切换三种排序，观察置顶条目仍位于前面。
5. 点“导出 TXT”，在系统选择器中保存，使用文本工具检查中文正文；再尝试取消导出、放弃未保存改动以及取消/确认删除。

## 已执行的测试及边界

2026-11-29 在 Android 9 / API 28、1080 × 1920、420 dpi 模拟器上执行了以下 **4 项仪器测试，全部通过**。测试源码为 [NotePadIntegrationTest.java](src/androidTest/java/com/example/android/notepad/NotePadIntegrationTest.java) 和 [NotePadUiTest.java](src/androidTest/java/com/example/android/notepad/NotePadUiTest.java)。

| 测试方法 | 实际验证内容 |
| --- | --- |
| `crudSearchTimestampsAndMetadata` | 插入、查询、修改和删除笔记；创建/修改时间初始化；普通保存后创建时间不变；标题、正文、单引号、`%`、`_` 查询；完成状态更新 |
| `versionTwoUpgradePreservesExistingNotes` | 在隔离的内存数据库中创建 v2 表并写入旧记录，执行升级后核对正文、创建时间和新增列默认值 |
| `itemUriCannotUpdateOtherNotesThroughOrSelection` | 对单条笔记 URI 附加含 `OR` 的条件，确认更新只影响目标记录，不改动第二条笔记 |
| `listEditorSearchAndDraftRecreation` | 打开列表和编辑页，正文关键词筛选到一条记录；重建编辑 Activity 后标题和正文草稿保留；采集本报告中的三张截图 |

本模块 APK 编译成功，Lint 为 0 个 error、23 个 warning；详细构建环境见 [验证记录](../docs/VERIFICATION.md)。2026-12-14 在 Android 15 / API 35（MuMu，1080×1920，竖屏）上人工复核了列表、搜索、分类、待办与提醒、最近删除、主题色、批量管理和编辑器，本文截图均重新采集于该环境；系统栏/键盘适配细节和系统导出选择器仍未纳入自动仪器测试。上表的数据迁移测试验证的是升级函数与数据保留，不等同于已经完成从另一个包名的旧应用导入笔记。
