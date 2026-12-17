const { buzz, rollDie, makeDie, pageBase } = require('../../utils/common');

const LIFT = 410;

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '🎲 大话骰', sub: '你的骰盅 · 喊点开牌口头来',
    dice: [], summary: [], open: false, stageOpen: false,
    lift: 0, cupOpacity: 1, dragging: false, shaking: false,
    hint: '点「摇骰子」摇好后，按住骰盅掀开看'
  },
  state: 'ready',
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

  onTouchStart() {
    if (this.state === 'shaking') return;
    this._touching = true;
    if (this.state === 'ready') return;
    this.state = 'open';
    buzz('light');
    this.render();
  },
  onTouchMove() {},
  onTouchEnd() {
    if (!this._touching) return;
    this._touching = false;
    if (this.state === 'ready') { this.shake(); return; }
    if (this.state === 'open') {
      this.state = 'covered';
      buzz('light');
      this.render();
    }
  }
});
