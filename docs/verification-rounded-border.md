# 照片圆角与选中边框修复

2026-10-04。

原相册通过内边距露出绿色背景形成边框，内层照片仍为直角，覆盖了圆角处的描边；选中后照片区域也会缩小。分组选图使用类似实现。

现在两个入口共用 `Ui.photoCell`：统一 8 dp 圆角裁切，2 dp 独立前景描边，选中/取消不改变照片内边距与尺寸。取消选择清除前景边框。

GPU 回归使用实际共享组件和固定蓝色照片，在 Android 模拟器上捕获系统截图。修复前角点为照片蓝色 `ff346ac4`，测试失败；修复后四角均为描边颜色，测试通过，同时检查未选中照片没有越过圆角，以及取消选择后照片宽度不变、边框被清除。对比图 `artifacts/ui-outline/comparison.png` 左为修复前、右为修复后。

构建及 lint 通过（0 错误、14 警告，当前代码包含后续 v1.6 功能）。构建使用独立输出目录，以避免与其他正在运行的构建共用产物；没有回退已存在的模板或选图修复。仅在指定模拟器测试，未操作连接的实体设备。

APK：`artifacts/OriginalCollage-rounded-border-debug.apk`，沿用当前 v1.6.1 版本号和开发签名。签名和 16 KB ZIP 对齐验证通过。

SHA-256：`2e5e388da660077ad75c22a177f62401102b4b097a1514dea9788b18dd2b4e0c`

日志：`artifacts/ui-outline/red.txt`、`green.txt`、`build-green.txt`。测试 runner 使用 `-PoutlineTest`，类为 `com.pinhaokan.collage.OutlineInstrumentation`；固定组件图片不会写入手机相册。
