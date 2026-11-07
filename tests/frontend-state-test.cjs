const fs=require('fs'),vm=require('vm'),assert=require('assert');
const nodes=new Map();function el(id){if(!nodes.has(id))nodes.set(id,{id,innerHTML:'',textContent:'',value:'',checked:true,disabled:false,dataset:{api:'/api/build-pc'},style:{},addEventListener(){},focus(){},showModal(){},close(){}});return nodes.get(id);}
const data=[{id:1,categoryId:7,name:'CPU test',sku:'CPU',price:100,stock:2,specs:{Socket:'LGA 1700'}},{id:2,categoryId:8,name:'Main test',sku:'MAIN',price:200,stock:2,specs:{Socket:'AM5'}},{id:3,categoryId:10,name:'RAM test',sku:'RAM',price:50,stock:5,specs:{}}];
data.push({id:4,categoryId:18,name:'Monitor',sku:'SCREEN',price:500,stock:5,thumbnail:'https://example.com/screen.png',specs:{}});
let candidateCalls=0;
let stored,delay=false,pending=[],candidateResponse=[];
const context={console,Intl,URL,URLSearchParams,setTimeout,clearTimeout,confirm:()=>true,localStorage:{getItem:()=>null,setItem:(k,v)=>stored=v},document:{getElementById:el,createElement:()=>({click(){}})},window:{location:{search:''}},fetch:async(url,options)=>{
 if(url.endsWith('/products'))return {ok:true,json:async()=>data};
 if(url.includes('/candidates')){candidateCalls++;return {ok:true,json:async()=>candidateResponse};}
 const items=JSON.parse(options.body).items,q={lines:items,total:items.reduce((s,i)=>s+data.find(p=>p.id===i.productId).price*i.quantity,0),checks:[],hasErrors:false};
 if(delay)return new Promise(resolve=>pending.push(()=>resolve({ok:true,json:async()=>q})));
 return {ok:true,json:async()=>q};
}};
vm.createContext(context);vm.runInContext(fs.readFileSync('src/main/resources/static/js/icons.js','utf8'),context);context.pcIcon=context.window.pcIcon;
vm.runInContext(fs.readFileSync('src/main/resources/static/js/catalog-ui.js','utf8'),context);
vm.runInContext(fs.readFileSync('src/main/resources/static/js/build-pc.js','utf8'),context);
const settle=()=>new Promise(r=>setImmediate(r));
(async()=>{await settle();vm.runInContext("selected()[7]={id:1,quantity:1};selected()[8]={id:2,quantity:1};render();",context);await settle();assert(el('total').textContent.includes('300'));
 candidateResponse=[{productId:2,incompatible:true,issues:[{level:'error',message:'Socket khác'}]}];await vm.runInContext('loadCandidates()',context);assert(vm.runInContext('blocked(catalog[1])',context));
 vm.runInContext('active=1;render()',context);await settle();assert.equal(vm.runInContext('Object.keys(selected()).length',context),0);
 vm.runInContext('active=0;delete selected()[7];save();render()',context);await settle();assert(el('total').textContent.includes('200'));assert.equal(JSON.parse(stored)[0].items[8].id,2);
 assert.equal(vm.runInContext(`esc('<img onerror="x">')`,context),'&lt;img onerror=&quot;x&quot;&gt;');
 assert.equal(vm.runInContext('groups.length',context),19);
 const calls=candidateCalls;await vm.runInContext('category=18;loadCandidates()',context);assert.equal(candidateCalls,calls,'Accessories must not call candidate compatibility API');assert(el('compatible').disabled);
 assert(el('results').innerHTML.includes('Monitor'));
 vm.runInContext('selected()[18]={id:4,sku:"SCREEN",quantity:2};render()',context);await settle();assert(el('total').textContent.includes('1.200'));assert(el('slots').innerHTML.includes('data-qty="18"'));assert(el('count').textContent.includes('1/9 bổ sung'));
 assert(!/giả lập|demo-note|demo-badge/.test(el('slots').innerHTML+el('checks').innerHTML));
 await vm.runInContext('category=8;loadCandidates()',context);assert(!el('compatible').disabled);
 delay=true;vm.runInContext('active=0;render();active=1;render()',context);assert.equal(pending.length,2);pending[1]();await settle();pending[0]();await settle();assert.equal(vm.runInContext('quote.total',context),0,'old quote must not overwrite active tab');
 assert(!fs.readFileSync('src/main/resources/templates/web/build-pc.html','utf8').includes('id="print"'));
 console.log('PASS frontend: candidate API, totals/removal, independent tabs, storage, escaping, stale-response guard, Excel-only UI');
})().catch(e=>{console.error(e);process.exitCode=1;});
