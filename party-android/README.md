# 酒桌派对 Android v1.2.1

[下载最新 APK](https://raw.githubusercontent.com/MarioYJJ/Mario/main/party-android/PartyGame.apk)

原有网页版、高级 PWA 与小程序目录保持不变。此目录仅存放 Android 版本。

当前 APK 使用本次生成的调试签名，已通过 Android SDK 编译、APK v2/v3 签名与完整性检查；尚未真机测试。已安装原签名旧版的用户请使用原签名密钥重新编译，以免签名冲突。请不要卸载原版来解决签名冲突，以免丢失数据。

## 本地测试与编译

环境：JDK 17、Android SDK Platform 34、Build Tools 34.0.0、Node.js 18+、zip。

```bash
cd party-android
node tests/smoke.cjs
export ANDROID_SDK_ROOT="$HOME/Android/Sdk"
bash build5.sh
```

生成 `PartyGame.apk`。若需要覆盖安装旧版，请在本地设置 KEYSTORE、KEY_ALIAS、KS_PASS、KEY_PASS 使用原签名密钥。不得提交签名密钥或密码。

更新规则：每次修改 Android 源码后，运行回归测试、编译、校验签名，确认版本号与签名正确后，更新同一路径的 APK。手机可使用上方固定下载链接。
