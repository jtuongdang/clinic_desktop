// node gfx.cjs h|v : bản của ../phim/gfx.cjs, thêm tên phần trên tiêu đề và thẻ đầu mỗi phần
const fs=require('node:fs'),path=require('node:path'),work=process.env.DEMO_WORK;
const {chromium,face:phong}=require('../phim/trinh-duyet.cjs'),B=require('./brand.cjs');
const F=process.argv[2],L=require('../phim/layout.cjs')[F],V=F==='v',{W,H,win,cap}=L;
const face=phong();
const voice=JSON.parse(fs.readFileSync(path.join(work,'voice.json'))),script=require('./loi.json'),phan=require('./phan.json');
const tenPhan=id=>(phan.find(p=>p.canh.includes(id))||{}).ten||'Bắt đầu';
const leaf=B.logo;
const base=`<!doctype html><meta charset=utf8><style>${face}*{box-sizing:border-box;margin:0}html,body{width:${W}px;height:${H}px;overflow:hidden;font-family:Inter;color:#fff}
.bg{position:absolute;inset:0;background:radial-gradient(${V?'900px 700px':'1100px 620px'} at 12% 8%,${B.c1} 0,transparent 70%),radial-gradient(${V?'900px 800px':'1000px 640px'} at 92% 96%,${B.c2} 0,transparent 70%),${B.bg}}
.chip{position:absolute;display:flex;align-items:center;gap:10px;font-weight:650;font-size:${V?30:25}px;left:${V?40:192}px;top:${V?96:24}px}.chip svg{width:${V?38:32}px}`;
const chip=`<div class=chip>${leaf}${B.name}</div>`;
const steps=script.filter(s=>!['mo-dau','ket'].includes(s.id));
const frame=(s,i)=>base+`.hole{position:absolute;inset:0;-webkit-mask:linear-gradient(#000 0 0),url("data:image/svg+xml,${encodeURIComponent(`<svg xmlns='http://www.w3.org/2000/svg' width='${W}' height='${H}'><rect x='${win.x}' y='${win.y}' width='${win.w}' height='${win.h}' rx='14'/></svg>`)}");-webkit-mask-composite:xor}
.ring{position:absolute;left:${win.x-2}px;top:${win.y-2}px;width:${win.w+4}px;height:${win.h+4}px;border:2px solid ${B.acc}88;border-radius:16px}
.t{position:absolute;${V?'left:40px;right:40px;top:176px;font-size:72px;line-height:1.12':'right:192px;top:18px;font-size:32px'};font-weight:750;letter-spacing:-.025em;display:flex;${V?'flex-direction:column;gap:10px':'align-items:center;gap:16px'}}
.t i{font-style:normal;font-size:${V?30:24}px;letter-spacing:0;color:#ffd36b;font-weight:650}</style><div class="bg hole"></div><div class=ring></div>${chip}<div class=t><i>${tenPhan(s.id)}</i><span>${s.title}</span></div>`;
const at0=.12,G=.2,cue=id=>{let at=at0;return voice[id].map((l,i)=>{const c={i,at,d:l.d,file:l.file};at+=l.d+G;return c})};
const A=cue('mo-dau'),Z=cue('ket');
const P=(t,a,b,x,y,r,d,c='')=>`<div class="p ${c}" style="--x:${x}px;--y:${y}px;--r:${r}deg;--d:${d}s"><em>${t}</em><b>${a}</b><strong>${b}</strong></div>`;
const S1=A[1].at,S2=A[2].at,pw=V?420:430,ph=V?250:260,cx=W/2-pw/2,cy=(V?900:600)-ph/2;
const pos=V?[[-245,-250,-5],[245,-205,4],[-235,75,3],[240,125,-4]]:[[-660,-50,-5],[-220,10,3],[220,-50,-2],[660,15,5]];
const intro=base+`.h{position:absolute;left:${V?40:0}px;right:${V?40:0}px;top:${V?200:130}px;text-align:center;font-weight:780;font-size:${V?88:84}px;line-height:1.1;letter-spacing:-.035em;animation:out .35s ${S1-.1}s ease-in forwards}.h span{color:#ffd36b}
.h2{animation:up .3s ${S1}s ease-out both,out .3s ${S2-.1}s ease-in forwards}
.p{position:absolute;left:${cx}px;top:${cy}px;width:${pw}px;height:${ph}px;background:#fff;color:#16303f;border-radius:10px;padding:24px 26px;box-shadow:0 18px 40px #0007;display:flex;flex-direction:column;transform:translate(var(--x),var(--y)) rotate(var(--r));animation:in .4s var(--d) cubic-bezier(.2,.9,.3,1.2) both,go .55s ${S2}s cubic-bezier(.6,0,.3,1) forwards}
.p em{font-style:normal;font-size:${V?25:22}px;font-weight:650;color:#0d6b62;background:#dff3ec;border-radius:6px;padding:4px 10px;align-self:flex-start}.p b{font-size:${V?34:30}px;margin-top:14px}.p strong{margin-top:auto;font-size:${V?36:32}px;font-variant-numeric:tabular-nums}
.lost:after{content:"${B.stamp||''}";position:absolute;inset:-4px;display:grid;place-items:center;background:#fff0ede8;border:5px solid #d3452b;border-radius:12px;color:#d3452b;font-size:${V?72:62}px;font-weight:850;letter-spacing:.04em;animation:st .28s ${S1+.1}s cubic-bezier(.2,1.4,.4,1) both}
@keyframes in{from{opacity:0;transform:translate(var(--x),calc(var(--y) + 90px)) rotate(0deg)}}@keyframes go{to{opacity:0;transform:translate(0,0) scale(.25)}}@keyframes st{from{opacity:0;transform:scale(1.6)}}
@keyframes up{from{opacity:0;transform:translateY(30px)}}@keyframes out{to{opacity:0}}
.logo{position:absolute;inset:${V?700:340}px 0 auto;text-align:center;animation:pop .5s ${S2+.35}s cubic-bezier(.2,1.2,.4,1) both}.logo svg{width:${V?170:140}px}.logo h1{font-size:${V?112:124}px;letter-spacing:-.04em;line-height:1.1;margin:14px 0}.logo p{font-size:${V?40:40}px;color:#b9d2dc}
@keyframes pop{from{opacity:0;transform:scale(.8)}}</style><div class=bg></div>
<div class=h>${B.h1}</div><div class="h h2">${B.h2}</div>`+
B.papers(S1).map((p,i)=>P(p[0],p[1],p[2],...pos[i],p[3],p[4]||'')).join('')+
`<div class=logo>${leaf}<h1>${B.name}</h1><p>${B.sub(V)}</p></div>`;
const T=Z[1].at,oy=V?560:250;
const outro=base+`.l{position:absolute;left:${V?70:360}px;right:${V?50:360}px;font-size:${V?56:58}px;font-weight:700;letter-spacing:-.025em;display:flex;gap:26px;align-items:center;animation:up .4s var(--d) ease-out both,out .3s ${T-.1}s ease-in forwards}.l u{text-decoration:none;flex:none;width:${V?64:66}px;height:${V?64:66}px;border-radius:50%;background:${B.acc};color:${B.bg};display:grid;place-items:center;font-size:38px;font-weight:850}
.g{position:absolute;inset:${V?640:290}px 0 auto;text-align:center;animation:pop .5s ${T}s cubic-bezier(.2,1.2,.4,1) both}.g svg{width:${V?170:140}px}.g h1{font-size:${V?112:124}px;letter-spacing:-.04em;line-height:1.1;margin:14px 0}.g p{font-size:${V?46:46}px;color:#ffd36b;font-weight:650}
.z{position:absolute;left:0;right:0;top:${V?1030:640}px;display:flex;justify-content:center;animation:pop .45s ${T+.5}s cubic-bezier(.2,1.2,.4,1) both}.z div{display:flex;${V?'flex-direction:column;gap:2px;padding:20px 58px 24px':'gap:26px;padding:24px 48px'};align-items:center;background:${B.acc};color:${B.bg};border-radius:28px;white-space:nowrap;line-height:1.15}.z i{font-style:normal;font-weight:680;font-size:${V?40:42}px}.z b{font-weight:820;font-size:${V?92:72}px;letter-spacing:-.02em;font-variant-numeric:tabular-nums}
.n{position:absolute;left:0;right:0;top:${V?1330:850}px;text-align:center;font-size:${V?27:25}px;line-height:1.45;color:#b9d2dc}
@keyframes up{from{opacity:0;transform:translateY(30px)}}@keyframes out{to{opacity:0}}@keyframes pop{from{opacity:0;transform:scale(.85)}}</style><div class=bg></div>`+
B.points.map((t,i)=>`<div class=l style="top:${oy+i*(V?170:150)}px;--d:${.05+i*.5}s"><u>✓</u>${t}</div>`).join('')+
`<div class=g>${leaf}<h1>${B.name}</h1><p>${B.tag}</p></div>${B.lienHe?`<div class=z><div><i>Liên hệ Zalo</i><b>${B.lienHe}</b></div></div>`:''}<div class=n>${B.note(V)}</div>`;
// chia phụ đề thành cụm ngắn, ngắt ở dấu câu trước
function chunks(ws){
  const cl=[];let c=[];for(const w of ws){c.push(w);if(/[,.:?]$/.test(w.w)&&true){cl.push(c);c=[]}}if(c.length)cl.push(c);
  const len=a=>a.map(x=>x.w).join(' ').length,out=[];
  for(const a of cl){const n=Math.ceil(len(a)/cap.max);let rest=[...a];for(let k=n;k>0;k--){if(k===1){out.push(rest);break}const goal=len(rest)/k;const p=[];while(rest.length&&(len(p)<goal-2)&&len([...p,rest[0]])<=cap.max)p.push(rest.shift());out.push(p)}}
  const m=[];for(const a of out){const q=m.at(-1);if(q&&(a.length<2||q.length<2)&&len([...q,...a])<=cap.max)q.push(...a);else m.push(a)}return m;
}
(async()=>{
  const out=path.join(work,'gfx-'+F);fs.rmSync(out,{recursive:true,force:true});fs.mkdirSync(out,{recursive:true});
  const b=await chromium.launch({channel:'chrome',args:['--force-color-profile=srgb']}),p=await b.newPage({viewport:{width:W,height:H}});
  const show=async(name,html)=>{const f=path.join(out,name+'.html');fs.writeFileSync(f,html);await p.goto('file://'+f);await p.evaluate(()=>document.fonts.ready)};
  for(const [i,s] of steps.entries()){await show('frame',frame(s,i));await p.screenshot({path:path.join(out,'frame-'+s.id+'.png'),omitBackground:true})}
  const caps={};
  await show('cap',base+`body{background:none;height:${cap.h}px}#c{height:${cap.h}px;display:flex;align-items:center;justify-content:center;gap:0 .06em;font-size:${cap.size}px;font-weight:760;letter-spacing:-.015em;white-space:nowrap;text-shadow:0 3px 10px #0009}#c span{padding:.06em .14em;border-radius:.18em;color:#ffffff80}#c .d{color:#fff}#c .a{background:${B.acc};color:${B.bg};text-shadow:none}</style><div id=c></div>`);
  await p.screenshot({path:path.join(out,'empty.png'),omitBackground:true,clip:{x:0,y:0,width:W,height:cap.h}});
  let n=0;
  for(const s of script){caps[s.id]=[];for(const [i,l] of voice[s.id].entries()){const st=[];const cs=chunks(l.words);
    for(const c of cs)for(let k=0;k<c.length;k++){
      const w=await p.evaluate(([ws,k])=>{const e=document.getElementById('c');e.innerHTML='';ws.forEach((t,i)=>{const x=document.createElement('span');x.textContent=t;x.className=i<k?'d':i===k?'a':'';e.append(x)});return [...e.children].reduce((a,x)=>a+x.offsetWidth,0)},[c.map(x=>x.w),k]);
      if(w>W-60)throw Error('phụ đề rộng '+w+' '+c.map(x=>x.w).join(' '));
      const f=path.join(out,'cap'+n+++'.png');await p.screenshot({path:f,omitBackground:true,clip:{x:0,y:0,width:W,height:cap.h}});st.push({t:c[k].t,f});
    }caps[s.id].push(st)}}
  const cards={};
  for(const [id,html,q] of [['mo-dau',intro,A],['ket',outro,Z]]){
    const d=q.at(-1).at+q.at(-1).d+(id==='ket'?1.9:.35),N=Math.round(d*30),dir=path.join(out,id);fs.mkdirSync(dir);await show(id,html);
    await p.evaluate(()=>document.getAnimations({subtree:true}).forEach(a=>a.pause()));let last='',prev='';
    for(let k=0;k<N;k++){const f=path.join(dir,String(k).padStart(5,'0')+'.jpg');
      const key=await p.evaluate(t=>{document.getAnimations({subtree:true}).forEach(a=>a.currentTime=t);return [...document.querySelectorAll('.p,.logo,.l,.g,.h,.z')].map(e=>{const c=getComputedStyle(e),z=getComputedStyle(e,'::after');return c.opacity+c.transform+z.opacity+z.transform}).join()},k*1000/30);
      if(key===last)fs.linkSync(prev,f);else await p.screenshot({path:f,type:'jpeg',quality:94});last=key;prev=f}
    cards[id]={id,d,cues:q,dir};
  }
  // thẻ đầu phần: 1,4 giây, không lời
  const so=phan.filter(p=>p.ten).length;let thu=0;
  for(const [i,ph] of phan.entries()){if(!ph.ten)continue;thu++;const id='phan-'+i,d=1.4,N=Math.round(d*30),dir=path.join(out,id);fs.mkdirSync(dir);
    await show(id,base+`.c{position:absolute;left:${V?50:192}px;right:${V?50:192}px;top:${V?720:390}px;text-align:center}.c i{display:block;font-style:normal;font-weight:700;font-size:${V?34:32}px;color:#ffd36b;animation:up .35s ease-out both}.c h1{font-size:${V?88:96}px;font-weight:800;letter-spacing:-.035em;line-height:1.1;margin-top:18px;animation:up .4s .08s ease-out both}.c u{display:block;height:8px;width:180px;margin:34px auto 0;border-radius:4px;background:${B.acc};animation:gian .6s .2s ease-out both}@keyframes up{from{opacity:0;transform:translateY(34px)}}@keyframes gian{from{width:0}}</style><div class=bg></div>${chip}<div class=c><i>Phần ${thu}/${so}</i><h1>${ph.ten}</h1><u></u></div>`);
    await p.evaluate(()=>document.getAnimations().forEach(a=>a.pause()));let prev='';
    for(let k=0;k<N;k++){const f=path.join(dir,String(k).padStart(5,'0')+'.jpg');
      if(k>27&&prev)fs.linkSync(prev,f);else{await p.evaluate(t=>document.getAnimations().forEach(a=>a.currentTime=t),k*1000/30);await p.screenshot({path:f,type:'jpeg',quality:94});prev=f}}
    cards[id]={id,d,cues:[],dir};
  }
  fs.writeFileSync(path.join(out,'gfx.json'),JSON.stringify({caps,cards}));await b.close();console.log(F,n,'phụ đề',Object.values(cards).map(c=>c.d.toFixed(1)).join(' '));process.exit(0);
})().catch(e=>{console.error(e);process.exit(1)});
