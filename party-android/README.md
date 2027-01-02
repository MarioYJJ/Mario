# 酒桌游戏 · Android v1.3.6

完整 Android 源码，包含 5 款游戏、素描线稿、五张壁纸及默认极光背景、玻璃卡片界面、动画、音效与设置。

## 构建
需要 JDK 17、Android SDK Platform 34、Android Build Tools 34.0.0、zip、Bash。
```bash
export ANDROID_SDK_ROOT=/path/to/android-sdk
bash build5.sh
```
生成 PartyGame.apk。可通过 KEYSTORE、KEY_ALIAS、KS_PASS、KEY_PASS 环境变量指定已有签名。请勿把签名私钥或密码提交到公开仓库。

应用显示名：酒桌游戏；版本：1.3.6；versionCode：9；applicationId：com.mario.party。覆盖安装必须与已安装 APK 的 applicationId 和签名一致。如需覆盖 Muse 原签名的其他包，请使用原始包名及原签名，并递增 versionCode。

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

## v1.3.5 壁纸页面

底部导航独立「壁纸」页面，新增夜场复古、午夜蓝涂鸦两款内置 WebP，保留三款原壁纸、默认极光和相册自定义壁纸。原默认设置不变；新增主题默认压暗 20%，选中后本机记忆。设置页面仅保留系统设置。

- 大话骰新增约 0.95 秒离线摇骰音效；仅摇骰时播放，退出或切到后台停止。设置新增独立音效开关，默认开启，控制摇骰与原有爆炸音效。

## v1.3.6 通用游戏导航

统一所有游戏及开局页面的顶部标题栏：居中名称、去除标题表情符号、SVG 返回按钮、低对比说明与深色半透明底板。保留原退出逻辑、动态游戏说明和各游戏玩法。
