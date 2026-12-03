# Genymotion 免费个人版试用

2026-10-20。Mac Apple Silicon、macOS 26.6.2、16GB RAM。安装官方 Genymotion Desktop 3.11.0，DMG SHA-256 与官网一致：5429306195396fb2a64a53ee3db41e3ef61f4c45fdbfcd74a20604724fbc7895；macOS codesign 与 spctl 检查通过。用户亲自确认首次授权。

免费模式：主界面显示 FREE；创建 Pinhaokan Android 15（Android 15 / API35，ARM64，570×1230，220dpi）。镜像下载827MB。模拟器运行界面底部显示 Genymotion Free Version 水印；ADB screencap 是 Android 帧缓冲，不包含宿主窗口水印。部分 gmtool 管理功能（如 admin details）提示需要付费许可，常规 ADB 安装与 instrumentation 可用。

安装 artifacts/Pinhaokan-v1.7.4-debug.apk。ExportInstrumentation 全部通过，证据 artifacts/genymotion-export.txt：压缩尺寸与质量90、批量、输出选项、模板边缘、EXIF、透明图、JPEG质量100/4:4:4、真实MediaStore保存、取消与失败清理等。

导入15张项目自带设计测试照片到 /sdcard/Pictures/PinhaokanDemo（非用户私人照片）。实际界面确认15张相册显示，选择3张、打开照片全屏、进入朋友圈组图编辑，成品预览175×600与照片列表显示正常。截图 artifacts/genymotion-viewer.png、genymotion-compose.png。放大按钮曾执行但即时截图尚未体现变化，本轮不据此声称缩放手势或动画性能已经验证。

首次 gmtool 启动后设备曾意外退出/离线；经界面重新启动并重新连接ADB后，导出回归和上述界面操作正常。尚未确定退出根因。未做与官方模拟器的同配置性能对比，且测试图片仅175×200左右，不据此断言大型照片处理更快。保留设备及测试照片，停留在拼好看组图编辑页面供用户体验。

使用入口：/Applications/Genymotion.app → LOCAL → Pinhaokan Android 15 → 右侧播放按钮。ADB端口本轮为127.0.0.1:6555，重启后应重新检查。
