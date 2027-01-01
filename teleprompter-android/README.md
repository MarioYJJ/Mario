# 提词器 Teleprompter

当前版本 v2.1.0，包名 `com.mario.teleprompter`，versionCode 226。

## 源码结构

- `AndroidManifest.xml`
- `assets/index.html`（界面与功能本体）
- `src/com/mario/teleprompter/MainActivity.java`（安卓外壳）
- `build6.sh`（本地打包脚本）

## 二进制文件未入库（重要）

以下文件是二进制，未上传 GitHub，打包时由 Mario 本地补齐原文件：

- `assets/fonts/kai.woff2`
- `assets/fonts/song.woff2`
- `assets/fonts/yuan.woff2`
- `res/mipmap-xxxhdpi/ic_launcher.png`

GPT 改代码时不要删字体引用，也不要改包名。

## 改版规矩

- 改完升版本号（versionName 往后走，末位到 10 进位，如 2.0.10 → 2.1.0）
- versionCode 每次递增
- APK 文件名：`Teleprompter-v<版本号>.APK`（大写 .APK）
- 签名用 Mario 本地原 debug.keystore，才能覆盖安装
