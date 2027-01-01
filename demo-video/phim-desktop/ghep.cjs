// Dựng "bản quay" từ ảnh May.java đã chụp: chia bước theo lời đọc, thêm con trỏ, vòng bấm, khung khoanh.
const fs=require('node:fs'),path=require('node:path'),{pathToFileURL}=require('node:url'),work=process.env.DEMO_WORK,quay=process.env.DEMO_QUAY;
const {chromium,face}=require('../phim/trinh-duyet.cjs');
const voice=JSON.parse(fs.readFileSync(path.join(work,'voice.json'))),W=1440,H=810,FPS=30,GAP=.2,K=W/1600,NEN=.72;
const tatCa=require('./phan.json').flatMap(p=>p.canh),chon=process.argv.slice(2),ids=chon.length?chon:tatCa,cu=chon.length&&fs.existsSync(path.join(work,'take.json'))?JSON.parse(fs.readFileSync(path.join(work,'take.json'))).filter(s=>!chon.includes(s.id)):[];
const css=`${face()}*{box-sizing:border-box;margin:0}body{width:${W}px;height:${H}px;overflow:hidden;font-family:Inter;background:#e9f0f4}
#im{position:absolute;display:block;left:0;top:0;width:${W}px;height:${H}px}#mk{position:absolute;border:4px solid #ff9f1a;border-radius:9px;box-shadow:0 0 0 4px #ff9f1a40}#mk b{position:absolute;background:#ff9f1a;color:#1c1300;font-weight:750;font-size:17px;padding:5px 11px;border-radius:8px;white-space:nowrap}
#cu{position:absolute;width:26px;height:30px}#ri{position:absolute;border-radius:50%;background:#12487099}`;
/** Độ dài tự nhiên của từng bước. */
function dai(s,sau){
  if(s.loai==='mark')return 1.5;
  if(s.loai==='type')return .13;
  if(s.loai==='click')return s.truoc?(sau&&sau.loai==='view'?.65:.95):.5;
  return !sau||sau.loai==='mark'?.8:.3;
}
(async()=>{
  const out=path.join(work,'take');for(const d of chon.length?chon.map(i=>path.join(out,i)):[out])fs.rmSync(d,{recursive:true,force:true});fs.mkdirSync(out,{recursive:true});
  const br=await chromium.launch({channel:'chrome',args:['--force-color-profile=srgb']}),report=[];
  async function scene(id){
    const buoc=JSON.parse(fs.readFileSync(path.join(quay,'canh',id+'.json'))).buoc,loi=voice[id].slice(0,require('./loi.json').find(s=>s.id===id).lines.filter(l=>l.at==null).length);
    if(!buoc.length)throw Error('cảnh rỗng '+id);
    // chia thời gian: mỗi câu giữ các bước của nó; bước dài hơn lời thì nén bớt, vẫn thiếu thì lời chờ
    let t=.2;const cues=[],lich=[];
    loi.forEach((l,i)=>{
      const nhom=buoc.map((s,j)=>[s,buoc[j+1]]).filter(([s])=>Math.min(s.c,loi.length-1)===i);
      const tn=nhom.map(([s,n])=>dai(s,n)),tong=tn.reduce((a,b)=>a+b,0),doan=Math.max(l.d+GAP,tong*NEN);
      const he=tong>doan?doan/tong:1,du=tong<doan?doan-tong:0,soMark=nhom.filter(([s])=>s.loai==='mark').length;
      cues.push({i,at:t,d:l.d,file:l.file});let u=t;
      nhom.forEach(([s],j)=>{const d=tn[j]*he+(s.loai==='mark'&&soMark?du/soMark:!soMark&&j===nhom.length-1?du:0);lich.push({s,t:u,d});u+=d});
      t+=doan;
    });
    const d=t+.35,N=Math.round(d*FPS),dir=path.join(out,id);fs.mkdirSync(dir);
    const p=await br.newPage({viewport:{width:W,height:H},deviceScaleFactor:2});
    const f0=path.join(out,id+'.html');fs.writeFileSync(f0,`<!doctype html><meta charset=utf8><style>${css}</style><body><img id=im><div id=mk><b></b></div><div id=ri></div><div id=cu><svg width=26 height=30 viewBox="0 0 26 30"><path d="M3 2v21l5.6-5 3.7 8.6 4-1.7-3.7-8.4h7.6z" fill="#111" stroke="#fff" stroke-width="1.8" stroke-linejoin="round"/></svg></div>`);
    await p.goto(pathToFileURL(f0).href);await p.evaluate(()=>document.fonts.ready);
    // sự kiện theo thời gian
    const ev=[{t:0,anh:buoc[0].anh}],clicks=[],zoom=[],marks=[],focus=[];let phong=false,con=[W*.55,H*.72];
    for(const {s,t,d} of lich){
      const o=Math.min(1,d/.95);
      if(s.loai==='mark'){
        const q=s.mark.map(v=>v*K),m=[q[0]-4,q[1]-4,q[2]+8,q[3]+8];
        ev.push({t,anh:s.anh},{t:t+.05,mark:{q:m,l:s.nhan||'',r:m[0]>W*.62,duoi:m[1]<60}});
        const x=(m[0]+m[2]/2)/W,y=(m[1]+m[3]/2)/H,w=m[2]/W;
        if(w<.86){const z=Math.max(1,Math.min(1.5,.62/w));marks.push({t,x,y,w,h:m[3]/H});zoom.push({t,x,y,s:z});phong=true}else marks.push({t,x:.5,y,w:.9,h:m[3]/H,z:1});
        continue;
      }
      ev.push({t,mark:null});
      if(phong){zoom.push({t,x:.5,y:.5,s:1});phong=false}
      if((s.loai==='click'||s.loai==='move')&&s.cur){
        const den=[s.cur[0]*K,s.cur[1]*K],di=.38*o;
        if(s.truoc)ev.push({t,anh:s.truoc});
        ev.push({t,cur:den,d:di});focus.push({t,x:den[0]/W,y:den[1]/H});
        if(s.loai==='move'){ev.push({t:t+di,anh:s.anh});continue}
        ev.push({t:t+di,tap:1},{t:t+di+.1*o,anh:s.anh});clicks.push(t+di);con=den;
      }else ev.push({t,anh:s.anh});
    }
    ev.sort((a,b)=>a.t-b.t);
    const st={img:null,cur:con,mv:null,tap:-9,mark:null,mt:-9};st.cur=[W*.55,H*.72];let ei=0,last='',file='',shots=0;const frames=[];
    for(let n=0;n<N;n++){const t=n/FPS;
      while(ei<ev.length&&ev[ei].t<=t+1e-6){const s=ev[ei++];
        if(s.anh&&s.anh!==st.img){await p.evaluate(async src=>{const i=document.getElementById('im');i.src=src;await i.decode()},pathToFileURL(path.join(quay,'anh',s.anh)).href);st.img=s.anh}
        if(s.cur){st.mv={a:[...st.cur],b:s.cur,t:s.t,d:s.d}}
        if(s.tap)st.tap=s.t;
        if(s.mark!==undefined){st.mark=s.mark;st.mt=s.t}
      }
      if(st.mv){const e=Math.max(0,Math.min(1,(t-st.mv.t)/st.mv.d)),q=e<.5?4*e**3:1-(-2*e+2)**3/2;st.cur=st.mv.a.map((v,i)=>v+(st.mv.b[i]-v)*q);if(e===1)st.mv=null}
      const ta=t-st.tap,tp=ta>=0&&ta<.42?ta/.42:-1,ma=Math.max(0,Math.min(1,(t-st.mt)/.2)),key=[st.img,st.cur.map(v=>v.toFixed(1)),tp.toFixed(3),st.mark&&st.mark.q.join()+st.mark.l+ma.toFixed(2)].join('|');
      if(key!==last){file=path.join(dir,String(n).padStart(5,'0')+'.jpg');
        await p.evaluate(([c,tp,m,ma])=>{const $=i=>document.getElementById(i),cu=$('cu').style,ri=$('ri').style,mk=$('mk');cu.transform=`translate(${c[0]-3}px,${c[1]-2}px)`;ri.opacity=tp<0?0:1-tp;if(tp>=0){const r=8+24*tp;Object.assign(ri,{left:c[0]-r+'px',top:c[1]-r+'px',width:2*r+'px',height:2*r+'px'})}
          mk.style.opacity=m?ma:0;if(m){Object.assign(mk.style,{left:m.q[0]+'px',top:m.q[1]+'px',width:m.q[2]+'px',height:m.q[3]+'px',transform:`scale(${1.04-.04*ma})`});const b=mk.firstChild;b.textContent=m.l;b.style.display=m.l?'':'none';b.style.cssText+=`;top:auto;bottom:auto;left:auto;right:auto`;b.style[m.duoi?'top':'bottom']='calc(100% + 6px)';b.style[m.r?'right':'left']='-4px'}},[st.cur,tp,st.mark,ma]);
        await p.screenshot({path:file,type:'jpeg',quality:93});shots++;last=key}
      frames.push({file,t});
    }
    report.push({id,d,cues,zoom,focus,clicks,marks,frames});console.log(id.padEnd(15),d.toFixed(1)+'s',shots,'ảnh');await p.close();
  }
  const q=[...ids];await Promise.all(Array.from({length:Number(process.env.DEMO_WORKERS||4)}).map(async()=>{while(q.length)await scene(q.shift())}));
  fs.writeFileSync(path.join(work,'take.json'),JSON.stringify([...cu,...report]));await br.close();process.exit(0);
})().catch(e=>{console.error(String(e.stack||e).slice(0,1500));process.exit(1)});
