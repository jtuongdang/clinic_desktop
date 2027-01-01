// dựng "bản quay" từ khung hình ứng dụng thật đã lưu: thêm con trỏ, khung khoanh, nhãn
const fs=require('node:fs'),path=require('node:path'),{pathToFileURL}=require('node:url'),work=process.env.DEMO_WORK;
const {chromium,face}=require('./trinh-duyet.cjs');
const board=require('./board.cjs'),voice=JSON.parse(fs.readFileSync(path.join(work,'voice.json'))),W=1440,H=810,FPS=30,GAP=.2;
const css=`${face()}*{box-sizing:border-box;margin:0}body{width:${W}px;height:${H}px;overflow:hidden;font-family:Inter;background:#e9f0f4}#bg{position:absolute;inset:0;background:radial-gradient(700px 500px at 20% 10%,#d5e7ee,transparent),radial-gradient(700px 500px at 85% 95%,#f7e6c4,transparent),#e6eef2}
#im{position:absolute;display:block}.phone #im{border-radius:26px;box-shadow:0 0 0 9px #14222c,0 18px 50px #0006}
#ht{position:absolute;inset:0}#mk{position:absolute;border:4px solid #ff9f1a;border-radius:9px;box-shadow:0 0 0 4px #ff9f1a40}#mk b{position:absolute;background:#ff9f1a;color:#1c1300;font-weight:750;font-size:17px;padding:5px 11px;border-radius:8px;white-space:nowrap}
#cu{position:absolute;width:26px;height:30px}#ri{position:absolute;border-radius:50%;background:#12487099}
.term{position:absolute;inset:0;background:#0d1524;color:#cfdbec;font:25px/1.6 Menlo,monospace;padding:70px 0 0 54px;white-space:pre-wrap}.term .bar{position:absolute;inset:0 0 auto;height:44px;background:#1b2740;font:600 17px/44px Inter;padding-left:54px;color:#93a7c4}.term{padding-right:calc(1440px - 54px - 640px)}.term b{color:#ffd36b;font-weight:400}.term .g{color:#56c08a}`;
(async()=>{
  const out=path.join(work,'take');fs.rmSync(out,{recursive:true,force:true});fs.mkdirSync(out);
  const br=await chromium.launch({channel:'chrome',args:['--force-color-profile=srgb']}),report=[],ids=Object.keys(board.scenes);
  async function scene(id){
    const p=await br.newPage({viewport:{width:W,height:H},deviceScaleFactor:2}),sc=board.scenes[id],lines=voice[id];
    const f0=path.join(out,id+'.html');fs.writeFileSync(f0,`<!doctype html><meta charset=utf8><style>${css}</style><body><div id=bg></div><img id=im><div id=ht></div><div id=mk><b></b></div><div id=ri></div><div id=cu><svg width=26 height=30 viewBox="0 0 26 30"><path d="M3 2v21l5.6-5 3.7 8.6 4-1.7-3.7-8.4h7.6z" fill="#111" stroke="#fff" stroke-width="1.8" stroke-linejoin="round"/></svg></div>`);
    await p.goto(pathToFileURL(f0).href);await p.evaluate(()=>document.fonts.ready);
    let at=.2;const cues=lines.map((l,i)=>{const c={i,at,d:l.d,file:l.file};at+=l.d+GAP;return c});
    const T=(li,w=0,o=0)=>cues[li].at+(w?lines[li].words[w].t:0)+o;
    const steps=sc.steps(T).sort((a,b)=>a.t-b.t),phone=sc.stage==='phone',k=phone?780/844:board.k||1,ox=phone?540:0,oy=phone?15:0;
    const map=([x,y,w,h])=>[x*k+ox,y*k+oy,(w||0)*k,(h||0)*k];
    const d=Math.max(cues.at(-1).at+cues.at(-1).d+.35,sc.min||0),N=Math.round(d*FPS),dir=path.join(out,id);fs.mkdirSync(dir);
    const zoom=[],marks=[],focus=[],clicks=[],frames=[];
    if(phone){zoom.push({t:0,x:.5,y:sc.y0??.35,s:1.5});marks.push({t:0,x:.5,y:sc.y0??.35,w:.3,h:.3,z:1.85})}
    const st={img:null,html:null,cur:sc.cur?map(sc.cur):null,mv:null,tap:-9,mark:null,mt:-9};let si=0,last='',file='',shots=0;
    for(let n=0;n<N;n++){const t=n/FPS;
      while(si<steps.length&&steps[si].t<=t+1e-6){const s=steps[si++];
        if(s.f!==undefined){st.html=null;await p.evaluate(async([src,ph])=>{const i=document.getElementById('im');document.getElementById('ht').innerHTML='';document.body.className=ph?'phone':'';if(!src){i.style.opacity=0;return}i.style.opacity=1;i.src=src;await i.decode();Object.assign(i.style,ph?{left:'540px',top:'15px',width:'360.4px',height:'780px'}:{left:0,top:0,width:'1440px',height:'810px'})},[s.f?pathToFileURL(path.join(board.dir,s.f+'.png')).href:'',phone]);st.img=s.f}
        if(s.html!==undefined){st.html=s.html;await p.evaluate(h=>{document.getElementById('ht').innerHTML=h;document.getElementById('im').style.opacity=0},s.html);st.img='h'+si}
        if(s.cur){const [x,y]=map(s.cur);if(!st.cur)st.cur=[x-60,y+60];st.mv={a:[...st.cur],b:[x,y],t,d:s.d??.38};if(!phone&&!s.still)focus.push({t,x:x/W,y:y/H})}
        if(s.tap){st.tap=t;clicks.push(t)}
        if(s.mark!==undefined){st.mark=null;if(s.mark){let q=typeof s.mark==='string'?await p.evaluate(e=>{const r=document.querySelector(e).getBoundingClientRect();return [r.x,r.y,r.width,r.height]},s.mark):map(s.mark);q=[q[0]-4,q[1]-4,q[2]+8,q[3]+8];st.mark={q,l:s.label,r:s.right||(!phone&&q[0]>W*.72),duoi:s.duoi};st.mt=t;
          const m={t,x:phone?.5:s.cx??(q[0]+q[2]/2)/W,y:(q[1]+q[3]/2)/H,w:q[2]/W,h:q[3]/H,z:phone?1.85:s.vz};marks.push(m);zoom.push({t,x:phone?.5:(q[0]+q[2]/2)/W,y:m.y,s:phone?1.5:s.hz??Math.max(1,Math.min(1.6,.62/m.w))})}}
        if(s.wide)zoom.push({t,x:.5,y:.5,s:1});
      }
      if(st.mv){const e=Math.min(1,(t-st.mv.t)/st.mv.d),q=e<.5?4*e**3:1-(-2*e+2)**3/2;st.cur=st.mv.a.map((v,i)=>v+(st.mv.b[i]-v)*q);if(e===1)st.mv=null}
      const ta=t-st.tap,tp=ta<.42?ta/.42:-1,ma=Math.min(1,(t-st.mt)/.2),key=[st.img,st.cur?.map(v=>v.toFixed(1)),tp.toFixed(3),st.mark&&st.mark.q.join()+st.mark.l+ma.toFixed(2)].join('|');
      if(key!==last){file=path.join(dir,String(n).padStart(5,'0')+'.jpg');
        await p.evaluate(([c,tp,m,ma])=>{const $=i=>document.getElementById(i),cu=$('cu').style,ri=$('ri').style,mk=$('mk');cu.opacity=c?1:0;if(c)cu.transform=`translate(${c[0]-3}px,${c[1]-2}px)`;ri.opacity=tp<0?0:1-tp;if(c&&tp>=0){const r=8+24*tp;Object.assign(ri,{left:c[0]-r+'px',top:c[1]-r+'px',width:2*r+'px',height:2*r+'px'})}
          mk.style.opacity=m?ma:0;if(m){Object.assign(mk.style,{left:m.q[0]+'px',top:m.q[1]+'px',width:m.q[2]+'px',height:m.q[3]+'px',transform:`scale(${1.06-.06*ma})`});const b=mk.firstChild;b.textContent=m.l;const up=m.q[1]>60&&!m.duoi;b.style.cssText=`${up?'bottom':'top'}:calc(100% + 6px);${m.r?'right':'left'}:-4px`}},[st.cur,tp,st.mark,ma]);
        await p.screenshot({path:file,type:'jpeg',quality:93});shots++;last=key}
      frames.push({file,t});
    }
    report.push({id,d,cues,zoom,focus,clicks,marks,frames});console.log(id.padEnd(11),d.toFixed(1)+'s',shots,'ảnh');await p.close();
  }
  const q=[...ids];await Promise.all([0,1,2].map(async()=>{while(q.length)await scene(q.shift())}));
  fs.writeFileSync(path.join(work,'take.json'),JSON.stringify(report));await br.close();process.exit(0);
})().catch(e=>{console.error(String(e.stack||e).slice(0,1500));process.exit(1)});
