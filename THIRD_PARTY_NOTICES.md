# 第三方来源与修改说明

本文件按实际复用内容登记来源，后续实验新增第三方内容时继续追加。许可原文及对应关系见 [licenses 目录索引](licenses/README.md)。

## Android Open Source Project / 课程 NotePad

期中实验基于 <https://github.com/fjnu-cse/NotePad>，读取时提交为 `9279eab943f50012dd299df3417259e3478c8364`。

`midterm/src/main/java/com/example/android/notepad/NotePad.java`、`NotePadProvider.java` 保留原始代码及版权头：Copyright (C) 2007 The Android Open Source Project，Apache License 2.0。图标 `midterm/src/main/res/drawable/app_notes.png` 同样来自该示例工程。

本工程修改了 provider authority、数据库版本、分类/完成/置顶列、保留数据的迁移、自动更新时间戳、变更通知和单条记录更新/删除条件。列表与编辑器为本实验重新实现，仍通过该 ContentProvider 访问 SQLite。

Apache License 2.0 全文位于 [licenses/Apache-2.0.txt](licenses/Apache-2.0.txt)。上游来源和版权不因本实验修改而改变。

## 课程图片

实验 2 的 `double_arrows.png`、`galaxy.png`、`rocket_icon.png`、`rover_icon.png`、`single_arrow.png`、`space_station_icon.png` 来自题目附件 `实验2图片.rar`。

实验 3 的 `cat.png`、`dog.jpeg`、`elephant.jpg`、`lion.jpeg`、`monkey.jpeg`、`tiger.jpg` 来自题目附件 `实验3图片.zip`。

这些图片按课程要求用于实验界面，保留原始字节；权利归原作者所有。本仓库不对课程图片另行授予开源许可。逐文件校验见 [素材清单](docs/ASSETS.md)。

## 构建与依赖

Gradle Wrapper 使用 Gradle 官方发布文件（Apache License 2.0）。AndroidX、Kotlin、Jetpack Compose 通过声明版本从官方依赖仓库解析，不复制编译产物进仓库。
