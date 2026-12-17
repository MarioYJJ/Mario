const { buzz, rollDie, makeDie, pageBase } = require('../../utils/common');

const LIFT = 410; // rpx, matches APK 205px lift

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '🎲 大话骰', sub: '你的骰盅 · 喊点开牌口头来',
    dice: [], summary: [], open: false, stageOpen: false,
    lift: 0, cupOpacity: 1, dragging: false, shaking: false,
    hint: '点「摇骰子」摇好后，按住骰盅掀开看'
  },
  state: 'ready', // ready | covered | open | shaking
  values: [],
  onLoad() {
    this.values = [rollDie(), rollDie(), rollDie(), rollDie(), rollDie()];
    this.setData(Object.assign(pageBase(), { dice: this.values.map(makeDie) }));
  },
  onShow() { this.setData(pageBase()); },
  goBack() { wx.navigateBack(); },

  render() {
    const open = this.state === 'open';
    const counts = {};
    this.values.forEach(v => { counts[v] = (counts[v] || 0) + 1; });
    const summary = [6, 5, 4, 3, 2, 1]
      .filter(p => counts[p])
      .map(p => ({ p, n: counts[p] }));
    this.setData({
      dice: this.values.map(makeDie),
      summary, open, stageOpen: open,
      lift: open ? LIFT : 0,
      cupOpacity: open ? 0.36 : 1,
      shaking: this.state === 'shaking',
      hint: this.state === 'ready'
        ? '点「摇骰子」摇好后，按住骰盅掀开看'
        : open ? '看好了，松手骰盅自动扣上' : '按住骰盅掀开看，松手自动扣上'
    });
  },

  shake() {
    if (this.state === 'shaking') return;
    this.state = 'shaking';
    this.setData({ shaking: true, open: false, stageOpen: false, lift: 0, cupOpacity: 1 });
    buzz('heavy');
    setTimeout(() => buzz('heavy'), 300);
    setTimeout(() => buzz('medium'), 600);
    setTimeout(() => {
      this.values = [rollDie(), rollDie(), rollDie(), rollDie(), rollDie()];
      this.state = 'covered';
      buzz('medium');
      this.render();
    }, 1000);
  },

  onTouchStart(e) {
    if (this.state === 'shaking') return;
    this._touching = true;
    if (this.state === 'ready') return;
    // 按住就掀开查看
    this.state = 'open';
    buzz('light');
    this.render();
  },
  onTouchMove() {},
  onTouchEnd() {
    if (!this._touching) return;
    this._touching = false;
    if (this.state === 'ready') { this.shake(); return; }
    // 手一离开屏幕，骰盅自然掉下来扣上
    if (this.state === 'open') {
      this.state = 'covered';
      buzz('light');
      this.render();
    }
  }
});
  },
  onTouchMove(e) {
    if (!this._dragging) return;
    const scale = 750 / getApp().globalData.windowWidth;
    const dy = (this._startY - e.touches[0].clientY) * scale;
    this._moved = Math.max(this._moved, Math.abs(dy));
    const lift = Math.max(0, Math.min(LIFT, this._startLift + dy));
    this._lift = lift;
    this.setData({
      lift,
      cupOpacity: 1 - 0.64 * (lift / LIFT),
      stageOpen: lift > LIFT * 0.45
    });
  },
  onTouchEnd() {
    if (!this._dragging) return;
    this._dragging = false;
    this.setData({ dragging: false });
    if (this._moved < 16) {
      if (this.state === 'ready') { this.shake(); return; }
      this.state = this.state === 'open' ? 'covered' : 'open';
      buzz('light');
      this.render();
      return;
    }
    const nowOpen = (this._lift || 0) > LIFT * 0.4;
    if (nowOpen !== (this.state === 'open')) buzz('light');
    this.state = nowOpen ? 'open' : 'covered';
    this.render();
  }
});
