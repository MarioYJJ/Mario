const { buzz, pageBase } = require('../../utils/common');

const COLORS = ['#f472b6', '#22d3ee', '#fbbf24', '#a78bfa', '#34d399',
  '#fb7185', '#60a5fa', '#f97316', '#e879f9', '#4ade80'];
const HINT = '所有人把一根手指按在屏幕上\n2 根以上开始 3 秒倒计时';

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '👆 点击轮盘', sub: '每人放一根手指 · 选中谁谁喝',
    hint: HINT, hintSub: '', count: 0, rings: [], done: false, picking: false
  },
  pts: {},          // identifier -> {x, y, color, win}
  timer: null,
  done: false,
  lastFingerCount: 0,
  zoneRect: null,

  onLoad() { this.setData(pageBase()); },
  onShow() { this.setData(pageBase()); },
  onReady() {
    wx.createSelectorQuery().select('#fzone').boundingClientRect(rect => {
      this.zoneRect = rect;
    }).exec();
  },
  onUnload() { this.stopCd(); },
  goBack() { wx.navigateBack(); },

  draw() {
    const rings = Object.keys(this.pts).map(id => {
      const p = this.pts[id];
      return { id, x: p.x, y: p.y, color: p.color, win: !!p.win, hop: !!p.hop };
    });
    this.setData({ rings, done: this.done });
  },
  stopCd() {
    if (this.timer) { clearInterval(this.timer); this.timer = null; }
    this.setData({ count: 0 });
  },
  maybeStart() {
    if (this.done) return;
    const n = Object.keys(this.pts).length;
    if (n >= 2) {
      this.setData({ hint: '别松手，马上开奖…', hintSub: '' });
      let cd = 3;
      this.setData({ count: cd });
      buzz('medium');
      if (this.timer) clearInterval(this.timer);
      this.timer = setInterval(() => {
        cd--;
        if (cd > 0) {
          this.setData({ count: cd });
          buzz('medium');
        } else {
          clearInterval(this.timer);
          this.timer = null;
          const ids = Object.keys(this.pts);
          if (ids.length < 2) { this.setData({ count: 0 }); this.maybeStart(); return; }
          this.setData({ count: 0, picking: true, hint: '选谁呢…选谁呢…', hintSub: '' });
          this.done = true;
          const hops = 8 + Math.floor(Math.random() * 3);
          let h = 0, delay = 60;
          const hop = () => {
            const cur = Object.keys(this.pts);
            if (cur.length === 0) return;
            cur.forEach(id => { this.pts[id].hop = false; });
            if (h >= hops) {
              const winId = cur[Math.floor(Math.random() * cur.length)];
              this.pts[winId].win = true;
              this.setData({
                picking: false,
                hint: '🎯 选中的就是你，喝酒！',
                hintSub: '全部松手自动重开'
              });
              this.draw();
              buzz('long');
              return;
            }
            const id = cur[h % cur.length];
            this.pts[id].hop = true;
            this.draw();
            buzz('light');
            h++;
            delay = Math.min(280, delay * 1.35);
            this._hopTimer = setTimeout(hop, delay);
          };
          hop();
        }
      }, 1000);
    } else {
      this.stopCd();
      this.setData({ hint: HINT, hintSub: '' });
    }
  },

  onTouch(e) {
    const rect = this.zoneRect || { left: 0, top: 0 };
    const touches = e.touches || [];
    const next = {};
    touches.forEach(t => {
      const old = this.pts[t.identifier];
      next[t.identifier] = {
        x: t.clientX - rect.left,
        y: t.clientY - rect.top,
        color: old ? old.color : COLORS[Object.keys(next).length % COLORS.length],
        win: old ? old.win : false,
        hop: old ? old.hop : false
      };
    });
    const countChanged = touches.length !== this.lastFingerCount;
    this.pts = next;
    this.lastFingerCount = touches.length;
    this.draw();
    if (this.done) {
      if (touches.length === 0) {
        this.done = false;
        this.setData({ hint: HINT, hintSub: '', done: false });
      }
      return;
    }
    // Key fix: touchmove with the same finger count only moves rings;
    // it must NOT restart the countdown.
    if (countChanged) {
      if (e.type === 'touchstart') buzz('light');
      this.maybeStart();
    }
  }
});
