(function(){
'use strict';
var list=[
 {id:'retro-night',name:'夜场复古',src:'wallpapers/retro-night.webp',dim:20},
 {id:'midnight-blue',name:'午夜蓝涂鸦',src:'wallpapers/midnight-blue.webp',dim:20},
 {id:'chalk',name:'黑板涂鸦',src:'wallpapers/chalk.png',dim:60},
 {id:'charcoal',name:'炭灰速写',src:'wallpapers/charcoal.png',dim:60},
 {id:'pencil',name:'复古铅笔画',src:'wallpapers/pencil.png',dim:60},
 {id:'aurora',name:'默认极光',src:null,dim:60}
];
var defaults={theme:'aurora',opacity:75,size:105,dim:60,icons:false};
var p=Object.assign({},defaults);
try{var savedDesign=localStorage.getItem('party_design');var old=JSON.parse(savedDesign||'{}');if(old&&typeof old==='object')Object.assign(p,old);if(!savedDesign&&localStorage.getItem('party_wallpaper')){p.theme='custom';p.dim=60}}catch(e){}
var $=function(id){return document.getElementById(id)};
function bounded(v,min,max,def){var n=Number(v);return Number.isFinite(n)?Math.max(min,Math.min(max,n)):def}
p.opacity=bounded(p.opacity,0,75,75);p.size=bounded(p.size,65,145,105);p.dim=bounded(p.dim,0,80,60);p.icons=!!p.icons;
if(!list.some(function(w){return w.id===p.theme})&&p.theme!=='custom'){p.theme=defaults.theme;p.dim=defaults.dim}
var setOriginal=applyCustomBg;
function save(){try{localStorage.setItem('party_design',JSON.stringify(p))}catch(e){}}
function wallName(){var t=list.find(function(w){return w.id===p.theme});return t?t.name:'自定义壁纸'}
function updateControls(){
 document.documentElement.style.setProperty('--art-opacity',p.opacity/100);
 document.documentElement.style.setProperty('--art-size',p.size+'%');
 document.documentElement.style.setProperty('--wall-dim',p.dim/100);
 document.body.classList.toggle('preview-icons',p.icons);
 $('artOpacity').value=p.opacity;$('opacityVal').textContent=p.opacity+'%';
 $('artSize').value=p.size;$('sizeVal').textContent=p.size+'%';
 $('wallDim').value=p.dim;$('dimVal').textContent=p.dim+'%';
 $('showIcons').checked=p.icons;
 $('selectedWall').textContent=wallName();
 document.querySelectorAll('.wall-option').forEach(function(b){b.setAttribute('aria-pressed',String(b.dataset.wall===p.theme))});
 save();
}
function showWall(){
 if(p.theme==='custom'){var data=localStorage.getItem('party_wallpaper');if(data)setOriginal(data);else{p.theme=defaults.theme;showWall();return}}
 else{var theme=list.find(function(w){return w.id===p.theme});if(theme&&theme.src)document.querySelector('.aurora').style.background='url("'+theme.src+'") center/cover no-repeat';else setOriginal(null)}
 updateControls();
}
applyCustomBg=function(data){setOriginal(data);p.theme=data?'custom':'aurora';p.dim=60;updateControls()};
$('wallGrid').innerHTML=list.map(function(w){
 var style=w.src?'background-image:url('+w.src+')':'background:linear-gradient(135deg,#061924,#168d76,#573990,#06140d)';
 return '<button type="button" class="wall-option" data-wall="'+w.id+'" aria-pressed="false"><span class="wall-thumb" style="'+style+'"></span><span class="wall-label">'+w.name+'</span></button>'
}).join('');
$('wallGrid').addEventListener('click',function(e){var b=e.target.closest('[data-wall]');if(!b)return;var w=list.find(function(x){return x.id===b.dataset.wall});if(!w)return;p.theme=w.id;p.dim=w.dim;showWall();toast('已应用 '+w.name)});
['artOpacity','artSize','wallDim'].forEach(function(id,i){$(id).addEventListener('input',function(e){p[['opacity','size','dim'][i]]=Number(e.target.value);updateControls()})});
$('showIcons').addEventListener('change',function(e){p.icons=e.target.checked;updateControls()});
$('resetDesign').onclick=function(){p.opacity=defaults.opacity;p.size=defaults.size;p.icons=defaults.icons;var wall=list.find(function(w){return w.id===p.theme});p.dim=wall?wall.dim:60;showWall();toast('已恢复默认调整')};
showWall();
})();
