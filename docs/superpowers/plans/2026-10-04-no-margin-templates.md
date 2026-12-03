# 无白边拼图模板 Implementation Plan

**Goal:** 等比例缩放、不裁剪、无间距；逐张竖排始终可选并默认选中；两横一竖提供左右模板。
**Architecture:** Layout 输出带来源索引的矩形，缩略预览、全屏预览和逐行 JPEG 导出共用。模板随组合保存、移动；不适用时回退竖排。解码和导出保持分块，不分配整张成品 Bitmap。
**Tech Stack:** Java / 原生 Android / BitmapRegionDecoder / libjpeg-turbo。
**Spec:** 本次聊天已确认的布局规则。

## Global Constraints
- 完整显示，不裁剪、不拉伸；整数像素舍入误差控制在一个像素附近。
- 默认零间距；优先缩小，避免放大；JPEG 单边 65500 上限继续提示。
- 单张长图与朋友圈组合均可选模板，默认竖排。

## Review Focus
- EXIF 旋转或镜像后再判断横竖与布局。
- 照片移动、组合互换、旧记录恢复后的模板有效性。
- 奇数竖图和不同尺寸图片的边缘覆盖。
- 分块缩放接缝、透明图片白底与取消清理。
- 模板预览、全屏预览、实际 JPEG 尺寸与位置一致。

## Tasks
- [x] Layout.java: 测试先行，实现竖排、相邻竖图配对、两横一竖左右布局；覆盖所有格子、比例、尺寸上限。
- [x] MomentsPlan.java / MainActivity.java: 测试模板随组合移动，持久化与默认回退。
- [x] CollagePreview.java / TemplatePicker.java / MomentsEditor.java / PhotoViewer.java: 真实照片模板缩略图、选中反馈、共享布局与全屏变换。
- [x] Exporter.java / ScaledRenderer.java: 分块缩放到同一布局；等宽原尺寸情况保留现有快速路径。
- [x] ExportInstrumentation.java: 验证无白边导出、混合模板、边缘内容、EXIF、分块接缝及现有取消/批量清理。
- [x] 构建 lint、核心测试与模拟器测试；记录证据并交付 APK。

用户已明确要求“先做”，在当前目录直接执行，不增加计划审批环节。
