# 朋友圈移动照片局部更新

2026-10-07，拼映1.7.3。此前 changed 回调调用 MainActivity.draw，移除整个编辑器，再检查全部原图尺寸并重建页面，造成闪动。现在 changed 仅同步会话状态；MomentsEditor 持有页面、设置、滚动容器、卡片和保存按钮。

缓存各组照片顺序和模板，仅重建变化的卡片；未变化的卡片及其预览、缩略图保留原对象。待分配区仅在成员变化时更新；全局数量、成品编号、添加组合入口和保存状态按新布局同步。保留滚动位置，不重新执行整页原图检查。同一路径用于拖动/菜单移动、组内排序、成品前后移、模板切换和选入应用；重新自动分组更新实际变化的组。照片移除仍沿用已有回调，不扩大这次移动优化的范围。

LocalUpdateInstrumentation 使用生成照片和实际 MainActivity/编辑器，在原实现失败“Moving recreated the whole editor”；新实现通过编辑器保持 attached、滚动位置相同、未变化第三组预览对象相同、来源空组隐藏和目标预览两张、移入空组和待分配区更新、原组移动无变化。测试执行实际编辑器 movePhoto 方法，未模拟完整长按拖动手势。日志 artifacts/local-update-red.txt 与 local-update-green.txt。

核心测试、构建和lint通过；独立代码审查无待修问题。设备使用单独只读模拟器emulator-5568，不使用私人照片或实体设备。

最终回归：RemovalInstrumentation 通过单张移除、空组/最后一张/待分配移除、原照片保留及批量导出；ExportInstrumentation 通过压缩尺寸与质量、导出选项、模板、EXIF、透明图、批量导出和取消/失败清理。日志为 artifacts/local-update-removal.txt、local-update-export.txt。Lint 为0 errors、17 warnings。

安装包：artifacts/Pinying-v1.7.3-debug.apk，APK签名验证和16KB ZIP对齐检查通过。SHA-256：8421fc70b67533ec375a0d60445f975e4667106cf192ffdec59002155e5318e6。未进行实体手机验证。
