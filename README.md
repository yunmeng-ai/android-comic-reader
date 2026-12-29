# 原页 · Android 离线漫画阅读器

在 Android 上批量导入 ZIP 或 CBZ，直接从压缩包索引图片，支持上下连续阅读和左右翻页。应用使用 Java 与原生 Android View，不申请网络权限。

## 从文件到一页图片

```mermaid
flowchart LR
    A[系统文件选择器] --> B[应用私有副本]
    B --> C[过滤图片并自然排序]
    C --> D[按需提取当前页和邻页]
    D --> E[按图像尺寸采样解码]
    E --> F[最多五页的位图缓存]
```

- [书架](app/src/main/java/com/originalpage/reader/BookStore.java)保存书名和副本路径。首次导入需要能容纳整个压缩包的可用空间，原文件保持不变。
- [阅读任务](app/src/main/java/com/originalpage/reader/ComicReaderActivity.java)按文件名中的数字排序，`1.jpg`、`2.jpg`、`10.jpg` 会按页码排列。支持 JPG、JPEG、PNG 和 WebP。
- [绘制和缓存](app/src/main/java/com/originalpage/reader/ComicReaderView.java)按访问顺序淘汰旧位图并优先保留当前页。采样目标长边约 2600 像素，放大后可见细节受采样限制。缓存按页数计量，实际内存随图片宽高变化。

## 构建与检查

使用 JDK 17、Gradle 8.7、Android Gradle Plugin 8.6.1、Android SDK 35 和 Build Tools 35.0.0。最低支持 Android 8.0（API 26）。通过 Android Studio 打开目录，或在已配置 Gradle 和 `ANDROID_HOME` 的终端执行以下命令。

```bash
gradle :app:assembleDebug
python tools/check_apk.py
```

[构建检查脚本](tools/check_apk.py)使用 Python 3 和 SDK 中的 `aapt` 校验 APK 完整性、包名、启动入口、SDK 版本和联网权限。若未设置 `ANDROID_HOME`，可以用 `--sdk` 指定 SDK 目录。调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 手动验收

1. 使用自己的图片制作包含 `1.png`、`2.jpg`、`10.webp` 和一个文本文件的压缩包。
2. 在「添加 ZIP / CBZ」中选择文件，打开书架条目，检查阅读器只显示三张图片且页码顺序正确。
3. 切换滚动与翻页模式，快速移动到前后页，检查当前页和计数器。开启飞行模式后重新打开书架，确认本地副本仍可读。

仓库不含漫画样本、用户书架、签名密钥或 Android SDK。交互设计参考 VeneraX 的连续阅读体验，当前实现使用原生 Java。
