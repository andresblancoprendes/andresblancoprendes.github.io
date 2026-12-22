(async()=>{'use strict';
await window.blReady;
const stage=document.getElementById('carousel-stage');if(!stage)return;
const cards=Array.from(stage.querySelectorAll('.swipe-card')),dots=Array.from(document.querySelectorAll('.carousel-dots button')),status=document.getElementById('slide-status'),reduced=window.matchMedia('(prefers-reduced-motion: reduce)'),shell=document.querySelector('.carousel-shell');
if(!cards.length)return;
let current=0,busy=false,gesture=null,suppressUntil=0,hintTimer=0,visible=true,lastTouch=0;
const wrap=n=>(n+cards.length)%cards.length,title=c=>c.querySelector('h3').textContent.trim(),clamp=(n,a,b)=>Math.max(a,Math.min(b,n));
const threshold=()=>Math.min(46,Math.max(22,stage.clientWidth*.065));
function updateUI(){cards.forEach((card,i)=>{const active=i===current;card.classList.toggle('active',active);card.inert=!active;card.setAttribute('aria-hidden',String(!active));});dots.forEach((dot,i)=>{if(i===current)dot.setAttribute('aria-current','true');else dot.removeAttribute('aria-current');});status.textContent=title(cards[current])+' · '+(current+1)+' de '+cards.length;window.dispatchEvent(new CustomEvent('bl-card',{detail:cards[current].id}));}
function syncDownloads(){for(const card of cards){const row=document.querySelector('.quick-row[data-app="'+card.id+'"]');if(!row)continue;const a=card.querySelector('.download'),small=card.querySelector('.release-info');row.querySelector('strong').textContent=title(card);if(a)row.querySelector('a').href=a.href;if(small)row.querySelector('small').textContent=small.textContent;}}
function stopHint(){clearTimeout(hintTimer);cards.forEach(c=>c.classList.remove('idle-hint'));}
function armHint(){stopHint();if(!visible||document.hidden||reduced.matches||busy||gesture)return;hintTimer=setTimeout(()=>{if(!visible||document.hidden||reduced.matches||busy||gesture)return;const card=cards[current];card.classList.add('idle-hint');card.addEventListener('animationend',()=>card.classList.remove('idle-hint'),{once:true});},5000);}
const matchHash=()=>cards.findIndex(c=>'#'+c.id===location.hash);
const hashIndex=matchHash();if(hashIndex>=0)current=hashIndex;
stage.classList.add('enhanced');updateUI();syncDownloads();
new MutationObserver(syncDownloads).observe(stage,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['href']});
function reset(card){card.classList.remove('stack-under','stack-drag','stack-out','stack-settle','stack-back','idle-hint');card.style.transform='';card.style.opacity='';}
function pose(card,x,y=0){const tilt=reduced.matches?0:clamp(x/stage.clientWidth*17,-12,12);card.style.transform='translate3d('+x+'px,'+clamp(y*.18,-24,24)+'px,0) rotate('+tilt+'deg)';}
function under(index,dx){const card=cards[index];const reveal=clamp(Math.abs(dx)/(stage.clientWidth*.42),0,1);card.classList.add('stack-under');card.style.transform='translate3d(0,'+(7*(1-reveal))+'px,0) scale('+(0.965+.035*reveal)+')';card.style.opacity='1';}
function settle(index,dir,g){index=wrap(index);if(busy||index===current)return;stopHint();const before=cards[current],after=cards[index];if(reduced.matches){cards.forEach(reset);current=index;updateUI();armHint();return;}busy=true;const x=g?.dx??0,y=g?.dy??0;
cards.forEach(c=>{if(c!==before&&c!==after)reset(c)});
before.classList.add('stack-drag');pose(before,x,y);under(index,x);before.getBoundingClientRect();before.classList.remove('stack-drag');before.classList.add('stack-out');after.classList.add('stack-settle');
requestAnimationFrame(()=>{const exit= Math.max(window.innerWidth,stage.clientWidth)*1.13;pose(before,-Math.sign(dir)*exit,y);before.style.opacity='.15';after.style.transform='translate3d(0,0,0) scale(1)';});
setTimeout(()=>{reset(before);reset(after);current=index;updateUI();busy=false;armHint();},255);}
function show(index,dir){if(busy||gesture||wrap(index)===current){armHint();return;}settle(index,dir);}
function step(dir){show(current+dir,dir);}
dots.forEach((dot,i)=>dot.addEventListener('click',()=>show(i,i>current?1:-1)));
window.addEventListener('hashchange',()=>{const i=matchHash();if(i>=0&&i!==current)show(i,i>current?1:-1);});
shell.addEventListener('keydown',e=>{if(e.key==='ArrowLeft'||e.key==='ArrowRight'){e.preventDefault();step(e.key==='ArrowRight'?1:-1);}});
function begin(id,x,y,kind){if(busy||gesture||cards.length<2)return;stopHint();const now=performance.now();gesture={id,kind,x,y,lastX:x,lastT:now,startT:now,velocity:0,dx:0,dy:0,horizontal:false,neighbor:null};}
function move(id,x,y,kind,event){if(!gesture||gesture.id!==id||gesture.kind!==kind)return;const g=gesture,dx=x-g.x,dy=y-g.y;
if(!g.horizontal){
 if(Math.abs(dy)>10&&Math.abs(dy)>Math.abs(dx)*1.35){gesture=null;armHint();return;}
 if(Math.abs(dx)<4||Math.abs(dx)<Math.abs(dy)*.8)return;
 g.horizontal=true;cards[current].classList.add('stack-drag');
 if(kind==='pointer'){try{stage.setPointerCapture(id)}catch{}}
}
if(event.cancelable)event.preventDefault();
const now=performance.now(),dt=Math.max(1,now-g.lastT),speed=(x-g.lastX)/dt;g.velocity=g.velocity*.4+speed*.6;g.lastX=x;g.lastT=now;g.dx=dx;g.dy=dy;
const neighbor=wrap(current+(dx<0?1:-1));if(g.neighbor!==null&&g.neighbor!==neighbor)reset(cards[g.neighbor]);g.neighbor=neighbor;
under(neighbor,dx);pose(cards[current],dx,dy);
}
function cancelDrag(g){const before=cards[current],neighbor=g.neighbor===null?null:cards[g.neighbor];if(reduced.matches){cards.forEach(reset);armHint();return;}busy=true;before.classList.remove('stack-drag');before.classList.add('stack-back');if(neighbor)neighbor.classList.add('stack-settle');
requestAnimationFrame(()=>{before.style.transform='translate3d(0,0,0)';if(neighbor){neighbor.style.transform='translate3d(0,7px,0) scale(.965)';neighbor.style.opacity='0';}});
setTimeout(()=>{reset(before);if(neighbor)reset(neighbor);busy=false;armHint();},220);}
function end(id,x,y,kind,cancel){if(!gesture||gesture.id!==id||gesture.kind!==kind)return;const g=gesture;gesture=null;
const dx=Number.isFinite(x)?x-g.x:g.dx,dy=Number.isFinite(y)?y-g.y:g.dy;
if(!g.horizontal){if(!cancel&&Math.abs(dx)>=threshold()&&Math.abs(dx)>Math.abs(dy)*.8){g.horizontal=true;g.dx=dx;g.dy=dy;}else{armHint();return;}}
g.dx=dx;g.dy=dy;const elapsed=Math.max(1,performance.now()-g.startT);const fast=Math.abs(dx)>=12&&(Math.abs(g.velocity)>.27||Math.abs(dx)/elapsed>.26);const commit=!cancel&&(Math.abs(dx)>=threshold()||fast);
suppressUntil=Date.now()+320;if(commit){const dir=dx<0?1:-1;settle(current+dir,dir,g);}else cancelDrag(g);}
stage.addEventListener('touchstart',e=>{lastTouch=Date.now();if(e.touches.length!==1){if(gesture?.kind==='touch')end(gesture.id,NaN,NaN,'touch',true);return;}const t=e.changedTouches[0];begin(t.identifier,t.clientX,t.clientY,'touch');},{passive:true});
stage.addEventListener('touchmove',e=>{if(gesture?.kind!=='touch')return;const t=Array.from(e.touches).find(t=>t.identifier===gesture.id);if(t)move(t.identifier,t.clientX,t.clientY,'touch',e);},{passive:false});
stage.addEventListener('touchend',e=>{lastTouch=Date.now();if(gesture?.kind!=='touch')return;const t=Array.from(e.changedTouches).find(t=>t.identifier===gesture.id);if(t){if(gesture.horizontal&&e.cancelable)e.preventDefault();end(t.identifier,t.clientX,t.clientY,'touch',false);}},{passive:false});
stage.addEventListener('touchcancel',e=>{if(gesture?.kind==='touch')end(gesture.id,NaN,NaN,'touch',true);},{passive:true});
stage.addEventListener('pointerdown',e=>{if(e.pointerType==='touch'||Date.now()-lastTouch<650||!e.isPrimary||(e.pointerType==='mouse'&&e.button!==0))return;begin(e.pointerId,e.clientX,e.clientY,'pointer');});
stage.addEventListener('pointermove',e=>{if(e.pointerType!=='touch')move(e.pointerId,e.clientX,e.clientY,'pointer',e);});
stage.addEventListener('pointerup',e=>{if(e.pointerType!=='touch')end(e.pointerId,e.clientX,e.clientY,'pointer',false);});
stage.addEventListener('pointercancel',e=>{if(e.pointerType!=='touch')end(e.pointerId,NaN,NaN,'pointer',true);});
stage.addEventListener('lostpointercapture',e=>{if(e.pointerType!=='touch')end(e.pointerId,NaN,NaN,'pointer',true);});
stage.addEventListener('pointerleave',e=>{if(gesture?.kind==='pointer'&&!gesture.horizontal)end(e.pointerId,NaN,NaN,'pointer',true);});
stage.addEventListener('click',e=>{if(Date.now()<suppressUntil){e.preventDefault();e.stopPropagation();}},true);stage.addEventListener('dragstart',e=>e.preventDefault());
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopHint();else armHint()});
if('IntersectionObserver' in window)new IntersectionObserver(entries=>{visible=entries[0].isIntersecting&&entries[0].intersectionRatio>=.4;if(visible)armHint();else stopHint();},{threshold:[0,.4]}).observe(stage);
armHint();
})();