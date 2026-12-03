# 拼好看（Android）

照片长图拼接与朋友圈组图工具。原生安卓应用，支持 Android 10 及以上。照片只在手机本地处理，无网络权限。

## 体验

按下文构建后，安装 `app/build/outputs/apk/debug/app-debug.apk`（开发签名体验版）。

当前应用 ID 为 `com.pinhaokan.collage`。如果你装过公开源码发布前的体验版，新版会独立安装，需要重新授权访问照片。旧版的应用设置和选图记录留在旧版，已保存到相册的图片仍可正常访问。历史验证文档中的测试命令使用当前包名。

此版采用深色与薄荷绿视觉，包含大面积选图、已选缩略条、照片整理、分组编辑、全屏缩放与导出提速。改版记录见 `docs/ui-v1.5.md`。v1.6.2 包含圆角边框修复与放大拖动细线修复，后者验证见 `docs/verification-zoom-seams.md`。

1. 点击「授权 / 更新照片」，允许全部照片或指定照片。部分授权时，仅能搜索已授权照片所在的目录。
2. 点击顶部相册名称切换目录，在相册面板内搜索名称或路径。点击照片选中；长按照片或点「放大」全屏查看，支持双指缩放、双击放大/还原和拖动细节。未放大时左右滑动切换，也可点上一张/下一张；全屏里可直接选择。
3. 底部「已选 N 张」可查看缩略图队列、调整顺序、移除或清空；返回保留相册浏览位置。点「下一步」选择一张长图或朋友圈组图。拼接预览可全屏放大查看整张成品，也可进入「整理照片」。
4. 点击「保存长图到相册」，选择「保持当前分辨率」或「压缩分享版」后确认。压缩分享版最长边不超过 2560 像素、JPEG 质量 90；小图不放大。显示预计尺寸并记住上次确认的选项，单张和朋友圈批量都适用。保持应用打开；支持进度显示和取消。
5. 成品在 `Pictures/原尺寸长图/`，可查看或分享。再次打开只保留上次相册目录，不恢复选图或组合；返回相册与应用切到后台再回来会保留本次选择。

## 渐变拼接（v1.8）

- 「一张长图」选择「逐张竖排」，再点「渐变融合」。默认仍为直接拼接；至少两张照片才能开启。
- 过渡宽度可调 0–30%，初始 12%，按每对相邻照片较短高度计算。0% 等同直接拼接，极短图片会限制重叠，避免三图同时混合。
- 照片完整等比例显示，不裁剪；重叠边缘会混合覆盖，成品比直接拼接短。风景、天空等相似背景更适合，人物和文字可能重影。
- 缩略预览、全屏查看与保存使用同一布局和渐变，支持两档导出。拖动滑杆只更新布局，保留已加载的图片。
- 其他模板不应用渐变。切回竖排恢复本次设置，重新启动默认关闭。
- v1.8.1：朋友圈每组也可独立开启渐变及设置宽度，默认关闭。成品前后移动时效果随组合移动；重新自动分组重置效果。每组缩略预览、全屏、导出确认尺寸和批量JPEG保持一致。
- 「整理照片」移除后可点「撤销移除」，恢复原位置及已有分组归属/模板。可撤销最近一次移除，直至再次修改列表或关闭整理页；清空仍需确认。
- 测试与截图见 [渐变拼接验证](docs/verification-blend-stitch.md) 和 [朋友圈渐变验证](docs/verification-moments-blend.md)。

## 朋友圈组图

1. 在相册的「更多」中点击「全选本相册」，也可跨目录选图；「取消本相册选择」只取消当前目录的照片。授权更新和原尺寸说明也在「更多」。
2. 打开「朋友圈组图」，设置每组张数并点击「重新自动分组」。9张原片每3张一组输出3张；27张输出9张。最多9张长图，尾组不足仍输出，不复制照片、不补空图。超过9组时提示增大每组张数。
3. 每组直接显示成品缩略预览，点击预览或「放大预览」全屏查看完整拼接效果，支持双指/双击缩放和拖动。预览与导出共用布局，保存读取原图。本次打开期间，每组可独立选择模板并记住选择；模板随组合前移/后移。
4. 长按照片缩略图或文件名，拖到其他已显示组合，目标组高亮；靠近列表上下边缘会自动滚动。也可点「移到…」，通过带缩略图的目标列表移动；照片追加到目标组末尾，不重复、不丢失。同组放下保持原顺序。
5. 「选入照片」使用带当前归属和选中状态的图片网格，可长按查看原图。只显示已用组合，用「添加组合」创建空闲组合；取消选择进入待分配区，待分配照片也可拖动或移动，全部分配后才能保存。支持组内上下移、成品前后移；每张照片可点「移除」，从本次选图及成图中排除，不删除手机原照片，也不会留在待分配区。空成图自动隐藏，剩余组合与顺序保留；可返回相册重新选入。移动、组内排序、切换模板和调整组合时局部更新受影响的成图，保留页面和滚动位置。
6. 本次打开期间，手动组合会记住；重新自动分组会要求确认。返回相册增选的照片进入待分配区，已有组合保留。
7. 点击「保存 N 张朋友圈长图」，结果写入 `Pictures/朋友圈组图/`，同批文件按 `_01.jpg` 至 `_09.jpg` 编号。整批成功后显示「查看第一张」和「分享全部」；取消或失败会清理本批文件。
8. 在朋友圈按编号选择成品发布；应用负责本地生成和分享入口。

## 无白边模板与缩放

- 「逐张竖排」始终是第一个模板，首次默认选中。每张照片等比例缩放到同一宽度，按选图顺序向下拼接。
- 两张横图加一张竖图时，提供「竖图在左」「竖图在右」：竖图占一侧，另一侧两张横图上下叠放。横图顺序保持选图顺序。
- 有相邻竖图时，可选「竖图并排」：相邻竖图两张一行，其余照片各占一行，落单竖图完整保留。
- 模板缩略图直接使用选中照片；点击切换，单张长图和朋友圈每组都支持全屏预览、整理顺序。单张模板偏好会保存；每组模板只在本次打开期间保留；照片变化后不适用的模板回到逐张竖排。重新自动分组重置为逐张竖排。
- 不裁剪，不添加间距或白边，画布尺寸随照片实际比例计算。优先缩小大照片，避免放大小照片；因此成品不再保持每张照片原始像素尺寸。整数像素舍入可能带来约一像素的比例误差。
- EXIF 方向会纠正，纠正后判断横竖并计算布局。透明内容合成到白底，这不属于额外留边。
- 输出 `.jpg`（MIME `image/jpeg`），保持当前分辨率档质量100，压缩分享版质量90，两档都使用4:4:4，不做色度降采样；JPEG重新编码仍有少量有损变化。输出为 SDR sRGB、8位RGB。HDR、广色域、高位深、动态照片和元数据不原样保留。
- 保持分块解码和流式逐行 JPEG 写入，不创建整张成品 Bitmap。单边 65500 像素为 JPEG 编码器上限；超限模板仍能预览，若压缩后满足上限则可保存压缩分享版，否则需切换紧凑模板、减少照片或分组。
- 保存目录继续为 `Pictures/原尺寸长图/` 和 `Pictures/朋友圈组图/`，便于找到历史成品。前台导出时请保持应用打开。

v1.7 导出选项与验证见 [导出尺寸选项](docs/export-size-options.md)。这是应用定义的分享档位，不宣称是微信的压缩规格。

v1.6 实测记录与截图见 [模板验证](docs/verification-templates.md)。测试使用项目生成的图片，没有使用用户私人照片。

## 构建与验证

v1.4.1 导出性能验证见 [导出提速记录](docs/verification-export-performance.md)：同一 ARM64 模拟器，两张 3840×2160 图片的普通 JPEG、旋转 JPEG、PNG 输入导出中位数分别减少 61%、76%、55%。这是固定测试图片的测量，实体手机和实际照片耗时仍需验证。

JDK 17+、Android SDK 36、NDK 28.2.13676358、CMake 3.22.1，在 `local.properties` 配置本机SDK目录。

```sh
./scripts/test-core.sh
./gradlew assembleDebug assembleDebugAndroidTest lint
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.pinhaokan.collage.test/com.pinhaokan.collage.ExportInstrumentation
```

核心测试还检查分组数量、来源移动、待分配、排序及恢复。设备测试另检查九张批量JPEG、编号和来源顺序，以及取消、后续源图失效时的整批清理。

核心测试检查模板布局、无白边覆盖与比例、尺寸计算、65500像素上限、8种EXIF映射和尺寸溢出。设备测试使用真实MediaStore和BitmapRegionDecoder，检查JPEG文件头、质量100量化表、4:4:4色度采样、1000×1763等宽输出、完整边缘与分块接缝、8种EXIF映射（容许JPEG少量颜色误差）、原生编码器资源生命周期、透明白底、取消及临时文件清理。

当前验证记录见 `docs/verification.md`。 朋友圈预览与跨组拖动验证见 `docs/verification-preview-drag.md`。模拟器界面验证使用本项目生成的测试图片，没有使用用户私人照片。

## 代码结构

- `MainActivity.java`：大面积选图、相册搜索、选图队列、记录恢复、授权和导出进度。
- `PhotoViewer.java`：全屏原图和成品预览、双指/双击缩放、按需分块读取、EXIF方向和查看器资源释放。
- `MomentsEditor.java` / `core/MomentsPlan.java`：朋友圈组合编辑、来源归属、排序与恢复。
- `Gallery.java`：MediaStore目录及照片查询。
- `Exporter.java`：EXIF检查、分块解码、逐行组合、保存与失败清理。
- `JpegWriter.java` / `cpp/jpeg_writer.c`：逐行JPEG编码，原生资源及错误管理。
- `core/`：纯Java尺寸计算及EXIF映射。

使用AndroidX ExifInterface 1.4.1和libjpeg-turbo 3.1.3。原生JPEG编码器覆盖arm64-v8a、armeabi-v7a、x86_64；已检查APK的16KB对齐，实体设备仍需覆盖。其余接口来自Android SDK。

libjpeg-turbo源码包随项目保留在 `app/src/main/cpp/vendor/`，CMake校验SHA-256后离线解包编译，无需构建时联网获取该依赖。源码来源：[官方3.1.3发行包](https://github.com/libjpeg-turbo/libjpeg-turbo/releases/tag/3.1.3)。第三方授权说明随APK打包在assets/third-party-notices.txt。

参考：[相册访问](https://developer.android.com/training/data-storage/shared/media)、[Android 14部分照片授权](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)、[BitmapRegionDecoder](https://developer.android.com/reference/android/graphics/BitmapRegionDecoder)。

交互测试：`./gradlew -PinteractionTest assembleDebugAndroidTest` 后安装测试APK，运行 `adb shell am instrument -w com.pinhaokan.collage.test/com.pinhaokan.collage.InteractionInstrumentation`。测试使用自建照片并恢复测试前的选图记录；日志与截图见 `docs/verification-gallery-zoom.md`。

模板交互验证：`./gradlew -PtemplateTest assembleDebugAndroidTest` 后安装测试 APK，运行 `adb shell am instrument -w com.pinhaokan.collage.test/com.pinhaokan.collage.TemplateInstrumentation`。测试覆盖模板选择、全屏、模板偏好恢复与重启清空选图/组合、无效模板回退和透明背景一致性。

取消再选与重启空选图验证：`./gradlew -PselectionTest assembleDebugAndroidTest` 后安装测试 APK，运行 `adb -s <设备> shell am instrument -w com.pinhaokan.collage.test/com.pinhaokan.collage.SelectionInstrumentation`。使用真实触摸事件，验证相册网格、整相册取消、全屏、待分配重新选入及旧记录迁移。详见 `docs/verification-selection.md`。
