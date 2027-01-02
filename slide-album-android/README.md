# 滑滑相册 SlideAlbum

当前版本 v1.0.6（versionCode 7），包名 com.mario.slidealbum。自己用，不发布。

## 玩法
- 左滑保留 / 上滑收藏 / 右滑删除 / 下滑上一张
- 照片和视频分开选，视频应用内播放，高清加载
- 深色磨砂玻璃 UI：照片取色模糊背景、冰雾色选中状态、分层信息卡、底部低饱和操作区；桌面图标黑白

## 协作规矩（GPT 和 Mario 都看）
- 这里是唯一源码基线，改完推回 GitHub，Mario 本地打包 APK 发用户。
- 版本号继续往后走，不用同版本号重发修正包；末位超 10 自动进位（1.0.10 -> 1.1.0），versionCode 同步增大。当前 versionCode/versionName 写在 build8.sh 的 aapt2 link 参数里，改版本改那里。
- res/drawable/ic_launcher.png 是二进制文件，不在仓库里。不要删除 AndroidManifest.xml 里的图标引用（@drawable/ic_launcher），打包时 Mario 本地补齐原图标。
- 改之前先看现有代码，改完自查：四个滑动方向、照片/视频分开、视频内播别跳第三方。
