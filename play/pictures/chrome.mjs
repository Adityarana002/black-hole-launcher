// Opens a hidden Chrome or Edge with its own throwaway profile, runs drawing code in it, and saves the pixels as PNG.
import {spawn} from 'node:child_process';import fs from 'node:fs';import path from 'node:path';import zlib from 'node:zlib';import {fileURLToPath} from 'node:url';
export const HERE=path.dirname(fileURLToPath(import.meta.url)),APP=path.resolve(HERE,'../..');
const sleep=t=>new Promise(r=>setTimeout(r,t));

export async function browser(){
  const exe=['C:/Program Files/Google/Chrome/Application/chrome.exe','C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe','C:/Program Files/Microsoft/Edge/Application/msedge.exe'].find(p=>fs.existsSync(p));
  if(!exe)throw Error('Needs Chrome or Edge');
  const dir=path.join(HERE,'.profile-'+process.pid);
  const p=spawn(exe,['--headless=new','--remote-debugging-port=0','--user-data-dir='+dir,'--no-first-run','--no-default-browser-check','--disable-extensions','--force-color-profile=srgb','--force-device-scale-factor=1','about:blank'],{stdio:'ignore',windowsHide:true});
  let ws,id=0;const wait=new Map();
  const close=async()=>{try{if(ws?.readyState==1){send('Browser.close').catch(()=>{});await sleep(500);}}catch{}if(p.exitCode===null)p.kill();for(let i=0;i<20;i++){try{fs.rmSync(dir,{recursive:true,force:true});break;}catch{await sleep(250);}}};
  const send=(method,params={},sessionId)=>new Promise((ok,no)=>{wait.set(++id,[ok,no]);ws.send(JSON.stringify({id,method,params,sessionId}));});
  try{
    let port;for(let i=0;i<100&&!port;i++){try{port=fs.readFileSync(dir+'/DevToolsActivePort','utf8').split('\n');}catch{await sleep(100);}}
    if(!port)throw Error('The hidden browser did not start');
    ws=new WebSocket('ws://127.0.0.1:'+port[0].trim()+port[1].trim());await new Promise((ok,no)=>{ws.onopen=ok;ws.onerror=()=>no(Error('No connection to the hidden browser'));});
    ws.onmessage=m=>{const d=JSON.parse(m.data),w=wait.get(d.id);if(!w)return;wait.delete(d.id);d.error?w[1](Error(d.error.message)):w[0](d.result);};
    const {targetId}=await send('Target.createTarget',{url:'about:blank'}),{sessionId}=await send('Target.attachToTarget',{targetId,flatten:true});
    const run=async e=>{const r=await send('Runtime.evaluate',{expression:e,awaitPromise:true,returnByValue:true},sessionId);if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description||r.exceptionDetails.text);return r.result.value;};
    return{run,close};
  }catch(e){await close();throw e;}
}

/** Puts a font file into the page. */
export const font=(b,name,file)=>b.run(`(async()=>{const f=new FontFace(${JSON.stringify(name)},Uint8Array.from(atob(${JSON.stringify(fs.readFileSync(file).toString('base64'))}),c=>c.charCodeAt(0)),{weight:'200 900'});await f.load();document.fonts.add(f);return 1})()`);

const CRC=Array.from({length:256},(_,n)=>{for(let k=0;k<8;k++)n=n&1?0xedb88320^(n>>>1):n>>>1;return n>>>0;});
const chunk=(t,d)=>{const b=Buffer.concat([Buffer.from(t,'latin1'),d]);let c=~0>>>0;for(const v of b)c=CRC[(c^v)&255]^(c>>>8);const o=Buffer.alloc(b.length+8);o.writeUInt32BE(d.length,0);b.copy(o,4);o.writeUInt32BE(~c>>>0,b.length+4);return o;};
/** px: 4 bytes a pixel. alpha false gives a 24-bit PNG, true a 32-bit one. Marked as sRGB. */
export function png(file,px,w,h,alpha){
  const n=alpha?4:3,L=w*n,out=Buffer.alloc((L+1)*h);let up=Buffer.alloc(L);
  for(let y=0;y<h;y++){
    const row=Buffer.alloc(L);for(let x=0;x<w;x++)for(let k=0;k<n;k++)row[x*n+k]=px[(y*w+x)*4+k];
    let best=null,min=Infinity;
    for(let f=0;f<5;f++){const r=Buffer.alloc(L);let s=0;for(let i=0;i<L;i++){const a=i>=n?row[i-n]:0,b=up[i],c=i>=n?up[i-n]:0;let q=0;if(f==1)q=a;else if(f==2)q=b;else if(f==3)q=(a+b)>>1;else if(f==4){const t=a+b-c,A=Math.abs(t-a),B=Math.abs(t-b),C=Math.abs(t-c);q=A<=B&&A<=C?a:B<=C?b:c;}const v=(row[i]-q)&255;r[i]=v;s+=v<128?v:256-v;}if(s<min){min=s;best=[f,r];}}
    out[y*(L+1)]=best[0];best[1].copy(out,y*(L+1)+1);up=row;
  }
  const H=Buffer.alloc(13);H.writeUInt32BE(w,0);H.writeUInt32BE(h,4);H[8]=8;H[9]=alpha?6:2;
  fs.writeFileSync(file,Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',H),chunk('sRGB',Buffer.from([0])),chunk('IDAT',zlib.deflateSync(out,{level:9})),chunk('IEND',Buffer.alloc(0))]));
  return fs.statSync(file).size;
}
