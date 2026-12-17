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
