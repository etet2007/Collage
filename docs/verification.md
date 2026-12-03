# 朋友圈组图版1.2验证记录

日期：2026-10-03（Asia/Shanghai）。设备：Pixel_10安卓模拟器，arm64-v8a；非实体手机。

- 用户已确认：最多输出9张；9张原片每3张输出3张，27张输出9张。尾组不足保留，不复制、不补空图。
- 测试先行：分组核心及批量导出先验证失败，再实现转绿。批量失败日志见 `artifacts/moments-red-test.txt`。
- `scripts/test-core.sh`：分组数、尾组、超过9组拒绝、来源移动与待分配、组内和成品排序、记录恢复、新旧来源协调、非法编辑不损坏原组合；原尺寸、65500像素上限、溢出和8种EXIF映射均通过。
- `./gradlew assembleDebug assembleDebugAndroidTest lint`：BUILD SUCCESSFUL。
- 最终设备测试：真实MediaStore保存9张JPEG，核对每张来源与顺序、同批编号、公开状态；中途取消及后续原片失效时清理整批。原有JPEG质量100/4:4:4、原尺寸1600×2100、居中白边、8种EXIF、透明白底、损坏源、编码器错误及生命周期测试全部通过。
- 独立审查：分组唯一归属、持久化、批量回滚无阻塞问题。修复后台刷新后旧来源对话框残留问题及丢失原片/权限异常传播；回到前台后旧对话框关闭，已做界面检查。
- 实际界面：搜索MomentsDemo目录→全选27张→每3张自动分9组→将组合2的一张移入组合1→组内下移→成品后移。得到2张/4张/其余各3张的组合。强制停止并重启，目录、有序选图和自定义组合均恢复，重启前后记录一致。
- 实际点击保存：出现「朋友圈长图已保存」，相册目录生成同批01至09共9个文件。
- 独立Pillow核对界面文件：宽600，第一张高800、第二张高1600、其余高1200；所有27张来源在指定顺序与原600×400尺寸参与输出，量化表全1、采样4:4:4。重新编码颜色平均绝对误差0.0013至0.0032、最大4，JPEG仍非逐像素无损。
- 当前APK开发签名验证及zipalign 16KB检查通过；包含arm64-v8a、armeabi-v7a、x86_64原生库。

APK：`../artifacts/OriginalCollage-v1.2-moments-debug.apk`。
SHA-256：`79cb61cb58f1664c1d8eb240419b1a162ef090df0de948730108d1e1a17a75f2`。

证据：`artifacts/moments-build.txt`、`moments-instrumentation.txt`、`moments-ui-pixels.txt`、`moments-editor.png`、`moments-saved.png`、`moments-before-restart.xml`、`moments-after-restart.xml`、`moments-output/`、`moments-zipalign.txt`。

界面和设备验证使用项目生成的测试图片，没有使用用户私人照片。未验证实体手机、Android10运行时、部分授权完整操作流程、任意超大规模源文件、HDR/广色域保留、后台进程导出恢复或微信实际发布。32位ARM和x86_64已构建，未做对应ABI运行时测试。导出目前需保持应用打开。

历史记录：JPEG1.1见 `verification-v1.1-jpeg.md`；PNG1.0见 `verification-v1-png.md`。

## 1.2.1按钮布局修正

统一按钮48dp高度、取消默认背景留边和阴影、显式设置按钮间距；组合标题和来源按钮垂直居中，箭头与缩略图同高，顶部入口单行显示。界面XML核对标题中心及同排按钮上下边界、间距通过；模拟器截图见 `artifacts/buttons-aligned.png`。原有27张选图及手动组合恢复。`assembleDebug lint`、开发签名验证通过。本次为布局修改，未重复JPEG导出测试。

当前APK：`../artifacts/OriginalCollage-v1.2.1-aligned-debug.apk`。
SHA-256：`cbee1187d57345ff52983c2a5d94e3421853428ecb6332f10fb5177aabaeec70`。
