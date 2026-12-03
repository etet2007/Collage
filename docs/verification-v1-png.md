# 第一版验证记录

日期：2026-10-03（Asia/Shanghai）。设备：Pixel_10 安卓模拟器；不是实体手机测试。

- `./scripts/test-core.sh`：通过；独立ImageIO解码PNG，核对尺寸、像素、透明度、行序及跨IDAT块编码，测试8种EXIF映射、空输入与尺寸溢出。
- `./gradlew assembleDebug assembleDebugAndroidTest lint`：BUILD SUCCESSFUL，lint 0错误；存在中文硬编码/国际化及版本更新提示等非阻断警告。
- 真实设备API测试：`ExportInstrumentation`通过MediaStore保存1600×2100 PNG，检查原尺寸、接缝、居中白边、8种EXIF逐像素映射、损坏图片拒绝、取消和中途取消后的临时文件清理。
- 界面测试：真实授权弹窗选择全部照片；搜索CollageDemo目录，跨目录选图；强制关闭并重启，恢复Pictures/CollageDemo/与有序URI 46、45、43；在预览中下移首图，记录更新为45、46、43。
- 界面导出：点击保存，出现「长图已保存」；拉取PNG，独立Pillow读取尺寸1600×2700。1000×1200的portrait区域、1600×900的beach区域与源PNG逐像素相等；400×600的EXIF照片区域、左右白边及照片顺序符合预期。
- 独立代码审查发现首次加载记录覆盖及异步查询覆盖导出界面的竞态；已修正并通过复核。
- APK签名：apksigner verify通过，APK Signature Scheme v2，开发签名。

体验APK：`../artifacts/OriginalCollage-v1-debug.apk`。
SHA-256：`5feef98823bee9704e5823eaf6822914ea544dc4735c967e797df4c9f6f39aac`。

本次使用程序生成的PNG和带EXIF方向的JPEG样例，不涉及用户私人照片。未验证实体手机、Android10运行时、部分授权完整操作流程、HDR/广色域保留、任意大文件规模或后台进程恢复。Android10兼容性通过minSdk29编译和lint检查，仍需实体设备覆盖。

截图与输出位于忽略Git的`artifacts/`目录：03-search.png、04-preview.png、05-saved.png、stitched-demo.png；测试日志instrumentation.txt及ui-pixels.txt。
