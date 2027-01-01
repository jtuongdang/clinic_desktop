// thứ tự cảnh (có thẻ đầu mỗi phần) và mốc thời gian chung cho hình và tiếng
const fs=require('node:fs'),path=require('node:path'),work=process.env.DEMO_WORK,script=require('./loi.json'),phan=require('./phan.json');
const read=f=>JSON.parse(fs.readFileSync(path.join(work,f)));
const FPS=30,X=8/FPS; // mỗi chuyển cảnh kéo dài đúng 8 khung hình
const theoId=Object.fromEntries(script.map(s=>[s.id,s]));
const thuTu=[theoId['mo-dau'],...phan.flatMap((p,i)=>[...(p.ten?[{id:'phan-'+i,lines:[]}]:[]),...p.canh.map(id=>theoId[id])]),theoId['ket']];
module.exports=(F,only)=>{const voice=read('voice.json'),take=Object.fromEntries(read('take.json').map(s=>[s.id,s])),{caps,cards}=read('gfx-'+F+'/gfx.json');let t=0;
 const all=thuTu.filter(s=>!only||only.includes(s.id)).map(s=>{const r=cards[s.id]||take[s.id];if(!r)throw Error('thiếu cảnh '+s.id);const n=Math.round(r.d*FPS),o={...r,...s,card:!!cards[s.id],n,d:n/FPS,start:t,caps:caps[s.id]};// Các câu bổ sung thuyết minh thao tác dài mà không làm đổi nhịp hình.
   o.cues=[...o.cues];
   s.lines.forEach(({at},i)=>{
     if(at==null || only)return;
     const {d,file}=voice[s.id][i];
     if(at+d>o.d-.15 || o.cues.some(c=>c.at<at+d+.15&&at<c.at+c.d+.15))throw Error('Chồng lời: '+s.id);
     o.cues.push({i,at,d,file});
   });
   o.cues.sort((a,b)=>a.at-b.at);
   t+=o.d-X;return o});return {all,total:t+X,X,FPS,work}};
if(require.main===module){const {all,total}=module.exports('h');fs.writeFileSync(path.join(work,'timeline.json'),JSON.stringify({total,scenes:all.map(s=>({id:s.id,start:s.start,d:s.d,clicks:s.clicks||[],cues:s.cues.map(c=>({at:s.start+c.at,d:c.d,file:c.file,caption:s.lines[c.i].caption}))}))}));console.log('tổng',total.toFixed(2)+'s')}
