// node tests/subscriptions.js [width]  — يتطلب playwright + chromium
const {chromium}=require('playwright');const F='file://'+require('path').join(__dirname,'../subscriptions/index.html');
let bad=0;const ok=(n,c,x)=>{if(!c)bad++;console.log(c?'ok  ':'FAIL',n,c?'':x)};
(async()=>{const b=await chromium.launch();
for(const w of process.argv[2]?[+process.argv[2]]:[1200,390]){const c=await b.newContext({viewport:{width:w,height:900},deviceScaleFactor:w==390?2:1});const p=await c.newPage();p.setDefaultTimeout(4000);const er=[];p.on('pageerror',e=>er.push(e.message));
await p.route(/^https/,r=>r.abort());
await p.goto(F);const T=s=>p.textContent(s);
ok('no fake history before use',await p.evaluate(()=>!localStorage.getItem('subs-dash-v2')));
// بيانات وهمية، بلا الحقول الجديدة split/util لبعض الخدمات (بيانات إصدار أقدم)
await p.evaluate(()=>{const mk=(key,name,price,renew,x)=>({key,cat:'',name,price,hours:0,off:false,months:Array(12).fill(true),note:'',renew,...x});
 const base=[['netflix','Netflix',39,12,false],['appletv','Apple TV',25,6,true],['prime','Amazon Prime',16,10,false],['shahid','شاهد',30,8,true],['stremio','Stremio',0,5,false]].map(([k,n,pr,hours,off])=>mk(k,n,pr,0,{cat:k,hours,off}));
 const d=new Date();d.setDate(d.getDate()+70);const from=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
 localStorage['subs-dash-v2']=JSON.stringify({touched:true,svcs:base.concat([mk('tv1','Sample TV',10,2),mk('fam','Sample Family',20,15),mk('trial1','Sample Trial',50,27,{util:true,from}),mk('store','Sample Storage',30,0,{util:true})])})});
await p.reload();
ok('old data loads, trial excluded',(await T('#s-pay'))==='115.00',await T('#s-pay'));
await p.click('[data-p=calc]');
ok('nearest is not the trial',(await T('#insight')).includes('Sample Trial')===false&&(await T('#insight')).includes('Sample'),await T('#insight'));
await p.fill('#cs-fam','4');
ok('split price',(await T('#pr-fam')).startsWith('5 '),await T('#pr-fam'));
ok('split note',(await T('#sub-fam')).includes('مقسومة على 4'));
ok('split total',(await T('#s-pay'))==='100.00',await T('#s-pay'));
ok('receipt full price kept',(await p.inputValue('#hp-fam'))==='20.00');
await p.fill('#cs-fam','');ok('empty split = 1',(await T('#s-pay'))==='115.00');
await p.fill('#cs-fam','0');await p.locator('#cs-fam').blur();ok('zero split = 1',(await p.inputValue('#cs-fam'))==='1');
await p.fill('#cs-fam','4');
ok('no store hours/bars',await p.locator('#ch-store,#f-trial1').count()===0);
const plan=await T('#wk')+await T('#mo')+await T('#picks');
ok('plan excludes utils & cancelled',!/Sample Storage|Sample Trial|Apple TV/.test(plan)&&/Netflix/.test(plan));
await p.click('#chk-netflix');ok('plan follows cancel',!/Netflix/.test(await T('#mo')));
await p.click('#ctabs [data-t=crot]');await p.click('#c-p-one');
ok('store stays 12 months',(await T('#mc-store')).startsWith('12'));ok('netflix rotated',!(await T('#mc-netflix')).startsWith('12'));
await p.click('#ctabs [data-t=cbill]');
await p.click('#add-toggle');await p.click('#bk-copy');const t=await p.inputValue('#bk-text');
const evil=JSON.parse(t);evil.svcs[0].key='x"><img src=x onerror=window.__x=1>';await p.fill('#bk-text',JSON.stringify(evil));await p.click('#bk-load');
ok('bad key rejected',(await T('#addnote')).includes('غير صالح'));
const e2=JSON.parse(t);e2.hist={'<img src=x onerror=window.__x=1>':1,'2026-11':150};await p.fill('#bk-text',JSON.stringify(e2));await p.click('#bk-load');
ok('hist cleaned',!(await p.evaluate(()=>window.__x))&&await p.locator('.hbar').count()===2);
await p.reload();await p.click('[data-p=calc]');ok('split persists',(await p.inputValue('#cs-fam'))==='4');
// savings bank
await p.evaluate(()=>{const o=JSON.parse(localStorage['subs-dash-v2']);o.svcs.find(s=>s.key==='netflix').offAt=Date.now()-30.4*864e5;localStorage['subs-dash-v2']=JSON.stringify(o)});await p.reload();
ok('saved a month',(await T('#insight')).includes('39 ر.س'),await T('#insight'));
await p.click('[data-p=calc]');await p.click('#chk-netflix');ok('saving kept after resubscribe',(await T('#insight')).includes('39 ر.س'));
const L=await p.locator('#renewals a').evaluateAll(a=>a.map(x=>decodeURIComponent(x.href)));
const t0=new Date();const d0=t0.getFullYear()*1e4+(t0.getMonth()+1)*100+t0.getDate();
ok('reminders never past',L.length===3&&L.every(h=>+h.match(/dates=(\d+)/)[1]>=d0&&+h.match(/BYMONTHDAY=(\d+)/)[1]<=28),L);
for(const k of ['home','calc','guide','plan']){await p.click(`[data-p=${k}]`);ok('no overflow '+k,await p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth))}
// remove all persists
await p.evaluate(()=>{const o=JSON.parse(localStorage['subs-dash-v2']);o.svcs=[];localStorage['subs-dash-v2']=JSON.stringify(o)});await p.reload();
ok('empty list stays empty',await p.locator('#items li').count()===0);
ok('no errors',!er.length,er);await c.close()}
await b.close();console.log('failed',bad);process.exit(bad?1:0)})()
