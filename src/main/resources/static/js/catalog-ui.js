/* Shared catalog presentation. API values are escaped; no inline event handlers. */
'use strict';
function pcEscape(value){return String(value??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));}
function pcImageUrl(value){
 const url=String(value||'').trim();
 if(/^https?:\/\/[^\s]+$/i.test(url)||/^\/(?!\/)[^\s]*$/.test(url))return url;
 if(/^[\w.-]+\.(?:png|jpe?g|webp|gif)$/i.test(url))return '/images/'+url;
 return '';
}
function pcProductImage(product,icon){
 const src=pcImageUrl(product?.thumbnail);
 return `<span class="catalog-image">${pcIcon(icon)}${src?`<img src="${pcEscape(src)}" alt="${pcEscape(product.name)}" loading="lazy" decoding="async" referrerpolicy="no-referrer" data-product-image>`:''}</span>`;
}
document.addEventListener?.('error',event=>{if(event.target?.hasAttribute?.('data-product-image'))event.target.hidden=true;},true);
function pcSpecs(product){
 const entries=Object.entries(product.specs||{}).filter(([k])=>!k.startsWith('Thông số giả lập')&&!k.toLocaleLowerCase('vi').includes('demo'));
 const priority=['Socket','Chuẩn RAM','Dung lượng mỗi bộ','Giao tiếp','Form factor','Công suất','Chiều dài','Kích thước radiator'];
 const featured=entries.filter(([k])=>priority.includes(k));
 const short=(featured.length?featured:entries).slice(0,3);
 if(!entries.length)return '<p>Thông số đang cập nhật.</p>';
 return `<div class="spec-chips">${short.map(([k,v])=>`<span>${pcEscape(k)}: ${pcEscape(v)}</span>`).join('')}</div><details class="product-specs"><summary>Xem ${entries.length} thông số</summary><dl>${entries.map(([k,v])=>`<div><dt>${pcEscape(k)}</dt><dd>${pcEscape(v)}</dd></div>`).join('')}</dl></details>`;
}
