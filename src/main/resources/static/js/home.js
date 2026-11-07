'use strict';
(() => {
 const $=id=>document.getElementById(id), root=$('home'), showcase=$('showcase');
 const slides=[...showcase.querySelectorAll('[data-slide]')],dots=[...showcase.querySelectorAll('[data-dot]')];
 const reduced=window.matchMedia('(prefers-reduced-motion: reduce)');
 let index=0,userPaused=reduced.matches,hovering=false,focused=false,timer=null,startX=null;
 function schedule(){clearInterval(timer);timer=null;if(!userPaused&&!hovering&&!focused&&!document.hidden)timer=setInterval(()=>show(index+1,false),6500);}
 function show(n,announce=true){index=(n+slides.length)%slides.length;slides.forEach((s,i)=>{s.hidden=i!==index;s.classList.toggle('active',i===index);});dots.forEach((d,i)=>{d.classList.toggle('active',i===index);d.setAttribute('aria-pressed',String(i===index));});$('slide-counter').textContent=`0${index+1} / 03`;if(announce)$('slide-status').textContent=slides[index].getAttribute('aria-label');schedule();}
 function pauseLabel(){$('carousel-pause').textContent=userPaused?'Phát':'Dừng';$('carousel-pause').setAttribute('aria-label',userPaused?'Bật tự chuyển slide':'Dừng tự chuyển slide');}
 $('carousel-next').onclick=()=>show(index+1);$('carousel-prev').onclick=()=>show(index-1);
 dots.forEach(d=>d.onclick=()=>show(Number(d.dataset.dot)));
 $('carousel-pause').onclick=()=>{userPaused=!userPaused;pauseLabel();schedule();};
 showcase.addEventListener('pointerenter',()=>{hovering=true;schedule();});showcase.addEventListener('pointerleave',()=>{hovering=false;schedule();});
 showcase.addEventListener('focusin',()=>{focused=true;schedule();});showcase.addEventListener('focusout',e=>{if(!showcase.contains(e.relatedTarget)){focused=false;schedule();}});
 showcase.addEventListener('keydown',e=>{if(e.key==='ArrowRight'){e.preventDefault();show(index+1);}if(e.key==='ArrowLeft'){e.preventDefault();show(index-1);}});
 showcase.addEventListener('pointerdown',e=>{if(e.pointerType==='touch')startX=e.clientX;});showcase.addEventListener('pointerup',e=>{if(startX!==null&&Math.abs(e.clientX-startX)>55)show(index+(e.clientX<startX?1:-1));startX=null;});
 document.addEventListener('visibilitychange',schedule);reduced.addEventListener('change',e=>{if(e.matches)userPaused=true;pauseLabel();schedule();});pauseLabel();schedule();
 const groups=[[7,'CPU','microchip'],[8,'Mainboard','server'],[10,'RAM','memory'],[9,'VGA','display'],[11,'SSD','hard-drive'],[13,'Nguồn','plug'],[14,'Case','computer'],[15,'Tản nhiệt','fan']];
 const escape=s=>String(s??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
 $('home-categories').innerHTML=groups.map(([id,name,icon])=>`<a class="category-tile" href="${root.dataset.products}?categoryId=${id}">${pcIcon(icon)}<b>${name}</b></a>`).join('');
 const rail=$('home-products');$('rail-prev').onclick=()=>rail.scrollBy({left:-rail.clientWidth*.8,behavior:reduced.matches?'instant':'smooth'});$('rail-next').onclick=()=>rail.scrollBy({left:rail.clientWidth*.8,behavior:reduced.matches?'instant':'smooth'});
 async function load(){
  try{const response=await fetch(root.dataset.api+'/products');if(!response.ok)throw new Error('Không tải được danh sách sản phẩm.');const data=await response.json();const products=data.filter(p=>p.stock>0).slice(0,12);
   // Interleave categories instead of filling the entire rail with CPUs.
   const diversified=[];for(const [id]of groups){const p=data.find(p=>p.categoryId===id&&p.stock>0);if(p)diversified.push(p);}for(const p of products)if(diversified.length<12&&!diversified.some(x=>x.id===p.id))diversified.push(p);
   if(!diversified.length){rail.innerHTML='<p class="catalog-state">Chưa có linh kiện còn hàng. Bạn có thể mở Build PC để khám phá danh mục.</p>';return;}
   rail.innerHTML=diversified.map(p=>{const group=groups.find(g=>g[0]===p.categoryId)||[p.categoryId,'Linh kiện','computer'];return `<article class="home-product"><a class="home-product-art" aria-label="Xem ${escape(p.name)}" href="${root.dataset.products}/${p.id}"><small>${escape(group[1].toUpperCase())}</small>${pcProductImage(p,group[2])}</a><div class="home-product-info"><p>${escape(p.sku)}</p><h3>${escape(p.name)}</h3><p>Còn ${p.stock} sản phẩm</p><strong>${new Intl.NumberFormat('vi-VN',{style:'currency',currency:'VND'}).format(p.price)}</strong><a href="${root.dataset.products}/${p.id}">Xem chi tiết ↗</a></div></article>`;}).join('');
  }catch(e){rail.innerHTML='<div class="catalog-state">Chưa kết nối được danh sách sản phẩm. <button id="catalog-retry" type="button">Thử lại</button></div>';$('catalog-retry').onclick=load;}
 }
 load();
})();
