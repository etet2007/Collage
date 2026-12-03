# v1.6 无白边模板验证

日期：2026-10-04。设备：本机已连接 ARM64 Android 模拟器（emulator-5554）。输入为项目生成的尺寸/边缘/渐变/透明/EXIF 图片，以及项目既有 design-fixtures 风景素材，没有使用用户私人照片。

## 实现范围

- 默认并始终提供逐张竖排：等宽缩放、完整内容、零间距。
- 两横一竖可选竖图在左/右，横图按来源顺序上下排列。
- 相邻竖图可选并排，落单图单独占满一行。
- 单张输出及朋友圈每组都提供真实照片模板缩略图、选中反馈及全屏预览。
- 单张与组合模板重启恢复，组合交换时模板随组合移动，不适用的模板回退竖排。
- Layout 的矩形由缩略图、全屏原图和导出共用；优先缩小、不主动放大。整数像素边界舍入会产生小于约一像素的尺寸误差。
- 分块解码/输出条带 + 逐行 JPEG；等宽原尺寸竖排仍使用原有快速路径。
- 超过 JPEG 65500 单边上限仍可查看模板；禁用当前模板保存，并允许选择可导出的紧凑模板。

## 自动验证

1. `./scripts/test-core.sh`：布局覆盖面积与格子不重叠、比例、缩放、随机横竖比例、相邻竖图/落单图、模板有效性、超限竖排可预览且紧凑模板可导出、组合模板交换与恢复；既有分组/EXIF/尺寸测试。
2. `./gradlew assembleDebug assembleDebugAndroidTest lint`：成功。lint 为 0 errors，14 warnings；报告保留在 `app/build/reports/lint-results-debug.html`。
3. ExportInstrumentation：真实 MediaStore JPEG 1000×1763 等宽拼接、左右模板四边内容保留、分块无白缝、采样渐变跨条带连续、竖图并排、每组采用独立模板、8 种 EXIF 在原尺寸与缩放路径的颜色方向、质量100/4:4:4、透明白底、取消清理、9组编号/顺序、后续源图失效整批回滚。
4. TemplateInstrumentation：在实际 MainActivity 点击模板卡、查看全屏、单张/每组重启恢复、不适用模板回退；透明 PNG 全屏概览与细节仅合成一次、缩略图合成到白底。
5. InteractionInstrumentation：既有相册/大面积选图、选中队列、全屏照片、双击/双指缩放、返回选中状态与滚动位置、长图与组图预览、横屏回归。

具体结果：`artifacts/templates-device-test.log`、`artifacts/templates-ui-test.log`、`artifacts/templates-regression-test.log`。构建记录：`artifacts/templates-final-build.log`。

## 可见结果

已查看单张「竖图在左」和朋友圈「竖图在右」截图，模板显示来源照片，预览区域完整铺满，无白边；页面周围深色区域为应用背景。

- `artifacts/templates-01-stack.png`
- `artifacts/templates-02-left.png`
- `artifacts/templates-03-fullscreen.png`
- `artifacts/templates-04-group-right.png`

## 独立审查与修复

独立审查指出透明缩略图背景不一致、透明细节重复叠加、超限竖排导致可用紧凑模板无法选择三项问题。均已修复并补充测试。

## 交付

`artifacts/OriginalCollage-v1.6-templates-debug.apk`，versionCode 9 / versionName 1.6，开发签名；已安装在当前模拟器。实体手机、用户实际照片与超大 HEIF 的解码性能未在此次验证中覆盖。
