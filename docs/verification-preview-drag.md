# 朋友圈组图预览与跨组拖动验证

日期：2026-10-03，Asia/Shanghai。Android arm64 模拟器验证，使用项目生成的照片。

## 改动

- 每个组合显示按成品比例、来源顺序和居中白边组成的缩略预览；点击图或「放大预览」打开可上下滑动的预览。
- 照片缩略图和文件名可长按拖到其他组合，包含空组；目标高亮，列表边缘自动滚动。
- 「移到…」显示目标组数量和照片缩略图；「选入照片」显示来源缩略图、当前归属和勾选状态。
- 待分配照片可直接移动或拖入组合。跨组移动追加至目标末尾，同组放下不改顺序。原有持久化和原尺寸导出继续使用。
- 编辑后保留列表滚动位置。

## 证据

- 核心移动用例先观察 `Move retains other source photos` 断言失败，再实现转绿。覆盖移动、空目标、同组无操作、待分配、非法参数不改变现有组合。
- 预览设备测试先观察 `Group must show composed preview` 失败。最终检查真实缩略图画面：1600×900蓝图在上，1000×1200橙图在下，下方两侧为白色；检查放大预览弹窗可打开和返回，以及点击「移到…」选择空组合9后两张来源各自保留。
- `scripts/test-core.sh` 全部通过。
- `./gradlew assembleDebug assembleDebugAndroidTest lint` 构建成功。Gradle保留现有弃用提示。
- `ExportInstrumentation` 完整通过，包含预览/弹窗/移到空组，以及9张批量JPEG、来源顺序、编号、失败与取消清理、质量100/4:4:4、原尺寸、8种EXIF等回归。
- 真实触摸：长按 `Moment_12.jpg` 的缩略图，拖向组合2，自动向下滚动并松手。组合数量从 `[2,4,3,3,3,3,3,3,3]` 变为 `[1,5,3,3,3,3,3,3,3]`。读取持久化记录核对27个来源全部唯一。
- 检查截图 `artifacts/preview-editor.png` 和拖动后的UI层级 `artifacts/drag-after-ui.xml`。截图来自首次UI验证，按钮当时仍叫「调整来源」，最终名称为「选入照片」。
- APK通过开发签名验证和16KB zipalign检查。

预览使用缩略图，验证的是成品布局；原图导出仍由流式JPEG编码器完成。未在实体手机验证。

APK：`artifacts/OriginalCollage-v1.3-preview-drag-debug.apk`

SHA-256：`4b41b30e8943a75eee56aeed3bd10a8f57578dfd8fe8e341f3a538a72e1f9723`

日志：`artifacts/preview-build.txt`、`artifacts/preview-instrumentation.txt`；持久化证据：`artifacts/drag-after.xml`。
