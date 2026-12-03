# 放大拖动细线修复

2026-10-04，版本 1.6.2。

高清分块绘制前，预览会先在同一区域画一个抗锯齿白色矩形。拖动产生小数坐标时，白色矩形边缘漏出，形成细线。用本身没有线条的 4097 × 3073 纯色图，在实际 `PhotoViewer.ZoomImage` 和 `BitmapRegionDecoder` 上复现：异常像素 1431 个，最大通道误差 47。

修复移除分块下方的白色矩形；透明分块在解码后一次性合成白底，再叠加到底图。优先使用可修改的解码位图就地合成，无法修改时才复制；仍保留原有 300 万像素分块上限。缩放、拖动、分块大小和导出逻辑未改动。

回归使用真实解码器、放大操作和带小数坐标的触摸拖动，同时检查 View 渲染结果和 GPU 系统截图。普通 PNG、半透明 PNG、EXIF 6（90° 旋转）JPEG 均通过：检查区域内异常线条像素为零，透明图的白底合成颜色正确。测试图片为自动生成的固定夹具，不代表已经检查所有用户照片或全部 EXIF 方向。

对比图 `artifacts/zoom-seams/comparison.png` 左为修复前、右为修复后。完整帧见 `before.png` 和 `after.png`；失败及通过日志见同目录 `red.txt`、`green-png.txt`、`green-alpha.txt`、`green-exif6.txt`。

构建、Android 测试 APK 和 lint 通过（0 错误、14 警告）。使用独立构建目录，避免与同工作区其他构建共用输出；仅在指定模拟器 `emulator-5554` 安装及运行。测试 runner 为 `com.pinhaokan.collage.ZoomSeamInstrumentation`，构建时传 `-PzoomSeamTest`，透明和旋转用例分别传 instrumentation 参数 `-e alpha true` 和 `-e rotate true`。

APK：`artifacts/OriginalCollage-v1.6.2-zoom-fix-debug.apk`，包含此前圆角边框修复。开发签名、16 KB ZIP 对齐验证通过，版本号为 1.6.2（versionCode 11）。

SHA-256：`37fb05c4f602f25d4c3edc556ca00cb320e9fb0166cd66ed1f60eb16e879e80a`。

## 连续操作补查

同日继续扩大真实触摸回归：反向拖动、向四个边缘拖动并触发边界约束，每次分别检查即时画面和新高清分块加载后的画面；确认分块实际更换，再执行还原和重新放大。普通 PNG、半透明 PNG 和 EXIF 6 JPEG 的日志分别为 `continuous-png.txt`、`continuous-alpha.txt` 和 `continuous-exif6.txt`。

另运行完整 `InteractionInstrumentation`，覆盖相册长按进入全屏、双击、双指缩放、还原、成品全屏、返回后选择和滚动位置，以及横屏操作入口；日志 `interaction.txt`。截图 `interaction/ux-04-double-tap.png` 和 `interaction/ux-07-composition-zoom.png` 已打开检查。测试使用生成的照片，未使用私人照片。

一次 GPU 检查被系统的广告隐私通知遮挡而失败，截图 `continuous-gpu.png` 确认了外部遮挡。通知消失后重跑通过；该次失败没有触发应用修改。本轮只扩展回归测试和记录，体验包仍为上面的 1.6.2。
