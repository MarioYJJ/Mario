# 酒桌游戏 · Android v1.3.3

完整 Android 源码，包含 5 款游戏、素描线稿、三张壁纸及默认极光背景、玻璃卡片界面、动画、音效与设置。

## 构建
需要 JDK 17、Android SDK Platform 34、Android Build Tools 34.0.0、zip、Bash。
```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash build5.sh
```
生成 PartyGame.apk。可通过 KEYSTORE、KEY_ALIAS、KS_PASS、KEY_PASS 环境变量指定已有签名。请勿把签名私钥或密码提交到公开仓库。

应用显示名：酒桌游戏；版本：1.3.3；versionCode：6；applicationId：com.mario.party.compat（为了保留现有安装的升级路径）。覆盖安装必须与已安装 APK 的 applicationId 和签名一致。如需覆盖 Muse 原签名的其他包，请使用原始包名及原签名，并递增 versionCode。

## 验证
```bash
node tests/smoke.cjs
```
Android 原生入口位于 src/com/mario/party/MainActivity.java，网页入口为 assets/index.html（party.html 为相同副本），样式及脚本为 assets/design.css、assets/design.js。壁纸、线稿、音效、图标均随源码提供，无需联网加载。
默认线稿透明度 75%，画面大小 105%，壁纸压暗 60%。

不包含 SDK/JDK、构建缓存、签名私钥或旧 APK。

## v1.3.3 首页适配
首页固定为一屏：根据可用视口高度分配三行等高卡片，顶部与底部导航不随手势滚动；超出六款游戏后使用分页。设置页及游戏内的长内容仍可独立滚动，避免操作被遮挡。

浏览器布局回归测试（需安装 Playwright 与 Chromium）：
```bash
npm install --no-save playwright
npx playwright install chromium
node tests/layout.cjs
```
此测试覆盖 320×480 至 430×930 等不同视口、筛选、分页、设置页、游戏返回。
