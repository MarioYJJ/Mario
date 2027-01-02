const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const html = fs.readFileSync(path.join(__dirname, '../assets/index.html'), 'utf8');
assert.equal(html, fs.readFileSync(path.join(__dirname, '../assets/party.html'), 'utf8'));
const script = html.split('<script>')[1].split('</script>')[0];
const element = () => ({
  style: {}, dataset: {}, classList: { add(){}, remove(){}, toggle(){}, contains(){return false} },
  querySelector(){return null}, querySelectorAll(){return []}, addEventListener(){}, offsetWidth:100, offsetLeft:6,
});
const elements = new Map(), pending = new Map();
let nextId = 0;
const timer = (fn, ms) => {const id = ++nextId; pending.set(id, {fn, ms}); return id};
const cancel = id => pending.delete(id);
const doc = {body:element(), getElementById(id){if(!elements.has(id))elements.set(id,element());return elements.get(id)},
  querySelector(){return element()}, querySelectorAll(){return []}, addEventListener(){}};
const audioEvents=[];
function Audio(src){this.src=src;this.paused=true;this.play=()=>{this.paused=false;audioEvents.push('play:'+src);return Promise.resolve()};this.pause=()=>{this.paused=true;audioEvents.push('pause:'+src)}}
const ctx = vm.createContext({Audio,
  document:doc, window:{scrollTo(){},addEventListener(){}}, localStorage:{getItem(k){return k==='party_settings'?'broken-json':null},setItem(){}},
  navigator:{}, requestAnimationFrame(){}, setTimeout:timer, setInterval:timer, clearTimeout:cancel, clearInterval:cancel,
});
const run = code => vm.runInContext(code, ctx);
run(script);
assert.equal(run('settings.vibrate'), true);
assert.equal(run('GAMES.length'), 5);
for (const [title,name] of [['🎲 大话骰','大话骰'],['🃏 小姐牌','小姐牌'],['🎈 气球炸弹','气球炸弹'],['👆 点击轮盘','点击轮盘'],['🍺 789','789']]){
 const header=run('ghead('+JSON.stringify(title)+',"动态说明")');
 assert.ok(header.includes('>'+name+'</div>'));
 assert.ok(header.includes('动态说明'));
 assert.ok(header.includes('data-act="exit"'));
 assert.ok(header.includes('aria-label="返回游戏首页"'));
 assert.ok(!header.includes(title));
}
run('openGame("dice"); DiceGame.shake()');
assert.equal(run('gameTimers.size'), 1);
assert.equal(run('diceSound.paused'), false);
assert.equal(audioEvents.filter(x=>x==='play:dice-shake.wav').length,1);
run('exitGame()');
assert.equal(pending.size, 0);
assert.equal(doc.onmouseup, null);
assert.equal(run('diceSound.paused'),true);
run('settings.sound=false;openGame("dice");DiceGame.shake()');
assert.equal(audioEvents.filter(x=>x==='play:dice-shake.wav').length,1);
run('exitGame();settings.sound=true');
run('openGame("dice"); DiceGame.shake()');
const task = [...pending.entries()][0];
pending.delete(task[0]); task[1].fn();
assert.equal(run('G.state'), 'covered');
assert.equal(run('G.dice.length'), 5);
run('exitGame(); openGame("d789"); G={turn:0}; D789Game.roll()');
assert.equal(run('gameTimers.size'), 2);
run('exitGame()');
assert.equal(pending.size, 0);
run('openGame("balloon"); BalloonGame.start(45,10)');
assert.equal(run('G.cells.filter(c=>c.bomb).length'), 10);
run('gameTimeout(function(){throw Error("old game callback")},780); BalloonGame.start(45,3)');
assert.equal(pending.size, 0);
assert.equal(run('G.cells.filter(c=>c.bomb).length'), 3);
run('exitGame()');
assert.equal(run("document.getElementById('homePager').hidden"),true);
assert.equal(run("document.getElementById('grid').innerHTML.match(/data-id=/g).length"),5);
run("GAMES.push({...GAMES[0],id:'test1'},{...GAMES[1],id:'test2'}); renderGrid('全部')");
assert.equal(run("document.getElementById('homePager').hidden"),false);
assert.equal(run("document.getElementById('grid').innerHTML.match(/data-id=/g).length"),6);
run("renderGrid('全部',1)");
assert.equal(run("document.getElementById('grid').innerHTML.match(/data-id=/g).length"),1);
assert.equal(run('homePage'),1);
run("renderGrid('扑克')");
assert.equal(run('homePage'),0);
assert.equal(run("document.getElementById('homePager').hidden"),true);
assert.ok(html.includes('data-view="wallpapers"'));
assert.ok(html.includes('data-set="sound"'));
assert.ok(fs.existsSync(path.join(__dirname,'../assets/dice-shake.wav')));
for(const name of ['retro-night.webp','midnight-blue.webp'])assert.ok(fs.existsSync(path.join(__dirname,'../assets/wallpapers',name)));
console.log('PASS: sound on/off and exit stop, wall assets, settings fallback, dice completion, exit cancellation, 789 exit cancellation, balloon restart, HTML parity, homepage pagination');
