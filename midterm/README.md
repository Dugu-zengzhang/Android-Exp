# 期中实验：拾记 · NotePad

基于课程指定 [fjnu-cse/NotePad](https://github.com/fjnu-cse/NotePad) 扩展，原始提交 `9279eab943f50012dd299df3417259e3478c8364`。保留 `NotePad.java` 数据契约、`NotePadProvider.java` 的 URI 路由 / SQLite / ContentResolver 结构和原始版权头；重新实现列表及编辑器，移植到现代 Gradle 工程。具体来源见 [THIRD_PARTY_NOTICES](../THIRD_PARTY_NOTICES.md)。

## 功能与评分细则对应

| 评分项 | 实现 | 关键代码 |
| --- | --- | --- |
| 时间戳（5分） | 每条笔记显示最近修改时间；编辑器展示创建和修改时间；编辑保持创建时间不变 | `NotesList`、`NoteUi.time`、`NotePadProvider.update` |
| 搜索（5分） | 输入即按标题 **或正文** 检索，可与分类叠加；空输入恢复列表；空结果提示 | `NoteQuery`、`NotesList.refresh` |
| 扩展（最高8分） | 分类管理、待办状态、置顶与三种排序、TXT导出、列表和编辑器美化 | `NoteEditor`、`NotesList` |
| README（2分） | 功能说明、实现细节、运行步骤、验证方法和实际运行截图 | 本文件及根目录文档 |

分值仅说明评分项对应关系，不代表已获得分数。

## 实际运行截图

| 列表与时间戳 | 编辑与分类 | 正文关键词搜索 |
| --- | --- | --- |
| <img src="../docs/screenshots/midterm/midterm-list.png" width="260" alt="笔记列表与修改时间"/> | <img src="../docs/screenshots/midterm/midterm-editor.png" width="260" alt="分类、置顶和编辑器"/> | <img src="../docs/screenshots/midterm/midterm-search.png" width="260" alt="按正文参数化查询筛选笔记"/> |

截图采集自 API 28 模拟器，展示实际应用及测试样例笔记。

## 使用方式

1. 在 Android Studio 打开仓库根目录，选择 `midterm` 运行，或执行 `./gradlew :midterm:installDebug`。
2. 点“新建笔记”，填写标题与正文，选择生活 / 学习 / 工作 / 待办分类，点“保存”。标题不能为空。
3. 在首页输入标题或正文中的关键词。列表显示分类、待办状态和最近修改时间；点条目继续编辑。
4. 分类选择“待办”后可勾选“待办已完成”；非待办分类不会保留完成状态。勾选“置顶笔记”后它会优先显示。
5. 用分类和排序下拉框筛选。排序支持最近修改、最早创建和标题顺序，排序偏好会保存。
6. 在编辑器点“导出 TXT”，应用先保存笔记，再通过系统文件选择器选择导出位置。导出为 UTF-8 文本，无需存储权限。
7. 返回时如有未保存的改动，会询问保存、放弃或继续编辑。删除必须确认。

## 数据与边界处理

- SQLite 数据库 `note_pad.db` 保存 `_id/title/note/created/modified/category/done/pinned`，关闭应用后数据保留。
- 从上游 v2 升到 v3 使用 `ALTER TABLE` 增加三列，**不删除旧表**；旧笔记默认“生活”、未完成、未置顶。
- 搜索使用绑定参数，转义 `%`、`_`、反斜杠；这些字符按字面搜索，单引号不会破坏查询。
- 列表读取放在单线程执行器中，过期查询结果通过序号丢弃，避免快速输入时结果倒序覆盖。
- 记录使用稳定数据库 ID 打开，排序和筛选不会导致点错笔记。
- 标题最多 200 字、正文最多 20000 字，避免超长草稿在 Activity 状态恢复时超出系统事务容量。编辑器可滚动，适配横屏及软键盘。
- 编辑草稿、当前记录 ID 和待导出文本保存到 Activity 状态，旋转屏幕后恢复。尚未保存且被系统强制结束的草稿不提供长期恢复。
- Provider 只在应用内可访问（`exported=false`），不申请网络权限。没有云同步或备份恢复功能。
- 处理 Android 15 系统栏与键盘 inset，避免编辑控件被遮挡。

## 验证

`./gradlew :midterm:connectedDebugAndroidTest` 运行数据库集成测试，覆盖增删改查、时间戳、正文搜索、特殊字符搜索、v2 数据迁移和单条 URI 更新隔离。实际执行状态见 [验证记录](../docs/VERIFICATION.md)。

手动验收：创建两种分类笔记 → 正文搜索 → 分类筛选 → 修改正文观察时间 → 标记待办完成 → 置顶排序 → 重启确认保留 → 导出并检查中文 → 取消/确认删除。截图集中在 [screenshots](../docs/screenshots/)。
