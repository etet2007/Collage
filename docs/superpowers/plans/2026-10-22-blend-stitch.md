# 竖排渐变拼接 Implementation Plan

> **For agentic workers:** 使用本会话原生顺序执行；用户已授权创建计划并开始推进，无需再次确认执行方式。

**Goal:** 为单张竖排长图加入可调渐变融合，并在整理页支持撤销最近一次移除。

**Architecture:** Layout 负责重叠几何及缩放；BlendCanvas 在输出坐标执行统一白底及渐变遮罩，供缩略预览、全屏查看与分块导出复用。MainActivity 持有本次打开的效果状态，旧调用默认关闭。

**Tech Stack:** Java 17、Android Canvas、BitmapRegionDecoder、现有流式 JPEG 编码器。

**Spec:** docs/specs/2026-10-22-blend-stitch.md

## Global Constraints
- Android 10+；本地处理，无网络权限。
- 不裁剪，保留默认直接拼接，渐变只适用于单张逐张竖排。
- 最长边 2560 分享档、JPEG 上限和分块内存约束保持不变。
- 默认宽度 12%，范围 0–30%；重启关闭，不持久化选图。

## Review Focus
- 极短照片与三图连续过渡：限制重叠，不出现三层混合。
- EXIF 与透明 PNG：方向正确、白底只合成一次。
- 分块边界与分享缩放：连续渐变，尺寸与预览一致。
- 切模板及单图：不支持时不应用渐变。
- 移除末图及已有手动分组：撤销恢复位置、分组和模板。

### Task 1: 共享渐变布局
**Files:** core/Layout.java，core/BlendTest.java，core/CoreTest.java。
**Interfaces:** Layout.withBlend(int percent)，overlapBefore(int source)，hasBlend()；resize 保留重叠几何。
- [x] 加入行为测试：两张100×100在30%时高度170、第二张top70；0%不变；三图无三层重叠；单图/其他模板无变化；分享尺寸和极短图片安全。
- [x] 运行 ./scripts/test-core.sh 确认新增行为尚未实现。
- [x] 实现共享几何并运行完整核心测试。

### Task 2: 预览与流式输出
**Files:** BlendCanvas.java、CollagePreview.java、PhotoViewer.java、ScaledRenderer.java、Exporter.java、BlendInstrumentation.java。
**Interfaces:** BlendCanvas.begin/end(Canvas, Layout, source)；Exporter.save 增加 blendPercent 重载；PhotoViewer 增加 blendPercent 构造重载，旧调用为0。
- [x] 写设备像素测试：红蓝图重叠中点接近紫色、两端原色、关闭尺寸不变；透明图白底；全屏及缩略图与 JPEG 对齐。
- [x] 实现共享遮罩，保持分块和可取消导出；禁用渐变时使用原路径。
- [x] 构建并在模拟器执行像素及原有导出回归。

### Task 3: 效果控件与撤销
**Files:** MainActivity.java、BlendInstrumentation.java、app/build.gradle。
**Interfaces:** 本次状态 blendEnabled / blendPercent；整理页局部撤销，恢复 MomentsPlan 快照。
- [x] 设备测试覆盖开关、滑杆、模板切换、全屏、移除撤销与原图保留。
- [x] 加入接缝选项和滑杆；局部刷新预览，避免每次拖动重读原图或重建控件。
- [x] 加入撤销最近移除，恢复位置和已有分组；列表再编辑后失效。
- [x] 运行核心测试、assembleDebug、assembleDebugAndroidTest、lint；保存真实截图并检查。
- [x] 更新 README、验证记录，交付可安装 APK。仅在验证通过后勾选完成，不自行提交整个未跟踪仓库。

## 完成记录

2026-10-22：三项任务完成，核心测试、模拟器渐变像素/交互、原有导出与模板回归、构建与lint通过。代码审查发现的滑杆重复加载问题已修复并添加回归。未做git提交：当前仓库没有初始提交，所有项目文件未跟踪，保留用户工作状态。详情见 docs/verification-blend-stitch.md；体验包 artifacts/Pinhaokan-v1.8.0-debug.apk。
