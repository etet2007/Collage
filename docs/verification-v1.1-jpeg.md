# JPEG版1.1验证记录

日期：2026-10-03（Asia/Shanghai）。设备：Pixel_10安卓模拟器，arm64-v8a；非实体手机。

- 测试先行：原PNG实现运行新JPEG测试，失败于MIME仍为image/png；新增65500像素边界测试在原Layout实现上失败。对应失败日志jpeg-red-test.txt，随后实现JPEG编码并转绿。
- `./scripts/test-core.sh`：通过原尺寸计算、65500单边上限及边界、尺寸溢出、空输入和8种EXIF坐标映射。
- `./gradlew assembleDebug assembleDebugAndroidTest lint`：BUILD SUCCESSFUL，lint无阻断错误。
- `ExportInstrumentation`：使用真实MediaStore，检查JPEG SOI、image/jpeg MIME、quality100量化表（全部1）、baseline SOF0与4:4:4采样；1600×2100输出保持原图尺寸；检查8种EXIF方向、接缝及白边（颜色容差4）；通过损坏图片拒绝、取消/中途取消后的文件清理。
- 原生资源测试：无效FD、错误行宽、不完整JPEG结束、过多行、重复关闭、关闭后写入均正确处理；透明像素合成白底；80000像素高的拼接被明确拒绝，未创建输出或自动缩小。
- 独立审查：JPEG/JNI的FD所有权、setjmp错误处理、内存、取消清理、尺寸预检查和界面MIME无重要问题；旧PNG文档已更新。
- 界面导出：沿用原有目录和3张有序选图，APK覆盖安装后记录保留。界面显示JPEG质量100及1600×2700，点击保存显示「长图已保存」，生成.jpg文件。
- 独立Pillow检查：实际界面保存的JPEG尺寸1600×2700，量化表全1、采样4:4:4；照片区域尺寸与排序正确。与两张源PNG比较，RGB通道平均绝对误差分别0.5001和0.3342，最大误差均3。原分辨率保留，JPEG并非逐像素无损。
- 原生库包含arm64-v8a、armeabi-v7a、x86_64。APK zipalign 16KB检查通过；arm64 ELF LOAD段对齐0x4000；APK开发签名验证通过。

APK：`../artifacts/OriginalCollage-v1.1-jpeg-debug.apk`，约3.1MB。
SHA-256：`3228e1d06046ebb3e859737ecbfad4c2f5a8e2a536b8769aaff70075e295eccf`。

当前输出及日志：`artifacts/stitched-demo.jpg`、`jpeg-build.txt`、`jpeg-instrumentation.txt`、`jpeg-ui-pixels.txt`、`jpeg-zipalign.txt`。
1.0 PNG历史验证记录保存于`verification-v1-png.md`，不代表当前导出格式。

验证使用项目生成的图片，无用户私人照片。未验证实体手机、Android10运行时、部分授权完整操作流程、HDR/广色域保留、任意大规模源文件或后台进程恢复。32位ARM和x86_64已构建，未做对应ABI的运行时测试。
