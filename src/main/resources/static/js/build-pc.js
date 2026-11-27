/* Build PC: only IDs/quantities are submitted; the server owns prices and validation. */
'use strict';
const groups = [[7,'CPU','Bộ vi xử lý','microchip'],[8,'Mainboard','Bo mạch chủ','server'],[10,'RAM','Bộ nhớ trong','memory'],[9,'VGA','Card đồ họa','display'],[11,'SSD','Ổ cứng thể rắn','hard-drive'],[12,'HDD','Ổ cứng lưu trữ','hard-drive'],[13,'Nguồn','Bộ nguồn máy tính','plug'],[14,'Case','Vỏ máy tính','computer'],[15,'Tản nhiệt khí','Làm mát CPU','fan'],[16,'Tản nhiệt AIO','Làm mát bằng chất lỏng','water'],[17,'Quạt case','Thông gió thùng máy','fan'],[18,'Màn hình','Hiển thị','display'],[19,'Bàn phím','Nhập liệu','keyboard'],[20,'Chuột','Điều khiển','mouse'],[21,'Loa','Âm thanh','speaker'],[22,'Tai nghe','Âm thanh cá nhân','headphones'],[23,'Webcam','Gọi video','camera'],[24,'Microphone','Thu âm','microphone'],[25,'Giá treo màn hình','Góc làm việc','monitor-arm']];
const isCore=cat=>cat>=7&&cat<=16, allowsQuantity=cat=>[10,11,12].includes(cat)||cat>=17;
const $ = id => document.getElementById(id), money = n => new Intl.NumberFormat('vi-VN',{style:'currency',currency:'VND'}).format(n);
const esc = s => String(s ?? '').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const norm = s => String(s||'').replace(/\s+/g,'').toUpperCase();
const key='pcstore.buildpc.v3.catalog157', api=$('builder').dataset.api;
let builds=Array.from({length:5},()=>({items:{},budget:''})), active=0, catalog=[], category=7, page=1, quote=null, revision=0, pending=null, ready=false, candidateMap=new Map(), candidateVersion=0, candidateLoading=false, exporting=false;
try {const saved=JSON.parse(localStorage.getItem(key)); if(Array.isArray(saved)&&saved.length===5) builds=saved.map(b=>({items:b&&b.items&&typeof b.items==='object'?b.items:{},budget:Number(b?.budget)>0?Math.min(Number(b.budget),1e9):''}));}catch(e){notify('Không đọc được cấu hình cũ. Bạn có thể tạo cấu hình mới.');}
function notify(message){$('notice').innerHTML=message?`<div class="notice">${esc(message)}</div>`:'';}
function save(){try{localStorage.setItem(key,JSON.stringify(builds));}catch(e){notify('Trình duyệt không cho phép lưu. Cấu hình chỉ được giữ trong phiên này.');}}
function selected(){return builds[active].items;}
function product(id){return catalog.find(p=>p.id===Number(id));}
function get(cat){return product(selected()[cat]?.id);}
function payload(){return {items:Object.values(selected()).map(i=>({productId:Number(i.id),quantity:Number(i.quantity)}))};}
function postHeaders(){const d=$('builder').dataset;return {'Content-Type':'application/json',...(d.csrfHeader?{[d.csrfHeader]:d.csrf}:{})};}
async function request(path,body){let response;try{response=await fetch(api+path,{method:body?'POST':'GET',headers:body?postHeaders():{},body:body?JSON.stringify(body):undefined});}catch(e){throw new Error('Không kết nối được máy chủ. Hãy thử lại.');}if(!response.ok){let message='Máy chủ chưa xử lý được yêu cầu. Hãy thử lại.';try{message=(await response.json()).message||message;}catch(e){}throw new Error(message);}return response.json();}
function blocked(p){return candidateMap.get(p.id)?.incompatible===true;}
async function loadCandidates(){
 const v=++candidateVersion;candidateLoading=true;candidateMap=new Map();
 $('compatible').disabled=!isCore(category);
 if(!isCore(category)){candidateLoading=false;$('candidate-status').textContent='Sản phẩm bổ sung: không kiểm tra tương thích. Giá và số lượng vẫn được tính vào báo giá.';results();return;}
 $('candidate-status').textContent='Đang đối chiếu thông số với cấu hình…';results();
 try {const data=await request('/candidates?categoryId='+category,payload());if(v!==candidateVersion)return;
 candidateMap=new Map(data.map(c=>[c.productId,c]));$('candidate-status').textContent='Đã kiểm tra các xung đột mới. Mục thiếu thông số vẫn cần xác minh.';
 }catch(e){if(v!==candidateVersion)return;$('candidate-status').textContent=e.message+' Danh sách đang hiển thị chưa lọc tương thích.';}
 finally{if(v===candidateVersion){candidateLoading=false;results();}}
}
function renderChecks(q){
 const errors=q.checks.filter(c=>c.level==='error'),warnings=q.checks.filter(c=>c.level==='warning'),other=q.checks.filter(c=>!['error','warning'].includes(c.level));
 const labels={error:'Xung đột',warning:'Cần xác minh',success:'Tương thích'};
 const alertIcon='<svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 3 2 21h20L12 3Zm0 6v5m0 2v2"/></svg>';
 const check=c=>{
  const label=labels[c.level];
  const icon=c.level==='error'||c.level==='warning'?alertIcon:'';
  return `<div class="check ${esc(c.level)}">${label?`<strong class="check-label">${icon}${label}</strong>`:''}${esc(c.message)}</div>`;
 };
 if(!q.lines.length){$('checks').innerHTML='<div class="check empty-check">Chọn linh kiện để bắt đầu kiểm tra cấu hình của bạn.</div>';return;}
 $('checks').innerHTML=errors.map(check).join('')+`<div class="checks-summary">${errors.length} xung đột · ${warnings.length} mục cần xác minh</div>`+
 (warnings.length?`<details class="check-details" open><summary>Xem các mục cần xác minh (${warnings.length})</summary>${warnings.map(check).join('')}</details>`:'')+
 (other.length?`<details class="check-details" open><summary>Kết quả kiểm tra chi tiết (${other.length})</summary>${other.map(check).join('')}</details>`:'');
}
function render(){
 $('tabs').innerHTML=builds.map((_,i)=>`<button data-tab="${i}" class="${i===active?'active':''}" aria-pressed="${i===active}">Cấu hình ${i+1}</button>`).join('');
 $('config-name').textContent=`Cấu hình ${active+1}`;$('budget').value=builds[active].budget;
 $('slots').innerHTML=groups.map(([cat,title,desc,icon])=>{const p=get(cat),i=selected()[cat];return `${cat===7?'<div class="group-heading"><h3>10 nhóm linh kiện chính</h3><p>Kiểm tra tương thích theo cấu hình bạn chọn.</p></div>':cat===17?'<div class="group-heading extras"><h3>Phụ kiện & thiết bị bổ sung</h3><p>Tùy chọn thêm · Không kiểm tra tương thích.</p></div>':''}<article class="part${p?' part-selected':''}"><div class="part-icon">${p?pcProductImage(p,icon):pcIcon(icon)}</div><div><h3>${title} <span class="hint">/ ${desc}</span></h3>${p?`<span class="part-state">Đã chọn</span><div class="part-name">${esc(p.name)}</div><div class="part-price">${money(p.price*i.quantity)}</div>`:'<span class="part-state">Chưa chọn</span>'}</div><div class="part-actions">${p&&allowsQuantity(cat)?`<input class="qty" data-qty="${cat}" type="number" min="1" max="${Math.min(99,Math.max(1,p.stock))}" value="${i.quantity}" aria-label="Số lượng ${title}">`:''}<button class="secondary" data-pick="${cat}" aria-label="${p?'Đổi':'Chọn'} ${title}" ${!ready?'disabled':''}>${p?'Đổi linh kiện':'Chọn linh kiện'}</button>${p?`<button class="remove" data-remove="${cat}" aria-label="Xóa ${title}">Xóa</button>`:''}</div></article>`;}).join('');
 $('count').textContent=`${Object.keys(selected()).filter(c=>isCore(Number(c))).length}/10 chính · ${Object.keys(selected()).filter(c=>!isCore(Number(c))).length}/9 bổ sung`;
 const suggest=$('suggest-build');
 if(suggest)suggest.disabled=!ready||suggesting;
 totals();validate();
}
function totals(){const total=Object.values(selected()).reduce((s,i)=>s+(product(i.id)?.price||0)*i.quantity,0);$('total').textContent=money(total);const budget=Number(builds[active].budget);$('budget-info').textContent=budget?((total>budget?'Vượt ngân sách ':'Còn lại ')+money(Math.abs(budget-total))):'Nhập ngân sách để theo dõi chi phí.';$('budget-bar').style.width=budget?`${Math.min(100,total/budget*100)}%`:'0';$('budget-bar').style.background=total>budget&&budget?'#e5571a':'#02a4ef';}
async function validate(){const version=++revision;quote=null;$('add-build').disabled=true;$('excel').disabled=true;$('power').textContent='';if(!ready)return;$('check-state').textContent='Đang kiểm tra…';try{const q=await request('/quote',payload());if(version!==revision)return;quote=q;renderChecks(q);$('check-state').textContent=q.hasErrors?'Có xung đột':q.checks.some(c=>c.level==='warning')?'Cần kiểm tra':'Đã kiểm tra';$('power').textContent=q.recommendedWatts?`⚡ Nguồn khuyến nghị ≥ ${q.recommendedWatts} W`:'';$('total').textContent=money(q.total);$('excel').disabled=!q.lines.length||q.hasErrors||exporting;$('add-build').disabled=!q.lines.length||q.hasErrors||addingBuild;}catch(e){if(version!==revision)return;$('check-state').textContent='Chưa xác minh';$('checks').innerHTML=`<div class="check error">${esc(e.message)} <button class="quiet" id="retry">Thử lại</button></div>`;}}
function results(){let list=catalog.filter(p=>p.categoryId===category),query=$('search').value.trim().toLocaleLowerCase('vi'),limit=Number($('price-filter').value);list=list.filter(p=>(!query||(p.name+' '+p.sku).toLocaleLowerCase('vi').includes(query))&&(!limit||p.price<limit)&&(!isCore(category)||!$('compatible').checked||!blocked(p)));list.sort((a,b)=>$('sort').value==='asc'?a.price-b.price:$('sort').value==='desc'?b.price-a.price:a.name.localeCompare(b.name,'vi'));const pages=Math.max(1,Math.ceil(list.length/6));page=Math.min(page,pages);$('result-count').textContent=list.length+' sản phẩm';$('page').textContent=`Trang ${page} / ${pages}`;$('prev').disabled=page===1;$('next').disabled=page===pages;$('results').innerHTML=list.slice((page-1)*6,page*6).map(p=>`<article class="product"><div class="product-visual">${pcProductImage(p,groups.find(g=>g[0]===category)[3])}</div><div><h3>${esc(p.name)}</h3><p>${esc(p.sku)}</p>${pcSpecs(p)}<p class="stock">${p.stock>0?'Còn '+p.stock+' sản phẩm':'Hết hàng'}</p>${blocked(p)?`<p style="color:#ba422d">${esc(candidateMap.get(p.id).issues.map(i=>i.message).join(' '))}</p>`:''}</div><div class="product-buy"><div class="price">${money(p.price)}</div><button class="primary" data-select="${p.id}" ${p.stock<1||candidateLoading?'disabled':''}>+ Thêm vào bộ</button></div></article>`).join('')||'<div class="empty">Không tìm thấy linh kiện phù hợp.<br>Thử đổi từ khóa, mức giá hoặc bộ lọc tương thích.</div>';}
let suggesting=false;
const lastSuggestions=new Map();
const suggestionButton=$('suggest-build');
if(suggestionButton)suggestionButton.onclick=async()=>{
 const budget=Number($('budget').value);
 const status=$('suggest-status');
 if(!Number.isInteger(budget)||budget<1||budget>1e9){
   status.textContent='Nhập ngân sách từ 1 ₫ đến 1 tỷ đồng.';
   $('budget').focus();
   return;
 }
 const tab=active;
 const itemsBefore=JSON.stringify(selected());
 if(Object.keys(selected()).length&&lastSuggestions.get(tab)!==itemsBefore
    &&!confirm('Thay linh kiện trong cấu hình hiện tại bằng bộ được gợi ý?'))return;
 const query=new URLSearchParams({budget});
 for(const item of Object.values(selected()))query.append('previous',item.id);
 suggesting=true;
 suggestionButton.disabled=true;
 status.textContent='Đang tìm linh kiện còn hàng…';
 try{
   const recommendation=await request('/recommendation?'+query);
   const refreshed=await request('/products');
   if(tab!==active||Number(builds[tab].budget)!==budget||JSON.stringify(selected())!==itemsBefore){
     status.textContent='Cấu hình đã thay đổi. Bấm lại để tìm theo lựa chọn hiện tại.';
     return;
   }
   if(recommendation.lines.some(({product:p,quantity})=>!refreshed.some(current=>current.id===p.id&&current.stock>=quantity&&current.price===p.price))){
     throw new Error('Giá hoặc tồn kho vừa thay đổi. Vui lòng thử lại.');
   }
   catalog=refreshed;
   builds[tab].items=Object.fromEntries(recommendation.lines.map(({product:p,quantity})=>[p.categoryId,{id:p.id,sku:p.sku,quantity}]));
   lastSuggestions.set(tab,JSON.stringify(builds[tab].items));
   save();
   render();
   status.textContent='Đã chọn cấu hình với tổng giá '+money(recommendation.total)+'.';
 }catch(error){
   status.textContent=error.message;
 }finally{
   suggesting=false;
   suggestionButton.disabled=!ready;
 }
};
$('tabs').onclick=e=>{const b=e.target.closest('[data-tab]');if(!b)return;active=Number(b.dataset.tab);render();};
$('slots').onclick=e=>{const b=e.target.closest('[data-pick]'),r=e.target.closest('[data-remove]');if(b){category=Number(b.dataset.pick);page=1;$('search').value='';$('price-filter').value='0';$('picker-title').textContent='Chọn '+groups.find(g=>g[0]===category)[1];results();$('picker').showModal();$('search').focus();loadCandidates();}if(r&&confirm('Xóa linh kiện này khỏi cấu hình?')){delete selected()[r.dataset.remove];save();render();}};
$('slots').onchange=e=>{if(!e.target.dataset.qty)return;const cat=e.target.dataset.qty,n=Number(e.target.value),p=get(cat);if(!Number.isInteger(n)||n<1||n>Math.min(99,p.stock)){notify('Số lượng phải là số nguyên từ 1 đến tồn kho (tối đa 99).');render();return;}selected()[cat].quantity=n;save();render();};
$('results').onclick=e=>{const b=e.target.closest('[data-select]');if(!b)return;const p=product(b.dataset.select);selected()[category]={id:p.id,sku:p.sku,quantity:1};save();$('picker').close();render();};
$('close').onclick=()=>$('picker').close();$('picker').onclick=e=>{if(e.target===$('picker')){const r=$('picker').getBoundingClientRect();if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)$('picker').close();}};
for(const id of ['search','sort','price-filter','compatible'])$(id).addEventListener(id==='search'?'input':'change',()=>{page=1;results();});
$('prev').onclick=()=>{page--;results();};$('next').onclick=()=>{page++;results();};
$('reset').onclick=()=>{if(confirm('Xóa tất cả linh kiện trong cấu hình đang mở?')){builds[active]={items:{},budget:''};save();render();}};
$('budget').oninput=()=>{builds[active].budget=Math.max(0,Math.min(1e9,Number($('budget').value)||0));save();totals();};
$('checks').onclick=e=>{if(e.target.id==='retry')validate();};
async function exportQuote(){
 if(exporting)return;exporting=true;$('excel').disabled=true;const oldText=$('excel').textContent;$('excel').textContent='Đang tạo báo giá…';
 const snapshot=revision,body=payload(),config=active;
 try {
  const response=await fetch(api+'/export/excel',{method:'POST',headers:postHeaders(),body:JSON.stringify(body)});
  if(!response.ok){let message='Không xuất được báo giá. Hãy kiểm tra lại cấu hình.';try{message=(await response.json()).message||message;}catch(e){}throw new Error(message);}
  const blob=await response.blob();if(snapshot!==revision)throw new Error('Cấu hình vừa thay đổi. Vui lòng xuất lại để lấy báo giá mới nhất.');
  const url=URL.createObjectURL(blob),a=document.createElement('a');a.href=url;a.download=`Bao_gia_PC_cau_hinh_${config+1}.xlsx`;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);notify('Đã tạo báo giá Excel. Kiểm tra tệp trong thư mục tải xuống.');
 }catch(e){notify(e.message||'Không kết nối được máy chủ. Vui lòng thử lại.');}
 finally{exporting=false;$('excel').textContent=oldText;$('excel').disabled=!quote||!quote.lines.length||quote.hasErrors;}
}
let addingBuild=false;
$('add-build').onclick=async()=>{
 if(addingBuild||!quote?.lines.length||quote.hasErrors)return;
 addingBuild=true;$('add-build').disabled=true;
 try{
  const cart=$('builder').dataset.cart;
  const resp=await fetch(cart+'/builds?number='+(active+1),{method:'POST',headers:postHeaders(),body:JSON.stringify(payload())});
  if(!resp.ok){const err=await resp.json().catch(()=>({}));throw new Error(err.message||'Không thể thêm cấu hình vào giỏ hàng.');}
  window.location.assign(cart);
 }catch(e){notify(e.message);addingBuild=false;$('add-build').disabled=!quote?.lines.length||quote.hasErrors;}
};
$('excel').onclick=exportQuote;
async function load(){try{catalog=await request('/products');ready=true;let removed=false;for(const b of builds){for(const [cat,i]of Object.entries(b.items)){const p=product(i?.id);if(!p||(i.sku&&i.sku!==p.sku)||String(p.categoryId)!==cat||!Number.isInteger(i.quantity)||i.quantity<1||i.quantity>99){delete b.items[cat];removed=true;}}}if(removed)notify('Một số lựa chọn đã lưu không còn hợp lệ và đã được bỏ khỏi cấu hình.');save();render();
 const params=new URLSearchParams(window.location.search),initial=Number(params.get('category'));
 if(groups.some(g=>g[0]===initial)||params.get('q')){
  const query=(params.get('q')||'').toLocaleLowerCase('vi');
  const match=catalog.find(p=>(p.name+' '+p.sku).toLocaleLowerCase('vi').includes(query));
  category=groups.some(g=>g[0]===initial)?initial:(match?.categoryId||7);page=1;$('search').value=params.get('q')||'';
  $('picker-title').textContent='Chọn '+groups.find(g=>g[0]===category)[1];$('picker').showModal();loadCandidates();
 }
 }catch(e){notify(e.message);$('checks').innerHTML='<button class="secondary" id="reload">Tải lại danh sách</button>';$('reload').onclick=load;}}
render();load();
