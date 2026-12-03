# 拼好看 · 名称与图标

2026-10-17，版本1.7.4（versionCode 16）。用户选定名称“拼好看”。应用名称通过 app_name 资源进入桌面、系统应用信息页和权限页面，包名、签名、历史导出目录保持兼容。

图标方向：把照片拼成一幅画。深松绿色背景，奶白色统一相框，三个照片区域分别呈现薄荷绿山景、杏橙色日落与青绿色闪光。轻微倾斜让整体更轻松，避免文字和细线；主图形位于 Android adaptive icon 安全区。沿用原生 VectorDrawable 实现，提供独立单色主题资源；这次未使用生成式位图。

生产资源为 app/src/main/res/drawable/ic_launcher_foreground.xml、ic_launcher_monochrome.xml 与 values/strings.xml。设计预览源文件 design/branding/pinhaokan-icon.svg；预览 artifacts/pinhaokan-icon.svg.png。预览圆角用于展示，实际系统桌面轮廓由启动器决定。

安装包 artifacts/Pinhaokan-v1.7.4-debug.apk。验证记录将在构建及模拟器检查后补充。

最终验证：assembleDebug、lint 构建成功，lint 为0错误、17警告。aapt 检查标签“拼好看”、版本1.7.4/16；APK签名和16KB ZIP对齐验证通过。独立只读 Pixel_10 模拟器 emulator-5568 安装及启动成功，系统应用信息页显示新名称与圆形自适应图标，截图 artifacts/pinhaokan-app-info.png 已检查。单色资源编译通过，未切换主题实测；未进行实体设备验证。仅修改品牌资源及版本，不重复导出回归。

最终 APK SHA-256：d03c6c90a9c890728ced7bfb940b31e320cc20210ac7a4be191070bff520ea97。
