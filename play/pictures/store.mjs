// Draws the store icon, the wide banner and the space behind the screenshots: node store.mjs [icon] [feature] [space]
import {browser,png,font,HERE,APP} from './chrome.mjs';import {sky} from './sky.mjs';
const want=process.argv.slice(2),on=n=>!want.length||want.includes(n),b=await browser();
const save=async(file,w,h,alpha,o,words=[])=>{
  const px=Buffer.from(await b.run(`(async()=>{const r=await SKY.draw(${JSON.stringify({w,h,...o})}),x=r.x;for(const t of ${JSON.stringify(words)}){x.font=t.w+' '+t.s+'px Unbounded';x.fillStyle=t.c;x.fillText(t.t,t.x,t.y);}return SKY.pixels(x)})()`),'base64');
  console.log(file+': '+w+' x '+h+', '+(alpha?32:24)+'-bit PNG, '+Math.round(png(HERE+'/'+file,px,w,h,alpha)/1024)+' KB');
};
try{
  await sky(b);await font(b,'Unbounded',APP+'/assets/unbounded.ttf');
  // The same ring and tilted disc, in the same place and size, as the app's own icon (res/drawable/hole.xml). A low battery level makes the disc short enough to fit.
  if(on('icon'))await save('icon-512.png',512,512,true,{U:1,k:4,map:3072,hole:{x:262,y:261,z:712,T:3,charge:.25,peek:.3},stars:{sky:.8}});
  if(on('feature')){
    const U=1.5,x=712/U,y=200/U,ring=['music','mail','calendar','clock','photo','message'].map((t,i)=>({t,a:-i*Math.PI/3}));
    await save('feature-1024x500.png',1024,500,false,{U,k:4,map:3072,hole:{x,y,z:256,T:3},stars:{not:[[55,95,250,260]]},ring:{sx:1.1,ky:.75,s:1,y:y+3},neb:{a:.13,x:40,y:20},glows:[{x,y,rx:230,ry:170,c:[.05,.017,.005]}],planets:ring},
      [{t:'Black',x:90,y:222,s:88,w:400,c:'#fff'},{t:'Hole',x:90,y:322,s:88,w:400,c:'#fff'},{t:'Your apps, in orbit',x:92,y:380,s:27.4,w:350,c:'#ffd2b0'}]);
  }
  if(on('space'))await save('space-1080x1920.png',1080,1920,false,{U:3,k:2,stars:{size:.8,seed:5},neb:{a:.12,x:20,y:300,s:1.4},glows:[{x:180,y:359,rx:215,ry:420,c:[.17,.058,.017]}]});
}finally{await b.close();}
