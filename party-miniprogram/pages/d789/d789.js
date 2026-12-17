const { buzz, rollDie, makeDie, getRoster, saveRoster, pageBase } = require('../../utils/common');

const MIN = 2, MAX = 10;

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '🍺 789', sub: '3-10人 · 2颗骰 + 一个公杯',
    phase: 'setup', n: 2, inputs: [],
    turnName: '', dice: [makeDie(3), makeDie(4)],
    result: null, rolling: false
  },
  onLoad() {
    const roster = getRoster();
    const n = 2;
    const inputs = [];
    for (let i = 0; i < n; i++) inputs.push(roster[i] || '');
    this.setData(Object.assign(pageBase(), { n, inputs }));
  },
  onShow() { this.setData(pageBase()); },
  onUnload() { if (this._iv) clearInterval(this._iv); },
  goBack() { wx.navigateBack(); },

  minus() {
    if (this.data.n <= MIN) return;
    buzz('light');
    this.setData({ n: this.data.n - 1, inputs: this.data.inputs.slice(0, -1) });
  },
  plus() {
    if (this.data.n >= MAX) return;
    buzz('light');
    this.setData({ n: this.data.n + 1, inputs: this.data.inputs.concat(['']) });
  },
  onName(e) {
    // mutate only, no setData: avoids re-render/cursor jumps while typing
    this.data.inputs[e.currentTarget.dataset.i] = e.detail.value;
  },
  start() {
    const names = this.data.inputs.map((v, i) => (v || '').trim() || ('玩家' + (i + 1)));
    saveRoster(names);
    buzz('medium');
    this.names = names;
    this.turn = 0; this.dir = 1; this.round = 1;
    this.screen(null);
  },

  screen(result) {
    this.setData({
      phase: 'game',
      sub: '第 ' + this.round + ' 轮 · ' + (this.dir > 0 ? '顺时针 ➡️' : '⬅️ 逆时针'),
      turnName: this.names[this.turn],
      result
    });
  },
  next() {
    buzz('light');
    const step = this._nextStep || this.dir;
    this._nextStep = null;
    this.turn = (this.turn + step + this.names.length) % this.names.length;
    if (this.turn === 0) this.round++;
    this.screen(null);
    setTimeout(() => this.roll(), 250);
  },
  roll() {
    if (this.data.rolling) return;
    buzz('medium');
    this.setData({ rolling: true, result: null, turnName: this.names[this.turn] });
    this._iv = setInterval(() => {
      this.setData({ dice: [makeDie(rollDie()), makeDie(rollDie())] });
    }, 110);
    setTimeout(() => {
      clearInterval(this._iv);
      const d = [rollDie(), rollDie()];
      const sum = d[0] + d[1];
      const by = this.turn;
      const isPair = d[0] === d[1];
      const is11 = d[0] === 1 && d[1] === 1;
      let title = '', desc = '', btn = '🎲 摇下一把';
      if (sum === 6) {
        this._nextStep = -this.dir;
        const prev = (by - this.dir + this.names.length) % this.names.length;
        title = '↩️ 和为 6：上一家来摇！';
        desc = '下一把由上一家 ' + this.names[prev] + ' 摇，摇完没出 6 就按原方向继续往下一家。';
        btn = '上一家摇';
        buzz('medium');
      } else if (sum === 7) {
        title = '🎉 和为 7：往公杯加酒！';
        desc = this.names[by] + ' 往公杯里加酒，加多少自己看着办，加得越多后面的人越惨。';
        btn = '加完了，下一位';
        buzz('medium');
      } else if (sum === 8 || sum === 9) {
        title = sum === 8 ? '😱 和为 8：喝掉公杯一半！' : '💀 和为 9：喝光公杯！';
        desc = this.names[by] + ' 要喝掉公杯的' + (sum === 8 ? '一半' : '全部') + '。';
        btn = '喝完了，摇下一把';
        if (isPair) { this.dir *= -1; desc += ' 而且是对子，方向调转！'; }
        buzz('long');
      } else if (is11) {
        title = '👉 两个 1：指定任意一人喝一杯！';
        desc = this.names[by] + ' 现场点名一个倒霉蛋喝一杯。';
        btn = '点完了，下一位';
        buzz('medium');
      } else if (isPair) {
        this.dir *= -1;
        title = '🔄 对子！游戏方向调转';
        desc = '现在变成' + (this.dir > 0 ? '顺时针' : '逆时针') + '，上一位变成下一位。';
        btn = '下一位';
        buzz('light');
      } else {
        title = '😌 和为 ' + sum + '，安全过关';
        desc = '什么都不用做，轮到下一位紧张了。';
        btn = '下一位';
      }
      this.setData({ rolling: false, dice: d.map(makeDie) });
      this.screen({ byName: this.names[by], title, desc, btn });
    }, 900);
  }
});
