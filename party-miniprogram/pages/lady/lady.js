const { buzz, shuffle, getRoster, saveRoster, pageBase } = require('../../utils/common');

const RULES = {
  'A': { t: '点杀', d: '蒙住抽牌人的眼睛，其他人随便指一个人，蒙眼睛的人决定他喝不喝、喝多少。' },
  '2': { t: '小姐牌', d: '抽到的人成为「小姐」！之后任何人罚酒都要喊「小姐陪一个」，小姐必须陪同喝，直到下一张 2 出现。' },
  '3': { t: '逛三园', d: '由抽牌人起头，玩一轮逛三园，接不上的人喝。' },
  '4': { t: '决斗', d: '抽牌人随便找一个人决斗（猜拳或比大小），输的人喝。' },
  '5': { t: '照相机', d: '持牌人随时可以喊「照相机」，所有人必须定住不动，动的人喝一杯。' },
  '6': { t: '摸鼻子', d: '抽牌人摸一下鼻子，其他人都要紧跟着摸，最后一个摸到鼻子的人喝酒。' },
  '7': { t: '逢7过', d: '由抽牌人起头，玩一轮逢7过，数错的人喝。' },
  '8': { t: '厕所牌', d: '持牌人可以免费上厕所；没牌的人想去，必须先喝一杯。' },
  '9': { t: '自己喝', d: '没什么好说的，自己喝一杯。' },
  '10': { t: '复制牌', d: '复制上一张牌的规则，再执行一次。' },
  'J': { t: '左边喝', d: '抽牌人左边的人喝一杯。' },
  'Q': { t: '右边喝', d: '抽牌人右边的人喝一杯。' },
  'K': { t: 'K牌', d: '' }
};
const MIN = 2, MAX = 12;

Page({
  data: {
    statusH: 44, wallpaper: '',
    title: '🃏 小姐牌', sub: '扑克酒令 · 4-12人 · 一副牌',
    phase: 'setup', n: 6, inputs: [],
    names: [], tally: [], turnName: '', nextName: '',
    hist: [], status: [], card: null, rule: null, extra: '', over: false
  },
  onLoad() {
    const roster = getRoster();
    const n = Math.min(MAX, Math.max(MIN, roster.length || 6));
    const inputs = [];
    for (let i = 0; i < n; i++) inputs.push(roster[i] || '');
    this.setData(Object.assign(pageBase(), { n, inputs }));
  },
  onShow() { this.setData(pageBase()); },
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
    this.tally = names.map(() => 0);
    this.newDeck();
  },

  newDeck() {
    const suits = ['♠', '♥', '♣', '♦'];
    const ranks = ['A', '2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K'];
    const deck = [];
    suits.forEach(s => ranks.forEach(r => deck.push({ rank: r, suit: s, red: s === '♥' || s === '♦' })));
    this.deck = shuffle(deck);
    this.turn = 0; this.lady = -1; this.k = 0;
    this.camera = []; this.toilet = []; this.hist = []; this.over = false;
    this.showDraw();
  },
  statusList() {
    const s = [
      { text: '💁 小姐：' + (this.lady >= 0 ? this.names[this.lady] : '还没出现'), cur: this.lady >= 0 },
      { text: '👑 K 已出 ' + this.k + '/4', cur: false },
      { text: '🃏 还剩 ' + this.deck.length + ' 张', cur: false }
    ];
    if (this.camera.length) s.push({ text: '📸 照相机：' + this.camera.map(i => this.names[i]).join('、'), cur: false });
    if (this.toilet.length) s.push({ text: '🚻 厕所牌：' + this.toilet.map(i => this.names[i]).join('、'), cur: false });
    return s;
  },
  showDraw() {
    this.setData({
      phase: 'draw', sub: '扑克酒令 · 轮流抽牌',
      names: this.names, tally: this.tally, hist: this.hist,
      turnName: this.names[this.turn], status: this.statusList()
    });
  },
  reshuffle() { buzz('light'); this.newDeck(); },
  again() { buzz('medium'); this.newDeck(); },

  draw() {
    if (!this.deck.length) {
      wx.showToast({ title: '牌抽完了，洗牌重开吧', icon: 'none' });
      return;
    }
    const card = this.deck.pop();
    const drawer = this.turn;
    this.hist.push(card);
    buzz('medium');
    let rule = RULES[card.rank];
    let extra = '';
    if (card.rank === '10') {
      const prev = this.hist.length > 1 ? this.hist[this.hist.length - 2] : null;
      if (prev && prev.rank !== '10') {
        const pr = RULES[prev.rank];
        rule = { t: '复制牌 · 复制 ' + prev.rank + '「' + pr.t + '」', d: pr.d };
      } else if (prev) {
        rule = { t: '复制牌', d: '上一张也是复制牌，没有可复制的，自己喝一杯。' };
      } else {
        rule = { t: '复制牌', d: '这是第一张牌，没有上一张可复制，自己喝一杯。' };
      }
    }
    if (card.rank === '2') {
      this.lady = drawer;
      extra = '现在的小姐是 ' + this.names[drawer] + '，罚酒记得喊「小姐陪一个」！';
    }
    if (card.rank === '5' && this.camera.indexOf(drawer) < 0) this.camera.push(drawer);
    if (card.rank === '8' && this.toilet.indexOf(drawer) < 0) this.toilet.push(drawer);
    if (card.rank === 'J') extra = '左边是 ' + this.names[(drawer - 1 + this.names.length) % this.names.length] + '，喝一杯！';
    if (card.rank === 'Q') extra = '右边是 ' + this.names[(drawer + 1) % this.names.length] + '，喝一杯！';
    if (card.rank === 'K') {
      this.k++;
      const amounts = ['半杯', '1 杯', '1 杯半', '2 杯'];
      rule = {
        t: 'K牌 · 第 ' + this.k + ' 张',
        d: '抽到 K 的人喝 ' + amounts[this.k - 1] + '。' + (this.k >= 4 ? '这是第 4 张 K，本局游戏结束！' : '')
      };
      if (this.k >= 4) this.over = true;
    }
    this.setData({
      phase: 'card',
      sub: '扑克酒令 · ' + this.names[drawer] + ' 抽到了',
      names: this.names, tally: this.tally, hist: this.hist,
      card, rule, extra, over: this.over,
      nextName: this.names[(this.turn + 1) % this.names.length],
      status: this.statusList()
    });
  },
  next() {
    this.turn = (this.turn + 1) % this.names.length;
    this.draw();
  },
  tallyTap(e) {
    const i = e.currentTarget.dataset.i;
    this.tally[i]++;
    buzz('light');
    this.setData({ tally: this.tally });
    wx.showToast({ title: this.names[i] + ' 已喝 ' + this.tally[i] + ' 杯 🍺', icon: 'none' });
  }
});
