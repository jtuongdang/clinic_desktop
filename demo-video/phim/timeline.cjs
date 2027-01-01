// thứ tự cảnh và mốc thời gian chung cho hình và tiếng
const fs=require('node:fs'),path=require('node:path'),work=process.env.DEMO_WORK,script=require('./loi.json');
const read=f=>JSON.parse(fs.readFileSync(path.join(work,f)));
const X=.25,FPS=30;
module.exports=F=>{const take=Object.fromEntries(read('take.json').map(s=>[s.id,s])),{caps,cards}=read('gfx-'+F+'/gfx.json');let t=0;
 const all=script.map(s=>{const r=cards[s.id]||take[s.id],n=Math.round(r.d*FPS),o={...r,...s,card:!!cards[s.id],n,d:n/FPS,start:t,caps:caps[s.id]};t+=o.d-X;return o});return {all,total:t+X,X,FPS,work}};
if(require.main===module){const {all,total}=module.exports('h');fs.writeFileSync(path.join(work,'timeline.json'),JSON.stringify({total,scenes:all.map(s=>({id:s.id,start:s.start,d:s.d,clicks:s.clicks||[],cues:s.cues.map(c=>({at:s.start+c.at,d:c.d,file:c.file,caption:s.lines[c.i].caption}))}))}));console.log('tổng',total.toFixed(2)+'s')}
