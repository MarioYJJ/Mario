/* No dependencies; validates script syntax and core editor behavior with a DOM stub.
   Visual/native regressions still require Android or a real browser. */
const assert=require('node:assert/strict'), fs=require('node:fs'), vm=require('node:vm'), path=require('node:path');
const html=fs.readFileSync(path.join(__dirname,'../assets/index.html'),'utf8');
const scripts=[...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(x=>x[1]);
for(const script of scripts)new vm.Script(script);
const cache=new Map(), storage=new Map([['tele_draft','上次未完成的稿件'],['tele_queue','{"invalid":true}']]);
function node(id){
 if(cache.has(id))return cache.get(id);
 const cls=new Set(), handlers={}, styles=new Map();
 const n={id,value:'',min:0,max:100,textContent:'',innerHTML:'',children:[],dataset:{},clientHeight:800,clientWidth:390,scrollHeight:1000,scrollTop:0,offsetHeight:500,offsetWidth:100,
 style:{setProperty(k,v){styles.set(k,v)},getPropertyValue(k){return styles.get(k)||''}},
 classList:{contains:k=>cls.has(k),add:k=>cls.add(k),remove:k=>cls.delete(k),toggle(k,v){if(v===undefined)v=!cls.has(k);v?cls.add(k):cls.delete(k);return v}},
 addEventListener(k,f){(handlers[k]??=[]).push(f)}, fire(k,e={}){for(const f of handlers[k]||[])f({target:n,preventDefault(){},...e})}, focus(){},blur(){},click(){n.fire('click')},getBoundingClientRect(){return {left:0,right:100,top:0,bottom:100,width:100,height:100}}};
 cache.set(id,n);return n;
}
const doc={getElementById:node,body:node('body'),addEventListener(){},documentElement:node('html'),fullscreenEnabled:false,hidden:false};
const timers=new Map();let timerID=0;
const window={innerWidth:390,innerHeight:800,addEventListener(){},scrollTo(){},scrollY:0};
const ctx=vm.createContext({window,document:doc,localStorage:{getItem:k=>storage.get(k)||null,setItem:(k,v)=>storage.set(k,String(v)),removeItem:k=>storage.delete(k)},
 screen:{orientation:{}},navigator:{},setTimeout:(f,ms)=>{timers.set(++timerID,{f,ms});return timerID},clearTimeout:id=>timers.delete(id),setInterval:(f,ms)=>{timers.set(++timerID,{f,ms});return timerID},clearInterval:id=>timers.delete(id),
 requestAnimationFrame:()=>++timerID,cancelAnimationFrame(){},Date,console});
vm.runInContext(scripts[0],ctx);
assert.equal(node('editor').value,'上次未完成的稿件');
node('editor').value='新的草稿';node('editor').fire('input');
assert.equal(storage.get('tele_draft'),'新的草稿');assert.match(node('stats').textContent,/4 字/);
assert.equal(node('draftStatus').textContent,'已保存到本机');
node('queueAddBtn').click();
assert.equal(JSON.parse(storage.get('tele_queue')).length,1);
assert.equal(node('homeToast').classList.contains('show'),true);
assert.match(node('homeToast').textContent,/已加入队列/);
node('editor').value='  今天   好  ';node('tidyBtn').click();assert.equal(storage.get('tele_draft'),'今天好');
node('clearBtn').click();assert.equal(storage.get('tele_draft'),'');
node('undoDraft').click();assert.equal(storage.get('tele_draft'),'今天好');
node('fontPlus').click();assert.equal(JSON.parse(storage.get('tele_prefs')).font,16);
node('sampleBtn').click();assert.ok(storage.get('tele_draft').length>100);
node('startPortrait').click();assert.equal(node('stage').className.includes(' open'),true);
node('exitBtn').click();assert.equal(node('stage').className.includes(' open'),false);
assert.ok(html.includes('}, 1000);'));assert.ok(html.includes('cancelCountdown();'));
for(const f of ['kai.woff2','song.woff2','yuan.woff2'])assert.ok(html.includes('fonts/'+f));
console.log('PASS: all inline JS parses, draft restore/save/tidy/clear/undo/sample, settings persistence, queue recovery/add, homepage toast, prompt entry/exit, font references');
