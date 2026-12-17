// Shared helpers: vibration, roster, dice, shuffle.
function buzz(type) {
  try {
    if (wx.getStorageSync('party_vibrate') === false) return;
  } catch (e) {}
  if (type === 'long') wx.vibrateLong({ fail() {} });
  else wx.vibrateShort({ type: type || 'light', fail() {} });
}

function getRoster() {
  try {
    const r = wx.getStorageSync('party_roster');
    return Array.isArray(r) ? r : [];
  } catch (e) { return []; }
}

function saveRoster(names) {
  try { wx.setStorageSync('party_roster', names); } catch (e) {}
}

function shuffle(a) {
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    const t = a[i]; a[i] = a[j]; a[j] = t;
  }
  return a;
}

function rollDie() { return 1 + Math.floor(Math.random() * 6); }

const PIPS = {
  1: [4], 2: [0, 8], 3: [0, 4, 8], 4: [0, 2, 6, 8],
  5: [0, 2, 4, 6, 8], 6: [0, 2, 3, 5, 6, 8]
};

// Returns a renderable die: { v, red, cells: [bool x9] }
function makeDie(v) {
  const cells = [];
  for (let i = 0; i < 9; i++) cells.push(PIPS[v].indexOf(i) >= 0);
  return { v, red: v === 1, cells };
}

function pageBase() {
  const app = getApp();
  let wallpaper = '';
  try { wallpaper = wx.getStorageSync('party_wallpaper') || ''; } catch (e) {}
  return {
    statusH: app.globalData.statusH,
    wallpaper
  };
}

module.exports = { buzz, getRoster, saveRoster, shuffle, rollDie, makeDie, pageBase };
