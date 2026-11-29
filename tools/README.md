# 仓库维护工具

本目录存放供多个实验共用的检查工具。当前提供 [verify_assets.py](verify_assets.py)，用于确认课程指定图片与原始附件保持字节一致。

## 校验素材

脚本只使用 Python 标准库，不需要安装额外依赖。在仓库根目录执行：

```powershell
python tools/verify_assets.py
```

脚本相对于自身位置查找仓库根目录，读取 [docs/assets-manifest.json](../docs/assets-manifest.json)，逐一检查文件是否存在并比较 SHA-256。全部一致时打印通过数量；发现缺失或内容变化时列出文件路径并以非零状态退出。

清单目前包含实验 2、3 的 12 张图片。检查数量来自清单长度，后续添加实验素材不需要在脚本中修改固定数量。

## 登记新素材

1. 从该实验的原始附件解压图片，计算原文件 SHA-256，例如使用 PowerShell 的 `Get-FileHash -Algorithm SHA256 <图片路径>`。
2. 将图片复制到对应 Android 模块的资源目录。
3. 在清单中追加以下字段，并同步维护 [ASSETS.md](../docs/ASSETS.md)。
4. 再次运行脚本，确认新旧素材都通过。

| 字段 | 内容 |
| --- | --- |
| `module` | 使用图片的实验模块名 |
| `path` | 相对于仓库根目录的文件路径，使用 `/` 分隔 |
| `source_archive` | 原始课程附件名 |
| `sha256` | 从原始图片计算的 SHA-256 |

当前校验逻辑使用 `path` 和 `sha256`；`module` 与 `source_archive` 用于追踪来源。应从原附件取得基准值，不能把意外修改后的工程图片重新计算后当作原始值。

工具使用说明采用 `docs(tooling):` 备注，脚本实现调整采用 `chore(tooling):`。仅针对某一实验追加素材时，备注中应写明模块或对应素材范围。
