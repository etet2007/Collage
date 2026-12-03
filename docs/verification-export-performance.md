# v1.4.1 导出提速验证

日期：2026-10-03。范围：保持原尺寸、JPEG 质量 100、4:4:4 的导出提速。本版沿用 v1.4 界面，整体视觉改版等待设计方向选择。

## 实测

同一 Pixel_10 ARM64 模拟器、同一确定性测试图，两张 3840×2160 图片；每种情况先预热一次，再测量三次取中位数。时间包含检查图片、分块解码、组合、编码、MediaStore 保存及发布，不包含测试源图生成。每次独立读取成品尺寸确认未缩小；测试后删除测试源图和成品。

| 输入 | v1.4 中位数 | v1.4.1 中位数 | 耗时减少 |
| --- | ---: | ---: | ---: |
| JPEG，EXIF 1 | 1215 ms | 475 ms | 61% |
| JPEG，EXIF 6（90°） | 2586 ms | 608 ms | 76% |
| PNG | 961 ms | 431 ms | 55% |

普通输出为 3840×4320，旋转输出为 2160×7680。数据是模拟器代表性用例，不能作为用户手机耗时承诺；尚未复现用户上次的实际图片、数量和设备。没有测量峰值内存。

## 修改及定位证据

原实现每块最多 128 行，旋转图片会频繁解码覆盖编码方向整高的区域。按最大 2,097,152 像素确定块高，减少重复解码；每块像素上限保持不变，取消仍逐行检查。原生 JNI 编码桥启用 `-O2`；arm64-v8a 启用 libjpeg-turbo NEON，其他 ABI 保持原配置。

逐项探针：普通 JPEG 将块高上限提高至 512 行后 725 ms；叠加 `-O2` 后 654 ms；叠加 ARM64 SIMD 后 529 ms；最终改为像素预算确定块高后 475 ms。旋转 JPEG 从 512 行版本的 856 ms 进一步到 608 ms。上述探针用于定位，不是单独严谨的因果实验。

`JpegWriter.java`、`jpeg_writer.c` 与基线一致。未降低质量、改变采样或缩小输出。逐块解码与流式写入继续避免创建完整长图 Bitmap。

## 验证

- 850 ms 性能预算：基线 1178 ms 失败，最终普通 JPEG 475 ms 通过。
- 核心测试通过：尺寸、溢出、8 种 EXIF、分组与来源移动。
- 实际 MediaStore 导出回归通过：质量 100 / 4:4:4 文件头、尺寸、接缝、留白、8 种 EXIF 像素、透明白底、取消清理、损坏图片、批量顺序和后续失败回滚、原生资源生命周期。
- 8 种 EXIF 像素测试是小图；跨分块旋转性能用例覆盖 EXIF 6。
- `assembleDebug assembleDebugAndroidTest lint` 通过，lint 0 错误、11 个既有警告。
- 独立代码审查未发现阻塞问题；核验 ARM64 SIMD ON、其他 ABI OFF、JNI 编译包含 `-O2`。
- APK 签名验证和 16 KB ZIP 对齐检查通过。

## 复现与交付

```sh
./gradlew -PbenchmarkTest assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w -e label local -e max_ms 850 com.pinhaokan.collage.test/com.pinhaokan.collage.ExportBenchmarkInstrumentation
adb shell am instrument -w -e exif 6 com.pinhaokan.collage.test/com.pinhaokan.collage.ExportBenchmarkInstrumentation
adb shell am instrument -w -e format png com.pinhaokan.collage.test/com.pinhaokan.collage.ExportBenchmarkInstrumentation
```

构建不带 `-PbenchmarkTest` 可恢复默认导出回归 runner。原始记录位于 `artifacts/performance/`，包括基线源码快照、逐项探针日志、最终三个场景日志、构建及回归日志。

APK：`artifacts/OriginalCollage-v1.4.1-fast-export-debug.apk`

SHA-256：`1608f588e96a803be0f6a9adacf226e01a9e800188af11299a4c21ce7025084f`
