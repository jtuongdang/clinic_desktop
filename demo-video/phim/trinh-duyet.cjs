// Lớp mỏng giống Playwright, chạy trên bộ điều khiển Chrome sẵn có nên không phải cài thêm gì.
const fs=require('node:fs'),path=require('node:path');
exports.chromium={async launch(){const {moChrome}=await import('../dung-video/trinh-duyet.mjs'),c=await moChrome();return {
 async newPage({viewport,deviceScaleFactor=1}){const t=await c.trang({rong:viewport.width,cao:viewport.height,tiLe:deviceScaleFactor});let trong=false;return {
  async goto(u){const tai=new Promise(r=>setTimeout(r,60));await t.t('Page.navigate',{url:u});await tai;for(let i=0;i<200;i++){if(await t.js(`document.readyState==='complete'&&location.href!=='about:blank'`).catch(()=>false))break;await new Promise(r=>setTimeout(r,25))}},
  evaluate:(f,a)=>t.js(`(${f.toString()})(${a===undefined?'':JSON.stringify(a)})`),
  async screenshot({path:p,type='png',quality,omitBackground=false,clip}={}){if(omitBackground!==trong){await t.t('Emulation.setDefaultBackgroundColorOverride',omitBackground?{color:{r:0,g:0,b:0,a:0}}:{});trong=omitBackground}
   const {data}=await t.t('Page.captureScreenshot',{format:type,...(quality?{quality}:{}),...(clip?{clip:{...clip,scale:1}}:{}),optimizeForSpeed:true}),b=Buffer.from(data,'base64');if(p)fs.writeFileSync(p,b);return b},
  async close(){await t.t('Page.close').catch(()=>{})}}},
 close:()=>c.dong()}}};
// Phông Inter (OFL) lấy từ web bệnh nhân đã cài.
exports.face=()=>{const g=process.env.DEMO_FONT,f=[['latin','U+0000-00FF,U+2000-206F,U+2190-2193,U+2212,U+2713'],['latin-ext','U+0100-02BA,U+2080-209C'],['vietnamese','U+0102-0103,U+0110-0111,U+0128-0129,U+0168-0169,U+01A0-01A1,U+01AF-01B0,U+0300-0301,U+0303-0304,U+0308-0309,U+0323,U+0329,U+1EA0-1EF9,U+20AB']];
 return f.map(([n,r])=>`@font-face{font-family:Inter;font-weight:100 900;src:url("file://${encodeURI(path.join(g,`inter-${n}-wght-normal.woff2`))}");unicode-range:${r}}`).join('')};
