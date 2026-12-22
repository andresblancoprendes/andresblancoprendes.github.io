(()=>{
const ids=['acb-widget','liga-u-widget','gasolina','foco'];
const api='https://pxbfbiczhaonyyfignct.supabase.co/functions/v1/blanco-lab';
const page=location.pathname.split('/').pop().replace(/\.html$/,'')||'inicio';
const item=page==='index'?'inicio':page;
const preference='blanco-estadisticas-v1';
let consent=false;try{consent=localStorage.getItem(preference)==='yes'}catch{}
let preview=false,seenPage=false,lastCard='';
function event(kind,item){if(!consent||preview)return;const body=JSON.stringify({action:'event',kind,item});if(!navigator.sendBeacon?.(api,new Blob([body],{type:'text/plain'})))fetch(api,{method:'POST',body,headers:{'Content-Type':'text/plain'},keepalive:true}).catch(()=>{});}
function card(id){if(consent&&id&&lastCard!==id){lastCard=id;event('card',id)}}
function trackPage(){if(consent&&!seenPage){seenPage=true;event('page',item);card(document.querySelector('.swipe-card.active')?.id)}}
window.addEventListener('bl-card',e=>card(e.detail));
function setupConsent(){
 if(preview)return;
 const foot=document.querySelector('footer');if(!foot)return;
 const change=document.createElement('button');change.className='bl-preferences';change.textContent='Preferencias de estadísticas';foot.append(change);
 const panel=document.createElement('section');panel.className='bl-consent';panel.hidden=true;panel.setAttribute('aria-label','Preferencias de estadísticas');
 panel.innerHTML='<div><strong>Estadísticas opcionales</strong><p>¿Nos permites medir las visitas y los clics de descarga de forma agregada? Sin publicidad ni perfiles. <a href="aviso-legal.html#privacidad">Privacidad</a>.</p></div><div class="bl-consent-actions"><button type="button" data-choice="no">Rechazar</button><button type="button" data-choice="yes">Aceptar</button></div>';
 document.body.append(panel);
 function choose(value){try{localStorage.setItem(preference,value)}catch{}consent=value==='yes';panel.hidden=true;if(consent)trackPage()}
 panel.querySelectorAll('button').forEach(b=>b.onclick=()=>choose(b.dataset.choice));change.onclick=()=>{panel.hidden=!panel.hidden;if(!panel.hidden)panel.querySelector('button').focus()};
 try{panel.hidden=localStorage.getItem(preference)!==null}catch{panel.hidden=false}trackPage();
 document.addEventListener('click',e=>{const a=e.target.closest('a.download,a.quick-download');if(!a||e.defaultPrevented||!a.href.match(/\.apk(?:$|[?#])/i))return;const id=a.closest('.swipe-card')?.id||a.closest('.quick-row')?.dataset.app||item;if(ids.includes(id))event('download',id)});
}
function apply(c,counts){
 if(!c||!Array.isArray(c.order))return;
 for(const el of document.querySelectorAll('[data-bl-text]')){const val=c.texts?.[el.dataset.blText];if(typeof val==='string')el.textContent=val}
 const names=Object.fromEntries(ids.map(id=>[id,c.texts?.['inicio.name-'+id]]));
 const stage=document.querySelector('#carousel-stage'),list=document.querySelector('.quick-list'),dots=document.querySelector('.carousel-dots');
 function image(el,id){const src=c.apps?.[id]?.image;if(!src)return;const visual=el.querySelector('.visual');if(!visual)return;const im=document.createElement('img');im.className='bl-cover';im.src=src;im.alt='Vista previa de '+(names[id]||id);im.onerror=()=>im.remove();visual.append(im);}
 function count(el,id){if(!c.apps?.[id]?.showCount||counts[id]===undefined)return;const info=el.querySelector('.release-info');if(!info)return;const n=document.createElement('p');n.className='bl-count';n.textContent=Number(counts[id]).toLocaleString('es-ES')+' clics de descarga';info.after(n);}
 for(const id of c.order){const a=c.apps?.[id]||{};const nav=document.querySelector('.menu-list a[href="'+id+'.html"]'),card=stage?.querySelector('#'+id),row=list?.querySelector('[data-app="'+id+'"]'),dot=dots?.querySelector('[data-index="'+ids.indexOf(id)+'"]');
 if(a.visible===false){nav?.remove();card?.remove();row?.remove();dot?.remove();continue;}
 if(nav){if(names[id])nav.textContent=names[id];nav.parentElement.insertBefore(nav,nav.parentElement.querySelector('a[href="./#buzon"]'))}
 if(card){stage.append(card);if(row)list.append(row);if(dot){dots.append(dot);if(names[id])dot.setAttribute('aria-label','Mostrar '+names[id]);}image(card,id);count(card,id);}
 }
 if(ids.includes(item)){
 if(c.apps?.[item]?.visible===false){const main=document.querySelector('main');main.replaceChildren();const h=document.createElement('h1');h.textContent='Aplicación no disponible';const link=document.createElement('a');link.href='./';link.textContent='Volver a las aplicaciones';main.append(h,link);}
 else{const main=document.querySelector('main');image(main,item);count(main,item);}
 }
}
window.blReady=(async()=>{
 try{if(new URLSearchParams(location.search).get('preview')==='1'){const draft=sessionStorage.getItem('blanco-preview');if(draft){preview=true;apply(JSON.parse(draft),{});const tag=document.createElement('div');tag.className='bl-preview';tag.textContent='Vista previa · cambios sin publicar';document.body.prepend(tag);return;}}
 const res=await fetch(api,{method:'POST',headers:{'Content-Type':'text/plain'},body:JSON.stringify({action:'public'}),signal:AbortSignal.timeout(3500)});if(res.ok){const d=await res.json();apply(d.config,d.counts||{});}
 }catch{}finally{setupConsent()}
})();
})();
