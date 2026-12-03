# v1.8.0 渐变拼接验证

日期：2026-10-22。设备：本机 Android 14 ARM64 模拟器 ChessContent_API34，1080×2340。

## 已实现

- 单张长图的逐张竖排支持「直接拼接 / 渐变融合」，默认关闭，初始过渡12%，范围0–30%。
- 以相邻两图较短高度计算重叠，限制极短照片的重叠，避免三张同时混合；不裁剪，重叠部分混合覆盖，成品高度缩短。
- 其他模板及朋友圈批量不应用渐变；切回逐张竖排恢复本次效果。重新启动关闭并保留原有空选图行为。
- 布局、缩略成品、全屏、导出尺寸及流式 JPEG 使用同一重叠边界；透明源先合成白底再融合。
- 整理照片页支持撤销最近一次移除，恢复位置及已编辑的分组归属与模板；再次编辑列表或关闭整理页后失效。清空沿用确认。

## 验证命令与结果

1. `./scripts/test-core.sh`：全部通过。新增 BlendTest 覆盖重叠尺寸、完整源几何、0%、单图、非竖排、极短中间图、实际分享缩放几何、非法参数；原有布局/分组/EXIF/尺寸测试通过。
2. `./gradlew -PblendTest assembleDebug assembleDebugAndroidTest lint`：BUILD SUCCESSFUL，lint 0错误、21警告。警告包含项目现有构造/硬编码中文等模式，新控件也有 ViewConstructor 与 SetTextI18n 警告；未宣称零警告。
3. `adb shell am instrument -w com.pinhaokan.collage.test/com.pinhaokan.collage.BlendInstrumentation`：PASS，INSTRUMENTATION_CODE -1。
   - 两张400×400红蓝源，在30%重叠时导出400×680，接缝中点约RGB(127,0,128)，上下区域保持各自原色。
   - 检查重叠区域跨导出分块边界的连续性；关闭后回到400×800直接拼接。
   - 半透明黑源先合成白底，中点颜色与预期一致。
   - 两张800×2000源实际导出602×2560分享JPEG，重叠中点颜色正确。
   - EXIF6红绿源旋转后参与融合，输出240×680，顶部红、下半绿，绿蓝混合边缘正确。
   - 缩略成品和全屏原图预览像素与JPEG一致。
   - 真实触摸开启渐变、宽度滑杆、UI保存后读取实际文件像素、模板切换恢复、末图移除撤销、重启关闭及清空选择通过。
   - 移除撤销恢复手动分组的第5槽及其模板，不删除原图。
4. 默认 `ExportInstrumentation`：PASS。覆盖压缩尺寸/质量90、批量和UI导出、模板边缘与分块、8种EXIF像素、JPEG质量100和4:4:4、真实MediaStore、取消及后续失败清理、透明白底、JPEG尺寸上限。
5. `-PtemplateTest` 的 `TemplateInstrumentation`：PASS。覆盖真实模板切换、全屏、偏好保存、单次分组状态、无效模板回退、透明预览。
6. 独立代码审查发现滑杆重建预览会反复加载缩略图；已修为保留同一预览、只更新布局。回归断言在修复前失败，修复后通过；只读复核未发现阻塞问题。
7. APK签名验证通过（v2），`zipalign -c -P 16 4`通过；模拟器安装版本为versionCode17 / 1.8.0。

## 截图与日志

- `artifacts/blend-v1.8/01-editor.png`：渐变开启、宽度30%、正确尺寸、固定保存按钮。截图已打开检查。
- `artifacts/blend-v1.8/02-fullscreen.png`：连续红蓝过渡，完整全屏成品。截图已打开检查。
- `artifacts/blend-v1.8/03-undo.png`：移除后仍有「撤销移除」入口。截图已打开检查。
- 同目录含 `core-tests.txt`、`build-lint.txt`、`blend-device.txt`、`export-regression.txt`、`template-regression.txt` 与性能回归的预期失败日志 `preview-retention-red.txt`。

测试全程使用生成色块、EXIF测试图及项目测试素材，没有使用私人照片。最初 Pixel_10 模拟器的镜像缺失，改用已有API34镜像。单选按钮最初测试误读了performClick返回值，改为真实触摸事件后通过。

## 安装包与边界

- `artifacts/Pinhaokan-v1.8.0-debug.apk`（开发签名体验版）。
- SHA-256：`a5f3f2b0c13367454562b1329ed33925addfb8d21e86ee42d88eb50294bb0215`。
- 尚未验证实体手机、超大量真实照片的峰值内存、厂商图库以及大字体横屏布局。渐变不会自动识别人脸、对齐景物或消除重影。本次没有加入拖动排序、单条接缝独立调节或朋友圈渐变。
