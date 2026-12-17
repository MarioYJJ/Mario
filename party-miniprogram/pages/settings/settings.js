const { buzz, pageBase } = require('../../utils/common');

Page({
  data: { statusH: 44, wallpaper: '', vibrate: true, navRight: true },
  onShow() {
    let vibrate = true;
    try { vibrate = wx.getStorageSync('party_vibrate') !== false; } catch (e) {}
    this.setData(Object.assign(pageBase(), { vibrate, navRight: true }));
  },
  toggleVibrate() {
    const vibrate = !this.data.vibrate;
    try { wx.setStorageSync('party_vibrate', vibrate); } catch (e) {}
    this.setData({ vibrate });
    if (vibrate) buzz('light');
  },
  pickBg() {
    wx.chooseMedia({
      count: 1, mediaType: ['image'], sourceType: ['album'],
      success: res => {
        const temp = res.tempFiles && res.tempFiles[0] && res.tempFiles[0].tempFilePath;
        if (!temp) return;
        const fs = wx.getFileSystemManager();
        fs.saveFile({
          tempFilePath: temp,
          success: r => {
            try { wx.setStorageSync('party_wallpaper', r.savedFilePath); } catch (e) {}
            this.setData({ wallpaper: r.savedFilePath });
            buzz('light');
            wx.showToast({ title: '壁纸已换上', icon: 'none' });
          },
          fail: () => wx.showToast({ title: '壁纸保存失败，再试一次', icon: 'none' })
        });
      }
    });
  },
  resetBg() {
    try { wx.removeStorageSync('party_wallpaper'); } catch (e) {}
    this.setData({ wallpaper: '' });
    buzz('light');
  },
  goHome() {
    buzz('light');
    this.setData({ navRight: false });
    setTimeout(() => wx.redirectTo({ url: '/pages/home/home' }), 280);
  }
});
