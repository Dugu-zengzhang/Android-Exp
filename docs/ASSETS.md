# 课程素材使用清单

当前登记实验 2、3 的 12 张指定素材，均从题目附件解压后原样复制。以下 SHA-256 由附件中的原始文件计算，并已与工程资源逐一比对。后续实验的素材按模块继续追加。

运行 `python tools/verify_assets.py` 可在克隆后复核。机器校验数据保存在 [assets-manifest.json](assets-manifest.json)，新增记录的方法见[工具说明](../tools/README.md)。

| 模块 | 图片 / 工程路径 | 原始 SHA-256 |
| --- | --- | --- |
| lab2 | [double_arrows.png](../lab2/src/main/res/drawable/double_arrows.png) | `de9dc97e8dc6f97b288abdf45f6e40737b886ba8e083f2d240fd0822b028afd9` |
| lab2 | [galaxy.png](../lab2/src/main/res/drawable/galaxy.png) | `6cdde7c0fdb007dc2296a3268f72d28d09702ddb49d23998a38a266d1179ec9a` |
| lab2 | [rocket_icon.png](../lab2/src/main/res/drawable/rocket_icon.png) | `ffaaf935d1e2e8f92e4540e6bb20276d24aa7c49fc0a00eeeb1593c4880ba50b` |
| lab2 | [rover_icon.png](../lab2/src/main/res/drawable/rover_icon.png) | `76009c8b8eb684d007ef6b08161bfad83690dc9f91c85272c781f09b5f96c905` |
| lab2 | [single_arrow.png](../lab2/src/main/res/drawable/single_arrow.png) | `80cf10c433992a505c54eb0d72ff869bb02c21dff7130f0be35f0a8e316153a1` |
| lab2 | [space_station_icon.png](../lab2/src/main/res/drawable/space_station_icon.png) | `98639dc1504757c659acfc0e040f7a19acb79f3ef4e32e33907785394b54314d` |
| lab3 | [cat.png](../lab3/src/main/res/drawable-nodpi/cat.png) | `38e3b791e1007b256e23de6f0558ef6efa7b0f76bc8f7dcddd824fe5bc9ae65b` |
| lab3 | [dog.jpeg](../lab3/src/main/res/drawable-nodpi/dog.jpeg) | `5462c038a7167d3147b6d4843b123c14e32833f15f24f9ae05e9006d1e193334` |
| lab3 | [elephant.jpg](../lab3/src/main/res/drawable-nodpi/elephant.jpg) | `0d6bfceba1f8494a2e69817a3897617b51735850fa0c5931399b61dc793a8f37` |
| lab3 | [lion.jpeg](../lab3/src/main/res/drawable-nodpi/lion.jpeg) | `94f00930357da98639c685e170f57103e0206d5b9dd738962d88498345ddd133` |
| lab3 | [monkey.jpeg](../lab3/src/main/res/drawable-nodpi/monkey.jpeg) | `d16f63c272eb5d3aa46b2e18883506e7554eb56909acda58c60d089fcc49fc2f` |
| lab3 | [tiger.jpg](../lab3/src/main/res/drawable-nodpi/tiger.jpg) | `08f1fa9ba317bbca035b249ed4457f186b4f0b5ca07d04e089975d7ab394eb70` |

实验2使用全部航天素材构建空间站、航天飞机、漫游车与航程选择界面；实验3的 SimpleAdapter 与 RecyclerView 共同使用六张动物素材。原始附件和含凭据的 environment 文件不进入仓库。
