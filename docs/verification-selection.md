# v1.6.1 取消后重新选择与空选图启动

日期：2026-10-04。

## 用户确认

“取消反选的图片无法选择”发生在相册选图网格；应用重新打开不需要恢复之前选中的图片。

## 根因与复现

- 第一轮测试与另一个正在做圆角修改的聊天共享模拟器，测试进程被替换，不能作为根因证据。
- 在独立的 Android API34 模拟器 emulator-5556 上，用真实触摸事件复现。卡片复用后，第一张图片的 View 出现 `isAttachedToWindow=false`、屏幕坐标 `[0,0]`，因此触摸没有进入选择监听器。仅调用 `performClick()` 的旧测试无法发现这个问题。
- 最小复现：第一张图片直接点击就能失败；扩大复现：其他图片各反复“选中→取消→再选中”，随后点击第一张也失败。证据 `artifacts/selection-isolated/minimal-red.txt`、`minimal-probe.txt`、`repro.txt`。
- 单独改变卡片绑定方式，生成新的 FrameLayout，而不是清空/重建回收卡片后，所有网格、全屏、整相册取消、组合重新选入路径通过。此时测试只在“重启应为0张”处失败，证明两项行为独立。证据 `no-reuse.txt`。

## 修改

- 相册每次绑定新的照片卡片，避免回收卡片保留失效的窗口状态；保留点击、长按放大及缩略图缓存。
- MainActivity 启动不再读取持久化选图/组合，不再写入照片 URI；清理旧版本的 selected、moments_groups、moments_templates、moments_per_group 记录。
- 在当前打开期间，选择和组合放在内存；返回相册、模板切换、前后台刷新仍按 URI 保留选择。重新打开从0张开始，组合重新创建。
- 相册目录和单张模板偏好仍保留，这些不包含照片选择记录。

## 验证

- SelectionInstrumentation：真实触摸，每张照片反复选中/取消/再选中；全屏取消/再选、整相册取消/再选、组合勾选反选与待分配重新选入；旧版记录迁移后新 Activity 从0张开始。通过 `artifacts/selection-isolated/green.txt`。
- TemplateInstrumentation：改为从网格选入照片；模板切换、全屏、单张模板偏好、当前打开期间保留组合、新打开重置组合、不适用模板回退、透明底色。通过 `artifacts/selection-isolated/templates.txt`。
- 核心布局/分组/EXIF测试通过。
- 构建与 lint 成功；实际导出与原有相册/缩放/滚动交互回归均通过，结果分别记录在 `artifacts/selection-isolated/export.txt` 和 `interaction.txt`。
- 独立审查未发现本次修改的明确回归。

截图：`artifacts/selection-isolated/reselected.png`、`fresh-launch.png`，使用测试自建照片，未使用用户私人照片。

## 交付

`artifacts/OriginalCollage-v1.6.1-selection-debug.apk`，开发签名，可覆盖此前体验版。验证在独立模拟器完成，实体手机尚未验证。

APK SHA-256：`e779f2db425fe941a5f7b0bc3702cdc4fd50383720c70743c7a120bee007f4f5`。签名校验与16KB ZIP对齐校验通过。独立临时模拟器已关闭，原先模拟器未停止。
