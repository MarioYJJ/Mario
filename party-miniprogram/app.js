App({
  globalData: {
    statusH: 44,
    windowWidth: 375,
    windowHeight: 667
  },
  onLaunch() {
    try {
      const info = wx.getWindowInfo();
      this.globalData.statusH = info.statusBarHeight || 44;
      this.globalData.windowWidth = info.windowWidth || 375;
      this.globalData.windowHeight = info.windowHeight || 667;
    } catch (e) {}
  }
});
