const fs=require('fs'),vm=require('vm'),assert=require('assert');let errorHandler;
const ctx={document:{addEventListener:(type,fn)=>{if(type==='error')errorHandler=fn;}},pcIcon:()=>'<svg></svg>'};vm.createContext(ctx);vm.runInContext(fs.readFileSync('src/main/resources/static/js/catalog-ui.js','utf8'),ctx);
assert.equal(ctx.pcImageUrl('javascript:alert(1)'),'');assert.equal(ctx.pcImageUrl('//evil.test/a.png'),'');assert.equal(ctx.pcImageUrl('cpu.jpg'),'/images/cpu.jpg');
const p={name:'CPU <script>',thumbnail:'https://shop.test/a.jpg',specs:{Socket:'AM4','CPU hỗ trợ':'A;B','Thông số giả lập 1':'DEMO: CPU hỗ trợ'}};
assert(ctx.pcProductImage(p,'microchip').includes('CPU &lt;script&gt;'));
p.specs['Phiên bản BIOS demo']='DEMO-UPDATED-2026';
assert(!/demo|giả lập/i.test(ctx.pcSpecs(p)));assert(ctx.pcSpecs(p).includes('CPU hỗ trợ'));assert(ctx.pcSpecs(p).includes('A;B'));assert(!ctx.pcSpecs(p).includes('<dt>Thông số giả lập'));
const img={hidden:false,hasAttribute:n=>n==='data-product-image'};errorHandler({target:img});assert(img.hidden);
assert(!ctx.pcProductImage({name:'Missing'},'cpu').includes('<img'));console.log('PASS catalog UI: safe URLs, escaping, image fallback, internal metadata hidden, compatibility specs retained.');
