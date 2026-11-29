# 运行截图索引

当前索引收录 2026-11-29 采集的实验 1、2、3 和期中截图，来自 Android 9（API 28）模拟器，显示尺寸 1080 × 1920、密度 420 dpi。界面中用于演示的笔记由仪器测试创建，测试结束清理对应记录；截图是真实应用渲染结果。

| 实验 | 截图 |
| --- | --- |
| 实验 1 | [点击按钮与 Toast](lab1/hello.png) |
| 实验 2 | [线性布局](lab2/linear.png)、[表格布局](lab2/table.png)、[计算器](lab2/calculator.png)、[太空旅行](lab2/space.png)、[Compose 初始状态](lab2/compose-initial.png)、[新增与勾选](lab2/compose-added-checked.png) |
| 实验 3 | [SimpleAdapter](lab3/01-simpleadapter.png)、[对话框](lab3/02-alertdialog.png)、[XML 菜单](lab3/03-xml-menu.png)、[ActionMode](lab3/04-actionmode.png)、[RecyclerView](lab3/05-recyclerview.png)、[动态新增](lab3/06-recyclerview-added.png) |
| 期中实验 | [笔记列表](midterm/midterm-list.png)、[编辑器](midterm/midterm-editor.png)、[正文搜索](midterm/midterm-search.png) |

各模块 README 嵌入对应图片。截图由 ADB `screencap` 或 Android `UiAutomation.takeScreenshot()` 生成，未把课件参考图或设计稿作为应用截图。

新增实验的图片保存到以模块名命名的子目录，并在此表添加入口。若设备、API 或采集日期不同，应在对应实验报告中注明，不套用本页现有截图的环境信息。维护约定见[公共文档索引](../README.md)。
