# 朋友圈成图逐张移除

2026-10-07，拼映1.7.2。组内和待分配照片均提供“移除”，从本次已选照片及组合排除；不删除原文件，也不转到待分配区。移除后重新计算模板可用性、成图尺寸和预览，空组合隐藏，剩余组合与顺序保留。可以返回相册再次选入。

按钮放在照片名称右侧；移动和组内排序位于下一行，避免窄屏名称和按钮相互挤压。提示说明“原照片保留”，操作后用短提示反馈。

MainActivity 接收编辑器的移除回调，先更新 selected，再经既有 persist/reconcile 更新 MomentsPlan，按已保存的滚动位置重绘。没有新增原文件删除 API。

设备测试使用生成的600×400纯色照片及真实编辑器回调、MediaStore和解码器。修改前缺少移除按钮而失败（artifacts/removal-red.txt）；修改后验证：组内移除同步选择数、预览从两张变一张，不产生待分配，导出批次排除已移除照片，删除组内最后一张隐藏空成图，待分配和最终一张也可移除，全部原URI仍可打开。日志 artifacts/removal-green.txt。截图 artifacts/moments-removal.png 已打开检查。测试以预设选图启动实际页面，不宣称覆盖相册端到端选入或实体手机。

核心测试、assembleDebug/assembleDebugAndroidTest和lint通过。独立代码审查无待修问题。使用单独只读模拟器emulator-5568，未操作实体设备。

既有 ExportInstrumentation 完整回归也通过，包括压缩尺寸/质量90/选项记忆、模板预览、原画质100/4:4:4、EXIF、批量9张和取消/失败清理；日志 artifacts/removal-export-regression.txt。lint 0错误、14警告。

安装包：artifacts/Pinying-v1.7.2-debug.apk，版本1.7.2（versionCode14）。开发签名与16KB ZIP对齐验证通过。SHA-256：1cbb1d01920b163d72441bb4b6fdfb402633526539ebfab713c157ae0359b3e8。
