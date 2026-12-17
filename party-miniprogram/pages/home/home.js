const { buzz, pageBase } = require('../../utils/common');

const GAMES = [
  { id: 'dice', name: '大话骰', cat: '骰子', icon: 'dice.png', c1: '#8b5cf6', c2: '#4c1d95', page: '/pages/dice/dice' },
  { id: 'lady', name: '小姐牌', cat: '扑克', icon: 'lady.png', c1: '#ec4899', c2: '#831843', page: '/pages/lady/lady' },
  { id: 'balloon', name: '气球炸弹', cat: '互动', icon: 'balloon.png', c1: '#f43f5e', c2: '#881337', page: '/pages/bomb/bomb' },
  { id: 'roulette', name: '点击轮盘', cat: '互动', icon: 'roulette.png', c1: '#06b6d4', c2: '#164e63', page: '/pages/roulette/roulette' },
  { id: 'd789', name: '789', cat: '骰子', icon: 'd789.png', c1: '#f59e0b', c2: '#92400e', page: '/pages/d789/d789' }
];

Page({
  data: {
    statusH: 44, wallpaper: '', navRight: false,
    cats: ['全部', '骰子', '扑克', '互动'], cat: '全部', list: GAMES
  },
  onShow() { this.setData(Object.assign(pageBase(), { navRight: false })); },
  pickCat(e) {
    const cat = e.currentTarget.dataset.cat;
    buzz('light');
    this.setData({ cat, list: GAMES.filter(g => cat === '全部' || g.cat === cat) });
  },
  openGame(e) {
    const g = GAMES.find(x => x.id === e.currentTarget.dataset.id);
    if (!g) return;
    buzz('light');
    wx.navigateTo({ url: g.page });
  },
  goSettings() {
    buzz('light');
    this.setData({ navRight: true });
    setTimeout(() => wx.redirectTo({ url: '/pages/settings/settings' }), 280);
  }
});
