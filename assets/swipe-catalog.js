(()=>{'use strict';
const stage=document.getElementById('carousel-stage');if(!stage)return;
const cards=Array.from(stage.querySelectorAll('.swipe-card')),dots=Array.from(document.querySelectorAll('.carousel-dots button')),status=document.getElementById('slide-status'),reduced=window.matchMedia('(prefers-reduced-motion: reduce)'),shell=document.querySelector('.carousel-shell');
let current=0,busy=false,gesture=null,suppressUntil=0,hintTimer=0,visible=true;
const wrap=n=>(n+cards.length)%cards.length,title=c=>c.querySelector('h3').textContent.trim(),travel=()=>stage.clientWidth+12;
function updateUI(){cards.forEach((card,i)=>{const active=i===current;card.classList.toggle('active',active);card.inert=!active;card.setAttribute('aria-hidden',String(!active));});dots.forEach((dot,i)=>{if(i===current)dot.setAttribute('aria-current','true');else dot.removeAttribute('aria-current');});status.textContent=title(cards[current])+' · '+(current+1)+' de '+cards.length;}
function syncDownloads(){for(const card of cards){const row=document.querySelector('.quick-row[data-app="'+card.id+'"]');if(!row)continue;const a=card.querySelector('.download'),small=card.querySelector('.release-info');row.querySelector('strong').textContent=title(card);if(a)row.querySelector('a').href=a.href;if(small)row.querySelector('small').textContent=small.textContent;}}
function stopHint(){clearTimeout(hintTimer);cards.forEach(c=>c.classList.remove('idle-hint'));}
function armHint(){stopHint();if(!visible||document.hidden||reduced.matches||busy||gesture)return;hintTimer=setTimeout(()=>{if(!visible||document.hidden||reduced.matches||busy||gesture)return;const card=cards[current];card.classList.add('idle-hint');card.addEventListener('animationend',()=>card.classList.remove('idle-hint'),{once:true});},5000);}
const matchHash=()=>cards.findIndex(c=>'#'+c.id===location.hash);
const hashIndex=matchHash();if(hashIndex>=0)current=hashIndex;
stage.classList.add('enhanced');updateUI();syncDownloads();
new MutationObserver(syncDownloads).observe(stage,{subtree:true,childList:true,characterData:true,attributes:true,attributeFilter:['href']});
function reset(card){card.classList.remove('moving','dragging','drag-neighbor','idle-hint');card.style.transform='';card.style.opacity='';card.style.transition='';}
function translate(card,x){card.style.transform='translate3d('+x+'px,0,0)';}
function prepareNeighbor(index,x){const card=cards[index];card.classList.add('drag-neighbor');translate(card,x);}
function settle(index,dir,dx=0){index=wrap(index);if(busy)return;stopHint();const before=cards[current],after=cards[index];const sign=dir>0?1:-1;const distance=travel();
if(reduced.matches){cards.forEach(reset);current=index;updateUI();armHint();return;}
busy=true;
cards.forEach(c=>{if(c!==before&&c!==after)reset(c)});
before.classList.remove('idle-hint');before.classList.add('dragging');translate(before,dx);
prepareNeighbor(index,dx+sign*distance);
before.getBoundingClientRect();
before.classList.remove('dragging');after.classList.remove('drag-neighbor');before.classList.add('moving');after.classList.add('moving');
requestAnimationFrame(()=>{translate(before,-sign*distance);translate(after,0);});
setTimeout(()=>{reset(before);reset(after);current=index;updateUI();busy=false;armHint();},350);}
function show(index,dir){if(busy||gesture||wrap(index)===current){armHint();return;}settle(index,dir,0);}
function step(dir){show(current+dir,dir);}
dots.forEach((dot,i)=>dot.addEventListener('click',()=>show(i,i>current?1:-1)));
window.addEventListener('hashchange',()=>{const i=matchHash();if(i>=0&&i!==current)show(i,i>current?1:-1);});
shell.addEventListener('keydown',e=>{if(e.key==='ArrowLeft'||e.key==='ArrowRight'){e.preventDefault();step(e.key==='ArrowRight'?1:-1);}});
stage.addEventListener('pointerdown',e=>{if(busy||!e.isPrimary||(e.pointerType==='mouse'&&e.button!==0))return;stopHint();gesture={id:e.pointerId,x:e.clientX,y:e.clientY,lastX:e.clientX,lastT:performance.now(),velocity:0,dx:0,horizontal:false,neighbor:null};});
stage.addEventListener('pointermove',e=>{if(!gesture||gesture.id!==e.pointerId)return;const g=gesture,dx=e.clientX-g.x,dy=e.clientY-g.y;
if(!g.horizontal){if(Math.abs(dy)>9&&Math.abs(dy)>Math.abs(dx)){gesture=null;armHint();return;}if(Math.abs(dx)<6||Math.abs(dx)<Math.abs(dy)*1.12)return;g.horizontal=true;stage.setPointerCapture(e.pointerId);cards[current].classList.add('dragging');}
const now=performance.now(),dt=Math.max(1,now-g.lastT),speed=(e.clientX-g.lastX)/dt;g.velocity=g.velocity*.55+speed*.45;g.lastX=e.clientX;g.lastT=now;g.dx=Math.max(-travel(),Math.min(travel(),dx));
const sign=g.dx<0?1:-1,neighbor=wrap(current+sign);
if(g.neighbor!==null&&g.neighbor!==neighbor)reset(cards[g.neighbor]);g.neighbor=neighbor;
translate(cards[current],g.dx);prepareNeighbor(neighbor,g.dx+sign*travel());
});
function cancelDrag(g){const before=cards[current],neighbor=g.neighbor===null?null:cards[g.neighbor];if(reduced.matches){cards.forEach(reset);armHint();return;}busy=true;before.classList.remove('dragging');before.classList.add('moving');if(neighbor){neighbor.classList.remove('drag-neighbor');neighbor.classList.add('moving');}requestAnimationFrame(()=>{translate(before,0);if(neighbor)translate(neighbor,(g.dx<0?1:-1)*travel());});setTimeout(()=>{reset(before);if(neighbor)reset(neighbor);busy=false;armHint();},350);}
function end(e,cancel){if(!gesture||gesture.id!==e.pointerId)return;const g=gesture;gesture=null;if(!g.horizontal){armHint();return;}const distance=travel(),dx=g.dx,threshold=Math.min(105,distance*.18),recent=performance.now()-g.lastT<130;const flick=recent&&Math.abs(dx)>24&&Math.abs(g.velocity)>.42&&Math.sign(dx)===Math.sign(g.velocity);
suppressUntil=Date.now()+420;if(!cancel&&(Math.abs(dx)>=threshold||flick)){const dir=dx<0?1:-1;settle(current+dir,dir,dx);}else cancelDrag(g);}
stage.addEventListener('pointerup',e=>end(e,false));stage.addEventListener('pointercancel',e=>end(e,true));stage.addEventListener('lostpointercapture',e=>end(e,true));stage.addEventListener('pointerleave',e=>{if(gesture&&!gesture.horizontal)end(e,true);});
stage.addEventListener('click',e=>{if(Date.now()<suppressUntil){e.preventDefault();e.stopPropagation();}},true);stage.addEventListener('dragstart',e=>e.preventDefault());
document.addEventListener('visibilitychange',()=>{if(document.hidden)stopHint();else armHint()});
if('IntersectionObserver' in window)new IntersectionObserver(entries=>{visible=entries[0].isIntersecting&&entries[0].intersectionRatio>=.4;if(visible)armHint();else stopHint();},{threshold:[0,.4]}).observe(stage);
armHint();
})();