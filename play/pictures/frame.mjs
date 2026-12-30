// Turns raw phone screenshots into store screenshots of 1080 x 1920, with a caption above each one.
//   node frame.mjs [folder with raw pictures] [captions.json] [folder for the results]      (without words: raw, captions.json, screens)
// captions.json, in the order of the store:  [{"file": "home.png", "caption": "Your apps, in orbit"}, {"file": "lock.png", "caption": "First line\nsecond line"}]
import fs from 'node:fs';import path from 'node:path';import {browser,png,font,HERE,APP} from './chrome.mjs';
const [RAW,LIST,OUT]=['raw','captions.json','screens'].map((d,i)=>path.resolve(process.argv[2+i]||HERE+'/'+d)),W=1080,H=1920,say=m=>console.log('Look at this: '+m);
if(!fs.existsSync(LIST))throw Error('No list of captions: '+LIST);
const list=JSON.parse(fs.readFileSync(LIST,'utf8').replace(/^\uFEFF/,''));
if(!Array.isArray(list)||!list.length)throw Error('captions.json must be a list, like [{"file": "home.png", "caption": "Your apps, in orbit"}]');
for(const e of list){
  if(!e.file||typeof e.caption!='string'||!e.caption.trim())throw Error('Every entry needs a "file" and a "caption": '+JSON.stringify(e));
  if(!fs.existsSync(path.join(RAW,e.file)))throw Error('Not in '+RAW+': '+e.file);
  if(/\bbest\b|#\s?1|\bno\.? ?1\b|\bfree\b|\bsale\b|% off|\bdownload\b|\binstall\b|\baward|\bmillion/i.test(e.caption))say('Google doesn\'t want claims, prices or "install now" in pictures: "'+e.caption+'"');
}
if(list.length<4)say('Google only recommends apps that have 4 or more screenshots, here are '+list.length);
if(list.length>8)say('Google takes 8 phone screenshots at most, here are '+list.length);
for(const f of fs.existsSync(RAW)?fs.readdirSync(RAW):[])if(/\.(png|jpe?g|webp)$/i.test(f)&&!list.some(e=>e.file==f))say('no caption for '+f+', so it was left out');
fs.mkdirSync(OUT,{recursive:true});

/* Runs in the page. The picture is 720 x 1600, so a screenshot of that size keeps every pixel as it is. */
async function make(src,caption,W,H){
  const load=async u=>{const i=new Image();i.src=u;await i.decode();return i;},c=document.createElement('canvas');c.width=W;c.height=H;const x=c.getContext('2d',{willReadFrequently:true});x.imageSmoothingQuality='high';
  x.drawImage(window.SPACE||(window.SPACE=await load(window.SPACE_)),0,0,W,H);
  const i=await load(src),k=Math.min(720/i.naturalWidth,1600/i.naturalHeight),w=Math.round(i.naturalWidth*k),h=Math.round(i.naturalHeight*k),X=Math.round((W-w)/2),Y=H-44-h,r=54;
  const box=(d,s)=>{x.beginPath();x.roundRect(X-d,Y-d,w+2*d,h+2*d,r+d);if(s){x.fillStyle=s;x.fill();}};
  /* A thin warm rim, a dark edge, then the screenshot. */
  x.save();x.shadowColor='rgba(255,122,51,.42)';x.shadowBlur=60;box(12,'#c9824f');x.restore();box(12,'#c9824f');box(9.5,'#0b0706');
  /* Big pictures are made smaller in halves, which keeps them sharp without jagged edges. */
  let p=i,pw=i.naturalWidth,ph=i.naturalHeight;while(pw/2>=w*1.05){const t=document.createElement('canvas');t.width=pw=Math.round(pw/2);t.height=ph=Math.round(ph/2);const q=t.getContext('2d');q.imageSmoothingQuality='high';q.drawImage(p,0,0,pw,ph);p=t;}
  x.save();box(0);x.clip();x.fillStyle='#000';x.fill();x.drawImage(p,X,Y,w,h);x.restore();
  /* The biggest letters that fit in one or two lines, with both lines about as long. */
  const words=caption.trim().split(/ +/),room=W-2*76,top=Y-12;let use=null;
  for(let s=82;s>=50&&!use;s-=2){x.font='400 '+s+'px Unbounded, "Nirmala UI", sans-serif';const wide=t=>x.measureText(t).width;let ways;
    if(caption.includes('\n'))ways=[caption.trim().split('\n').map(t=>t.trim())];else{ways=[[words.join(' ')]];for(let n=1;n<words.length;n++)ways.push([words.slice(0,n).join(' '),words.slice(n).join(' ')]);}
    const ok=ways.filter(l=>(l.length==1||l.length==2&&s<=74)&&l.every(t=>wide(t)<=room)).sort((a,b)=>Math.max(...a.map(wide))-Math.max(...b.map(wide)));if(!ok.length)continue;
    /* One line only while it stays large. */
    const one=ok.find(l=>l.length==1);use={s,l:one&&s>=66?one:ok[0]};if(use.l.length*s*1.22>top-56)use=null;}
  if(!use)throw Error('Too long for two lines, please shorten: '+caption);
  x.font='400 '+use.s+'px Unbounded, "Nirmala UI", sans-serif';x.textAlign='center';x.fillStyle='#fff';const m=x.measureText('H'),cap=m.actualBoundingBoxAscent,gap=use.s*1.22,all=cap+gap*(use.l.length-1);use.l.forEach((t,n)=>x.fillText(t,W/2,(top+10-all)/2+cap+gap*n));
  const d=x.getImageData(0,0,W,H).data;let s='';for(let n=0;n<d.length;n+=32766)s+=btoa(String.fromCharCode(...d.subarray(n,n+32766)));return{px:s,size:use.s,lines:use.l,from:[i.naturalWidth,i.naturalHeight]};
}
const b=await browser(),made=[],data=f=>'data:image/'+(/jpe?g$/i.test(f)?'jpeg':/webp$/i.test(f)?'webp':'png')+';base64,'+fs.readFileSync(f).toString('base64');
try{
  await font(b,'Unbounded',APP+'/assets/unbounded.ttf');await b.run('window.SPACE_='+JSON.stringify(data(HERE+'/space-1080x1920.png'))+';window.make='+make.toString()+';1');
  for(const[n,e]of list.entries()){
    const r=await b.run(`make(${JSON.stringify(data(path.join(RAW,e.file)))},${JSON.stringify(e.caption)},${W},${H})`),name=String(n+1).padStart(2,'0')+'-'+path.parse(e.file).name+'.png';
    if(r.from[0]<720)say(e.file+' is only '+r.from.join(' x ')+', it will look soft');if(r.from[1]<r.from[0]*1.7)say(e.file+' is '+r.from.join(' x ')+', not a tall phone screen');
    const size=png(path.join(OUT,name),Buffer.from(r.px,'base64'),W,H,false);made.push(name);if(size>8e6)say(name+' is over 8 MB');
    console.log(name+': '+W+' x '+H+', '+(size/1048576).toFixed(1)+' MB, letters '+r.size+' px, "'+r.lines.join(' / ')+'"');
  }
}finally{await b.close();}
for(const f of fs.readdirSync(OUT))if(/^\d\d-.*\.png$/.test(f)&&!made.includes(f))say('older picture still in '+OUT+': '+f);
