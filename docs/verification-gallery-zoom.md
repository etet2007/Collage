# 1.4 相册扩容与全屏放大验证

日期：2026-10-03（Asia/Shanghai）。设备：Pixel_10 安卓模拟器，arm64；未做实体手机验证。

## 已实现

- 选图顶部只保留相册切换和更多；相册搜索在选择面板内，批量选择和更新授权在更多菜单内。部分授权时保留添加照片入口。
- 竖屏三列，横屏/大屏按宽度增加列数；底部固定已选数量与下一步。选中照片显示顺序和边框。
- 已选照片通过缩略图队列上移、下移、移除、清空；返回保留当前相册浏览位置。
- 长按照片或点击放大进入全屏；双指缩放、双击放大/还原、拖动、放大/还原按钮、上一张/下一张，以及查看时直接选择。
- 一张长图与朋友圈组合均可全屏查看整张成品，支持缩放和拖动。预览按原图尺寸布局，窄图居中白边，按需解码可见区域，未生成额外相册文件。
- 朋友圈只显示已用组合，提供添加组合；来源调整改用图片网格，标记所属组合，可长按查看原图。保留原有拖动与移动菜单。

## 验证证据

1. `./scripts/test-core.sh`：PASS。分组唯一归属、移动/待分配、排序、恢复、事务拒绝，以及原尺寸、65500边界、溢出、8种EXIF映射。
2. `./gradlew assembleDebug assembleDebugAndroidTest lint`：BUILD SUCCESSFUL；lint 0 errors，11 warnings（含本项目已有硬编码文案等）。日志 `../artifacts/ux-export-build.log`。
3. `InteractionInstrumentation`：PASS。真实Activity、自建MediaStore照片，检查竖屏照片网格超过屏幕高度65%、原生选图点击、已选队列、全屏入口、双击和双指触摸事件引发的实际画面变化、还原、关闭、组合全屏，以及返回后的选择和滚动位置。测试后删除本次生成的照片，并恢复测试前会话。日志 `../artifacts/ux-final-interaction.txt`。
4. `ExportInstrumentation`：PASS。成品预览像素/白边/顺序、放大入口、移入空闲组合；原尺寸1600×2100、质量100与4:4:4 JPEG头、8种EXIF像素、九张批量来源顺序和编号、取消及后续源图失败整批清理、透明白底、编码器生命周期/错误。日志 `../artifacts/ux-export-regression.txt`。
5. 交互截图已打开检查：`../artifacts/ux-audit-2026-10-03/final/ux-01-gallery.png`、`ux-02-selected.png`、`ux-03-fullscreen.png`、`ux-04-double-tap.png`、`ux-05-pinch.png`、`ux-06-composition.png`、`ux-07-composition-zoom.png`。全部使用生成的测试图片，没有使用用户私人照片。
6. APK开发签名验证通过，`zipalign -c -P 16 4` 返回0。

新交互测试最初在原版本失败：照片区域不足。后续测试暴露并处理了测试窗口查找、横屏初始状态和捏合后的画面探测位置问题。最终PASS来自完整重跑。

## 交付

APK：`../artifacts/OriginalCollage-v1.4-gallery-zoom-debug.apk`。
SHA-256：`13292ae3ae941d8b6f0573057054ad173dedc2cad125bc19695ab53281d04474`。

使用分块解码能力的图片格式由设备系统决定；不支持时显示读取错误。未覆盖实体设备、Android10运行时、TalkBack完整操作、字体最大档、任意大规模源图和部分授权端到端流程。查看器不会改变导出像素或JPEG参数。
