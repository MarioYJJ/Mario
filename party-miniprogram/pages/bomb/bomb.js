const { buzz, pageBase } = require('../../utils/common');

const TOTAL = 45;

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '🎈 气球炸弹', sub: '固定 45 个气球 · 点爆炸弹的人喝酒',
    phase: 'setup', bombs: 10, cells: [], over: false
  },
  onLoad() { this.setData(pageBase()); },
  onShow() { this.setData(pageBase()); },
  goBack() { wx.navigateBack(); },

  onSlider(e) {
    const bombs = e.detail.value;
    if (bombs !== this.data.bombs) buzz('light');
    this.setData({ bombs });
  },
  start() {
    buzz('medium');
    this.newGame(this.data.bombs);
  },
  again() { this.newGame(this.data.bombs); },

  newGame(bombs) {
    const bombIdx = {};
    while (Object.keys(bombIdx).length < bombs) {
      bombIdx[Math.floor(Math.random() * TOTAL)] = 1;
    }
    // state: 0 intact, 1 popped (safe, vanished), 2 exploding, 3 skull
    this.cells = [];
    for (let i = 0; i < TOTAL; i++) {
      this.cells.push({ bomb: !!bombIdx[i], state: 0 });
    }
    this.found = 0;
    this.bombs = bombs;
    this.render();
  },
  render() {
    this.setData({
      phase: 'game',
      sub: '💣 还剩 ' + (this.bombs - this.found) + ' 个炸弹',
      cells: this.cells.map(c => ({ state: c.state })),
      over: this.found >= this.bombs
    });
  },
  tapCell(e) {
    const i = e.currentTarget.dataset.i;
    const c = this.cells[i];
    if (!c || c.state !== 0) return;
    if (c.bomb) {
      this.found++;
      c.state = 2;
      buzz('long');
      wx.showToast({
        title: this.found >= this.bombs ? '💥 最后一个炸弹！点的人喝酒' : '💥 炸弹！点的人喝酒！',
        icon: 'none'
      });
      this.render();
      setTimeout(() => {
        c.state = 3;
        this.render();
      }, 780);
    } else {
      c.state = 1;
      buzz('light');
      this.render();
    }
  }
});
