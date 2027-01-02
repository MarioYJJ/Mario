# 提词器 Teleprompter

当前版本 v2.2.1，包名 `com.mario.teleprompter`，versionCode 230。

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


## v2.1.1 更新

- 银灰/深石墨与低饱和青绿色的精简玻璃界面，浅色、深色及跟随系统均可使用。
- 首页保留单屏布局，设置面板独立滚动，存档增加顶部快捷入口。
- 本机自动恢复未存档草稿；首页反馈提示可见；倒计时按真实秒数。
- 优化连拍切换、录音异常释放与退出时的资源清理；保留横屏旋转兼容方案。
- 原包名、字体引用、图标路径和签名保持不变。构建脚本自动按 manifest 版本命名 APK，并检查四个原始二进制资产和原签名。
- Muse 打包前：把本目录最新文本源码合并到原 app6（保留 fonts 与 res），再执行 build6.sh；也可通过 TELE_PROJECT_DIR 指向补齐资产的仓库目录。

## 回归检查
```bash
node tests/smoke.cjs
bash -n build6.sh
```
自动测试覆盖 JS 语法、草稿恢复及保存、稿件整理、队列、提示与提词进入/退出；真实屏幕显示、录音、浮窗和原签名覆盖安装仍需在补齐资产后实机测试。

## v2.2.0 工作台

- 黑白工作台、分组参数和固定底部提词按钮；浅色/系统主题仍支持。
- 播放、字号、行距、镜像及配色参数跨启动保存；保留字体选择。
- 清空、示例、整理、导入和覆盖稿件可撤销；保持原生录音和浮窗接口。
- 原字体、图标及本地签名仍需补齐；预览仅验证网页功能。

## v2.2.1 一屏适配

首页按当前参数面板的实际高度分配稿件区空间，压缩重复标题和行高，并固定底部按钮。小屏/键盘弹出时仅面板或长稿件内部可滚动，不增加整页滚动。
