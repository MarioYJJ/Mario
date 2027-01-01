const { chromium } = require('playwright');
const assert = require('node:assert/strict');
const path = require('node:path');
const {pathToFileURL}=require('node:url');
(async()=>{
 const browser=await chromium.launch({...(process.env.CHROMIUM_BIN?{executablePath:process.env.CHROMIUM_BIN}:{}),headless:true,args:['--no-sandbox']});
 try{
 for(const [width,height] of [[320,480],[360,640],[393,780],[414,860],[430,930],[480,720]]){
  const page=await browser.newPage({viewport:{width,height},isMobile:true,hasTouch:true,deviceScaleFactor:1});
  await page.goto(pathToFileURL(path.join(__dirname,'../assets/index.html')).href);
  await page.waitForTimeout(600);
  async function check(count){
   const g=await page.evaluate(()=>{
    const rc=e=>{const b=e.getBoundingClientRect();return {top:b.top,bottom:b.bottom,width:b.width,height:b.height,left:b.left,right:b.right}};
    const cards=[...document.querySelectorAll('#grid .card')].map(rc);
    const nav=rc(document.querySelector('#mainNav')),footer=rc(document.querySelector('#view-home footer'));
    window.scrollTo(0,300);
    return {cards,nav,footer,scrollY,scrollHeight:document.documentElement.scrollHeight,vh:innerHeight,header:rc(document.querySelector('h1'))};
   });
   assert.equal(g.cards.length,count);assert.equal(g.scrollY,0);assert.ok(g.scrollHeight<=g.vh+1,JSON.stringify(g));assert.ok(g.header.top>=0);assert.ok(g.footer.bottom<=g.nav.top+1,JSON.stringify(g));assert.ok(g.nav.bottom<=height+1);
   for(const c of g.cards){assert.ok(c.bottom<=g.footer.top+1);assert.ok(c.left>=0&&c.right<=width+1);assert.ok(c.height>=58);assert.ok(Math.abs(c.height-g.cards[0].height)<1);assert.ok(Math.abs(c.width-g.cards[0].width)<1)}
   return Math.round(g.cards[0].height);
  }
  const cardHeight=await check(5);
  await page.locator('#chips [data-cat="骰子"]').click();await page.waitForTimeout(500);assert.equal(await check(2),cardHeight);
  await page.locator('#chips [data-cat="全部"]').click();await page.waitForTimeout(500);
  // More than six games remain reachable without a scrolling homepage.
  await page.evaluate(()=>{GAMES.push({...GAMES[0],id:'test1'},{...GAMES[1],id:'test2'});renderGrid('全部')});
  await page.waitForTimeout(500);await check(6);
  await page.locator('#homePager button').last().click();await page.waitForTimeout(500);await check(1);
  await page.evaluate(()=>{GAMES.splice(5);renderGrid('全部',0)});
  await page.waitForTimeout(500);
  await page.locator('#mainNav [data-view="settings"]').click();
  await page.evaluate(()=>window.scrollTo(0,10000));
  const settings=await page.evaluate(()=>({scrollY,scrollHeight:document.documentElement.scrollHeight,innerHeight}));
  if(settings.scrollHeight>settings.innerHeight+1)assert.ok(settings.scrollY>0);
  await page.locator('#mainNav [data-view="home"]').click();await page.waitForTimeout(500);await check(5);
  await page.locator('#grid [data-id="dice"]').click();assert.equal(await page.locator('#gameView').isVisible(),true);await page.locator('#gameView .backbtn').click();await page.waitForTimeout(500);await check(5);
  if(width===393){await page.evaluate(()=>{localStorage.setItem('party_design',JSON.stringify({theme:'chalk',opacity:75,size:105,dim:60,icons:false}))});await page.reload();await page.waitForTimeout(700);await page.screenshot({path:'/tmp/party-v133-preview.png'})}
  console.log('PASS',width+'x'+height,'card height',cardHeight);
  await page.close();
 }
 } finally{await browser.close()}
})().catch(e=>{console.error(e);process.exit(1)});
