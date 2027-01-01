// node cut.cjs h|v : bản của ../phim/cut.cjs; ghép chuyển cảnh theo từng nhóm để không tốn quá nhiều bộ nhớ
const fs=require('node:fs'),path=require('node:path'),{promisify}=require('node:util'),run=promisify(require('node:child_process').execFile);
const chon=process.argv.slice(3),partial=process.env.DEMO_PARTIAL==='1';
if(partial&&!chon.length)throw Error("Thiếu cảnh dựng trước");
const F=process.argv[2],V=F==='v',{W,H,win,cap}=require('../phim/layout.cjs')[F],{all,total,X,FPS,work}=require('./timeline.cjs')(F,partial?chon:null);
const g=path.join(work,'gfx-'+F),dir=path.join(work,'cut-'+F);if(!chon.length&&!process.env.DEMO_REUSE)fs.rmSync(dir,{recursive:true,force:true});fs.mkdirSync(dir,{recursive:true}); // nêu tên cảnh: chỉ cắt lại các cảnh đó
const ff=a=>run('ffmpeg',['-y','-v','error',...a],{maxBuffer:1e8}),ease=k=>k*k*(3-2*k),MOVE=V?.55:.7;
function track(ev,key,init,T){let seg=[];const at=t=>{let v=init;for(const s of seg)if(t>=s.t)v=s.a+(s.b-s.a)*ease(Math.min(1,(t-s.t)/MOVE));return v};
 for(const e of ev)seg.push({t:e.t,a:at(e.t),b:e[key]});
 return seg.reduce((x,s)=>{const k=`clip((${T}-${s.t.toFixed(3)})/${MOVE},0,1)`;return `if(lt(${T},${s.t.toFixed(3)}),${x},${s.a.toFixed(5)}+(${(s.b-s.a).toFixed(5)})*(${k}*${k}*(3-2*${k})))`},String(init))}
const Zv=1.5,vh=1/Zv,vw=win.w/win.h*(810/1440)*vh,cl=(x,h)=>Math.max(h/2,Math.min(1-h/2,x));
async function scene(s){
  const file=path.join(dir,s.id+'.mp4'),args=[];let f;if((chon.length||process.env.DEMO_REUSE)&&!chon.includes(s.id)&&fs.existsSync(file)){s.file=file;return}
  if(s.card){args.push('-framerate',FPS,'-i',path.join(s.dir,'%05d.jpg'));f='[0]format=yuv444p[v]'}
  else{const list=path.join(dir,s.id+'.txt'),fr=s.frames;let j=0,t='ffconcat version 1.0\n';for(let k=0;k<s.n;k++){while(j+1<fr.length&&fr[j+1].t<=k/FPS)j++;t+=`file '${fr[j].file}'\nduration ${1/FPS}\n`}
    fs.writeFileSync(list,t);args.push('-r',FPS,'-f','concat','-safe','0','-i',list,'-i',path.join(g,'frame-'+s.id+'.png'));
    let cam;
    if(V){ // khung dọc: bám khung khoanh trước, sau đó tới con trỏ
      const A=win.w/win.h,PH=Math.round(2880/A/2)*2,z0=PH/1620,vw0=A*810/1440;
      const src=[...s.focus.map(e=>({...e,z:1.5})),...s.marks.map(m=>({...m,m:1,z:m.z||Math.max(1,Math.min(1.5,.9*vw0/m.w))}))].sort((a,b)=>a.t-b.t),ev=[];let c=null;
      for(const e of src){const n={t:e.t,z:e.z,x:cl(e.x,vw0/e.z),y:cl(e.y,1/e.z)};if(!c){c={...n,t:0};ev.push(c);continue}
        if(!e.m&&Math.abs(e.x-c.x)<vw0/c.z*.4&&Math.abs(e.y-c.y)<.4/c.z)continue;ev.push(c=n)}
      const T=`on/${FPS}`,k=n=>track(ev.slice(1),n,ev[0][n],T);
      cam=`pad=2880:${PH}:0:(oh-ih)/2,zoompan=z='${z0.toFixed(5)}*(${k('z')})':x='clip(iw*(${k('x')})-iw/zoom/2,0,iw-iw/zoom)':y='ih/2+1620*((${k('y')})-0.5)-ih/zoom/2':d=1:s=${win.w}x${win.h}:fps=${FPS}`}
    else{
      // Giữ trọn chiều cao vùng khoanh và chừa chỗ cho nhãn phía trên.
      const zoom=s.zoom.map(e=>{
        const mark=s.marks.find(m=>m.t===e.t);
        if(!mark||e.s<=1)return e;
        if(s.id==='phong-kham-dt'&&mark.h>.6)return {...e,x:.5,y:.5,s:1};
        return {...e,s:Math.min(e.s,.86/mark.h)};
      });
      const T=`on/${FPS}`,k=n=>track(zoom,n,n==='s'?1:.5,T);cam=`zoompan=z='${k('s')}':x='clip(iw*(${k('x')})-iw/zoom/2,0,iw-iw/zoom)':y='clip(ih*(${k('y')})-ih/zoom/2,0,ih-ih/zoom)':d=1:s=${win.w}x${win.h}:fps=${FPS}`}
    f=`[0]setpts=N/${FPS}/TB,format=yuv444p,${cam},pad=${W}:${H}:${win.x}:${win.y}[w];[w][1]overlay=0:0:format=yuv444[v]`}
  await ff([...args,'-filter_complex',f,'-map','[v]','-frames:v',s.n,'-r',FPS,'-c:v','libx264','-preset','ultrafast','-crf','10','-pix_fmt','yuv444p',file]);s.file=file;console.log('Đã cắt',s.id,s.n);
}
(async()=>{
  const q=[...all];await Promise.all((partial?[0]:[0,1]).map(async()=>{while(q.length)await scene(q.shift())}));
  if(partial)return;
  // phụ đề từng chữ thành một dải hình
  const N=Math.round(total*FPS),ln=Array(N).fill(path.join(g,'empty.png'));
  for(const s of all)s.cues.forEach((c,i)=>{const end=Math.min(s.start+c.at+c.d+.3,s.cues[i+1]?s.start+s.cues[i+1].at:1e9);s.caps[c.i].forEach((w,k,a)=>{const from=s.start+c.at+(k?w.t:0),to=a[k+1]?s.start+c.at+a[k+1].t:end;for(let n=Math.round(from*FPS);n<Math.min(N,Math.round(to*FPS));n++)ln[n]=w.f})});
  const cf=path.join(dir,'cap.txt');fs.writeFileSync(cf,'ffconcat version 1.0\n'+ln.map(x=>`file '${x}'\nduration ${1/FPS}\n`).join(''));
  // chuyển cảnh: ghép 8 cảnh một, rồi ghép các nhóm với nhau
  let tam=0;
  async function noi(ds){ // ds: [{file,d}] -> {file,d}
    if(ds.length===1)return ds[0];
    if(ds.length>8){const nhom=[];for(let i=0;i<ds.length;i+=8)nhom.push(await noi(ds.slice(i,i+8)));return noi(nhom)}
    const a=[],g=[];let last='0:v',off=0;for(const s of ds)a.push('-i',s.file);
    ds.slice(1).forEach((s,i)=>{off+=ds[i].d-X;g.push(`[${last}][${i+1}:v]xfade=transition=${V?'smoothup':'smoothleft'}:duration=${X}:offset=${off.toFixed(4)}[x${i}]`);last='x'+i});
    const file=path.join(dir,'noi'+tam+++'.mp4');
    await ff([...a,'-filter_complex',g.join(';'),'-map','['+last+']','-r',FPS,'-c:v','libx264','-preset','ultrafast','-crf','10','-pix_fmt','yuv444p',file]);
    return {file,d:off+ds.at(-1).d};
  }
  const ca=await noi(all.map(s=>({file:s.file,d:s.d})));
  const args=['-i',ca.file,'-r',FPS,'-f','concat','-safe','0','-i',cf,'-f','lavfi','-i',`color=${require('./brand.cjs').acc.replace('#','0x')}:s=${W}x${V?10:8}:r=${FPS}:d=${total}`];
  const f=[`[1]setpts=N/${FPS}/TB,format=yuva444p[c]`,`[0:v][c]overlay=0:${cap.y}:format=yuv444[y]`,`[y][2]overlay=x='-w+w*t/${total.toFixed(3)}':y=0:format=yuv444[z]`,`[z]fade=out:st=${(total-.6).toFixed(3)}:d=0.6,scale=in_color_matrix=bt601:out_color_matrix=bt709:out_range=tv,format=yuv420p[v]`];
  await ff([...args,'-filter_complex',f.join(';'),'-map','[v]','-frames:v',N,'-r',FPS,'-c:v','libx264','-preset','veryfast','-crf','18','-colorspace','bt709','-color_primaries','bt709','-color_trc','bt709','-color_range','tv',path.join(work,'video-'+F+'.mp4')]);
  console.log(F,total.toFixed(1)+'s',(fs.statSync(path.join(work,'video-'+F+'.mp4')).size/1e6).toFixed(1)+' MB');
})().catch(e=>{console.error(String(e.stderr||e).slice(-1500));process.exitCode=1});
