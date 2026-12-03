# 导出尺寸选项

2026-10-05。用户希望自行决定是否压缩，避免长图尺寸过大。

保存前显示原生单选对话框：保持当前分辨率（JPEG 100）、压缩分享版（最长边 2560、JPEG 90）。这是应用自己的分享档位，不宣称是微信标准。首次默认保持当前分辨率；记住上次确认的选择；取消不写入偏好也不导出。单张和批量统一入口，显示每张预计像素尺寸。小图不放大，画面完整保留，模板与照片顺序不变。

实现：Layout.resize 统一缩放所有共享边界；ExportSize 管理尺寸和编码质量；Exporter 的旧入口仍默认 FULL，新入口接收档位，继续分块读取和逐行写入。超 JPEG 上限但可缩小的组合允许进入保存；缩小后任何照片不足 1 像素则提示减少照片或分组。

验证：核心计算先失败（4000×6000 未缩小），再验证 1707×2560、模板完整覆盖、共享边界、小图不放大和超大尺寸；设备上检查真实文件尺寸、JPEG 量化参数、取消清理、单张/批量及选项记忆。保留现有导出回归。

## 验证结果

`./scripts/test-core.sh` 和独立输出目录下的 `assembleDebug assembleDebugAndroidTest lint` 通过；lint 0 错误、14 警告。仅在 emulator-5554 测试，未操作实体设备或私人照片。

真实 MediaStore/BitmapRegionDecoder/JPEG 回归通过：4000×6000 → 1707×2560，共享边界和底部颜色正确；左右模板压缩后的尺寸、来源位置正确；800×2561 → 800×2560 与 1×4000 → 1×2560 正常。检查分享版 JPEG 的质量90量化参数，既有质量100/4:4:4、8种 EXIF、透明白底、取消/失败清理及批量9张回归仍通过。

实际导出对话框测试覆盖：首次默认当前分辨率，取消不导出也不写偏好，保存分享版后批量沿用该选项，重启后仍记住选项，取消修改保留上次确认的值。单张和批量保存成功，批量每张为2560×1920。界面截图 `artifacts/export-size-options.png` 已打开检查。

独立审查发现原尺寸快速路径只检查宽度；尺寸舍入可能保留宽度但缩小高度。设备测试先复现 JPEG 行状态错误（`artifacts/export-size-rounding-red.txt`），修复为同时检查每张照片宽高，最终回归通过。

日志：`artifacts/export-size-core.txt`、`artifacts/export-size-build-final.txt`、`artifacts/export-size-regression-final.txt`。

体验包：`artifacts/OriginalCollage-v1.7.0-export-size-debug.apk`，versionCode12。开发签名与16KB ZIP对齐通过。SHA-256：`eaa51152f6a796142fc4c349afc7ad53d31b9f278b3a49e9e67afd380c794d97`。
