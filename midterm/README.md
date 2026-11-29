# 期中实验：NotePad 记事本功能扩展

本实验以课程提供的 NotePad 为基础，完成笔记列表时间戳、标题或正文查询两项基本功能，并增加分类、待办状态、置顶排序和 TXT 导出。应用名称为“拾记 · NotePad”，使用 Java、XML、ContentProvider 和 SQLite 实现，数据保存在设备本地。

## 从课程 NotePad 到本实验

课程指定源码为 [fjnu-cse/NotePad](https://github.com/fjnu-cse/NotePad)，本次读取的版本是 `9279eab943f50012dd299df3417259e3478c8364`。本实验保留了原工程的数据契约和 Provider 主体，重新编写列表与编辑页面，并调整构建配置。

| 代码部分 | 沿用的内容 | 本实验的修改 |
| --- | --- | --- |
| [NotePad.java](src/main/java/com/example/android/notepad/NotePad.java) | 笔记字段、URI、MIME 类型的数据契约 | 更换 Provider authority，补充分类、完成状态和置顶字段 |
| [NotePadProvider.java](src/main/java/com/example/android/notepad/NotePadProvider.java) | URI 路由、SQLiteOpenHelper、增删改查接口 | 数据库升为 v3，保留旧记录，更新修改时间，调整变更通知及单条记录的条件组合 |
| [NotesList.java](src/main/java/com/example/android/notepad/NotesList.java) | 通过 ContentResolver 访问笔记的方式 | 重写列表，加入时间、摘要、搜索、分类筛选与排序 |
| [NoteEditor.java](src/main/java/com/example/android/notepad/NoteEditor.java) | 使用单条笔记 URI 编辑记录的方式 | 重写编辑器，增加分类、待办、置顶、导出及未保存提示 |

Java 包名保留为 `com.example.android.notepad`，安装包 ID 改为 `edu.android.experiments.midterm`，Provider authority 为 `edu.android.experiments.midterm.notes`。原代码中的 AOSP 版权头和 Apache 2.0 许可保留，来源说明见 [第三方说明](../THIRD_PARTY_NOTICES.md)。

## 数据结构：增加字段时保留旧笔记

数据文件仍为 `note_pad.db`，笔记表为 `notes`。列表和编辑器均经由 ContentResolver 调用 Provider，再由 Provider 操作 SQLite。

| 字段 | 含义 | 来源或默认值 |
| --- | --- | --- |
| `_id` | 笔记唯一标识 | 原工程主键；打开笔记时使用这个 ID |
| `title`、`note` | 标题、正文 | 原工程字段 |
| `created`、`modified` | 创建和修改时间 | 原工程字段，存储毫秒时间戳 |
| `category` | 分类 | 新增，默认“生活” |
| `done` | 待办是否完成 | 新增，默认 `0` |
| `pinned` | 是否置顶 | 新增，默认 `0` |

原示例的升级逻辑会删除表后重建。本实验将 v2 → v3 改为增加列，保留已有 `_id`、正文和时间数据：

```java
if (oldVersion < 3) {
    db.execSQL("ALTER TABLE notes ADD COLUMN category TEXT NOT NULL DEFAULT '生活'");
    db.execSQL("ALTER TABLE notes ADD COLUMN done INTEGER NOT NULL DEFAULT 0");
    db.execSQL("ALTER TABLE notes ADD COLUMN pinned INTEGER NOT NULL DEFAULT 0");
}
```

这段代码位于 `NotePadProvider.DatabaseHelper.onUpgrade()`。迁移针对应用自身的旧数据库；由于安装包 ID 已更改，它不会自动读取另一个包名下的课程旧应用数据，也没有提供跨应用导入功能。

## 基本功能一：笔记条目显示时间戳

首页每条笔记显示标题、正文摘要、分类和“修改于 yyyy-MM-dd HH:mm:ss”。进入编辑器可以同时看到创建时间与修改时间。时间采用设备本地时区格式化，相关代码在 [NoteUi.time()](src/main/java/com/example/android/notepad/NoteUi.java)。

新增笔记时，Provider 用同一个当前时间补齐 `created` 和 `modified`。编辑保存时，`NoteEditor.save()` 提交标题、正文和扩展字段，Provider 的 `update()` 统一补写修改时间：

```java
values = new ContentValues(values);
values.put(NotePad.Notes.COLUMN_NAME_MODIFICATION_DATE, System.currentTimeMillis());
```

编辑器不会在普通保存操作中改写 `created`。因此创建时间用于记录笔记的起点，修改时间用于列表显示和“最近修改”排序。再次保存也会更新修改时间，包括先保存再导出的操作。

下图中，“复习 Android 数据存储”被置顶；“周末阅读计划”属于待办分类且已完成。两条记录都显示修改时间。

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

下图输入“参数化查询”，只剩一条笔记。这个词出现在正文中，标题不包含它，因此截图展示了正文查询的实际效果。

<img src="../docs/screenshots/midterm/midterm-search.png" width="320" alt="搜索正文中的参数化查询，列表只保留匹配的笔记" />

## 扩展功能：分类、待办与置顶排序

编辑器中选择“生活、学习、工作、待办”之一，分类随笔记一起保存。首页的分类下拉框用于筛选。当前分类是固定选项，不包含新增、改名或删除自定义分类的管理页面。

“待办已完成”仅在分类为“待办”时启用；切换到其他分类会取消完成状态。保存时再次检查分类，防止普通笔记携带待办完成标记：

```java
values.put("category", category.getSelectedItem().toString());
values.put("pinned", pinned.isChecked() ? 1 : 0);
values.put("done", category.getSelectedItem().toString().equals("待办") && done.isChecked() ? 1 : 0);
```

置顶笔记在所有排序方式下优先展示。随后可以按修改时间降序、创建时间升序或标题顺序排序，最后以 `_id DESC` 固定相同排序值下的顺序。`NotesList` 用 SharedPreferences 保存排序选项，下次打开时恢复；这项偏好不改变笔记内容。

列表条目的 ID 来自数据库 `_id`。点击条目时通过 `ContentUris.withAppendedId()` 打开对应记录，排序、搜索后不会把显示位置误当成笔记 ID。

下图为编辑器，显示“学习”分类、已勾选的置顶状态、创建/修改时间和正文。非待办分类下的完成复选框处于禁用状态。

<img src="../docs/screenshots/midterm/midterm-editor.png" width="320" alt="笔记编辑器显示分类、置顶、时间和正文" />

三张图片均采集自 Android 9 模拟器中的真实应用。两条样例笔记由仪器测试建立，测试结束会清理；新安装应用默认显示空列表。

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

返回时比较当前内容与进入页面或上次保存时的快照。有变动则提供“保存、放弃、继续编辑”三个选择。删除已保存笔记需要二次确认。草稿内容、当前笔记 URI、分类、置顶和待办状态写入 `onSaveInstanceState()`，供 Activity 重建恢复；这不是长期草稿备份，未保存内容不保证在强制结束后恢复。

页面布局见 [note_editor.xml](src/main/res/layout/note_editor.xml) 和 [notes_list.xml](src/main/res/layout/notes_list.xml)。编辑器外层使用 ScrollView，正文有独立输入区域；列表条目采用白色圆角背景，把正文摘要和较小字号的时间信息区分开。Android 15 的系统栏和键盘 inset 在 `NoteUi.insets()` 中按版本处理。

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

本模块 APK 编译成功，Lint 为 0 个 error、23 个 warning；详细构建环境见 [验证记录](../docs/VERIFICATION.md)。当前没有在 Android 15 设备上实测系统栏行为，也没有自动操作系统导出选择器。上表的数据迁移测试验证的是升级函数与数据保留，不等同于已经完成从另一个包名的旧应用导入笔记。
