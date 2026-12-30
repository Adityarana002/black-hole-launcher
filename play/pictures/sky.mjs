// The app's own black hole, stars, ring and planets, drawn large. The shaders are read from ../../assets, the map of the bent light from the design (../../../black-hole/live.src.html).
import fs from 'node:fs';import {APP} from './chrome.mjs';
const swap=(s,a,b)=>{if(!s.includes(a))throw Error('The app\'s shader changed, this is gone: '+a);return s.split(a).join(b);};
const asset=f=>fs.readFileSync(APP+'/assets/'+f,'utf8').trim();

/** Loads everything into the page. After that, page code can call SKY.draw(...). */
export async function sky(b){
  const live=fs.readFileSync(APP+'/../black-hole/live.src.html','utf8'),m=/const MAP=`([\s\S]*?)`;/.exec(live);if(!m)throw Error('No light map in the design');
  // The same path of light, in four times finer steps, and saved the way the app keeps it (light.bin).
  let map=swap(swap(m[1],'i<900','i<3600'),'float s=.022+.015*max(r-2.,0.)','float s=(.022+.015*max(r-2.,0.))*.25');
  map=swap(map,'if(n<3)C.a=0.;C.a=C.a>0.?2.+in_:in_;','A=vec4(A.yz*A.x,B.yz*B.x);B=vec4(0.,0.,in_,1.);');
  const G={vert:asset('full.vert'),map,noise:asset('noise.frag'),surface:asset('surface.frag'),cloud:asset('cloud.frag'),stripV:asset('strip.vert'),strip:asset('strip.frag'),stars:asset('stars.frag'),quad:asset('quad.vert'),planetV:asset('planet.vert'),
    // Only sizes change: the map is finer than the phone's 384, the logo and surface pictures too, and the sky may be wider than 360.
    hole:swap(asset('hole.frag'),'gl_FragCoord.xy/192.-1.','gl_FragCoord.xy/float(HALF)-1.'),show:asset('show.frag'),
    starsV:swap(swap(asset('stars.vert'),'uniform float U,par,sky;','uniform float U,par,sky,wide;'),'mod(p.x-par+360.,360.)','mod(p.x-par+wide,wide)'),
    planet:swap(swap(asset('planet.frag'),'log2(57.*px/C.z)','log2(228.*px/C.z)'),'textureLod(A,w,3.1)','textureLod(A,w,5.1)')};
  await b.run(`window.SKY=(${page.toString()})(${JSON.stringify(G)});1`);
  return b.run('SKY.gpu');
}

/* Runs in the page. */
function page(G){
  const cv=document.createElement('canvas'),g=cv.getContext('webgl2',{antialias:false,preserveDrawingBuffer:true});if(!g||!g.getExtension('EXT_color_buffer_float'))throw Error('This browser cannot draw the hole');g.getExtension('OES_texture_float_linear');
  const dbg=g.getExtension('WEBGL_debug_renderer_info'),gpu=g.getParameter(dbg?dbg.UNMASKED_RENDERER_WEBGL:g.RENDERER);
  const VS='#version 300 es\nin vec2 p;void main(){gl_Position=vec4(p,0.,1.);}';
  const prog=(v,f)=>{const p=g.createProgram();for(const[t,s]of[[g.VERTEX_SHADER,v],[g.FRAGMENT_SHADER,f]]){const o=g.createShader(t);g.shaderSource(o,s);g.compileShader(o);if(!g.getShaderParameter(o,g.COMPILE_STATUS))throw Error(g.getShaderInfoLog(o)+s.slice(0,200));g.attachShader(p,o);}g.bindAttribLocation(p,0,'p');g.linkProgram(p);if(!g.getProgramParameter(p,g.LINK_STATUS))throw Error(g.getProgramInfoLog(p));const at={};return{p,u:n=>n in at?at[n]:at[n]=g.getUniformLocation(p,n)};};
  const P={noise:prog(G.vert,G.noise),surface:prog(G.vert,G.surface),cloud:prog(G.vert,G.cloud),strip:prog(G.stripV,G.strip),stars:prog(G.starsV,G.stars),show:prog(G.quad,G.show),planet:prog(G.planetV,G.planet),
    plain:prog(G.vert,'#version 300 es\nprecision highp float;in vec2 uv;uniform sampler2D P;uniform float a;out vec4 O;void main(){O=vec4(texture(P,uv).rgb*a,0.);}'),
    // A soft warm light, wide and round: colour, middle, reach.
    glow:prog(G.vert,'#version 300 es\nprecision highp float;in vec2 uv;uniform vec2 V;uniform vec4 G;uniform vec3 C;out vec4 O;void main(){vec2 s=vec2(uv.x,1.-uv.y)*V*2.,d=(s-G.xy)/G.zw;O=vec4(C*exp(-dot(d,d)*2.2),0.);}'),
    // Shrinks the big picture with a smooth filter, then goes to 8 bits with fine noise, so soft glows get no steps.
    last:prog(VS,'#version 300 es\nprecision highp float;uniform sampler2D S;uniform int k;uniform vec2 R;uniform float vig;out vec4 O;uint q(uint x){x^=x>>16;x*=0x7feb352dU;x^=x>>15;x*=0x846ca68bU;x^=x>>16;return x;}float r(uint i){return float(q(uint(gl_FragCoord.x)+uint(gl_FragCoord.y)*4099U+i*77777777U)>>8)/16777216.;}'+
      'void main(){vec2 c=gl_FragCoord.xy*float(k);vec3 s=vec3(0.);float W=0.;int m=k+k/2;for(int j=-m;j<m;j++)for(int i=-m;i<m;i++){vec2 o=vec2(float(i),float(j))+.5;vec2 a=abs(o)/float(k);float w=max(0.,1.-smoothstep(0.,1.,a.x/1.15))*max(0.,1.-smoothstep(0.,1.,a.y/1.15));ivec2 t=clamp(ivec2(floor(c+o)),ivec2(0),ivec2(R)*k-1);s+=min(texelFetch(S,t,0).rgb,vec3(1.))*w;W+=w;}s/=W;'+
      'O=vec4(s+(vec3(r(1U),r(2U),r(3U))-vec3(r(4U),r(5U),r(6U)))/255.,1.);}')};
  const quad=g.createBuffer(),dyn=g.createBuffer(),fb=g.createFramebuffer();g.bindBuffer(g.ARRAY_BUFFER,quad);g.bufferData(g.ARRAY_BUFFER,new Float32Array([-1,-1,1,-1,-1,1,1,1]),g.STATIC_DRAW);g.enableVertexAttribArray(0);
  const square=()=>{g.bindBuffer(g.ARRAY_BUFFER,quad);g.vertexAttribPointer(0,2,g.FLOAT,false,0,0);},go=()=>g.drawArrays(g.TRIANGLE_STRIP,0,4);
  const tex=(unit,w,h,inn,type,filter,wrap)=>{const t=g.createTexture();g.activeTexture(g.TEXTURE0+unit);g.bindTexture(g.TEXTURE_2D,t);g.texImage2D(g.TEXTURE_2D,0,inn,w,h,0,g.RGBA,type,null);for(const k of[g.TEXTURE_MIN_FILTER,g.TEXTURE_MAG_FILTER])g.texParameteri(g.TEXTURE_2D,k,filter);for(const k of[g.TEXTURE_WRAP_S,g.TEXTURE_WRAP_T])g.texParameteri(g.TEXTURE_2D,k,wrap);return t;};
  const into=(...t)=>{g.bindFramebuffer(g.FRAMEBUFFER,fb);for(let i=0;i<2;i++)g.framebufferTexture2D(g.FRAMEBUFFER,g.COLOR_ATTACHMENT0+i,g.TEXTURE_2D,t[i]||null,0);g.drawBuffers(t.map((_,i)=>g.COLOR_ATTACHMENT0+i));};
  const T={noise:tex(2,256,256,g.RGBA8,g.UNSIGNED_BYTE,g.LINEAR,g.REPEAT)};g.disable(g.BLEND);g.disable(g.DITHER);square();into(T.noise);g.viewport(0,0,256,256);g.useProgram(P.noise.p);go();
  let N=0;const light=n=>{if(N==n)return;for(const k of['A','B','hole'])if(T[k])g.deleteTexture(T[k]);T.A=tex(0,n,n,g.RGBA32F,g.FLOAT,g.NEAREST,g.CLAMP_TO_EDGE);T.B=tex(1,n,n,g.RGBA32F,g.FLOAT,g.NEAREST,g.CLAMP_TO_EDGE);T.hole=tex(3,n,n,g.RGBA16F,g.HALF_FLOAT,g.LINEAR,g.CLAMP_TO_EDGE);
    g.activeTexture(g.TEXTURE3);g.generateMipmap(g.TEXTURE_2D);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.LINEAR_MIPMAP_LINEAR);
    const m=prog(VS,G.map.replace('layout(location=2)out vec4 C;','vec4 C;'));square();g.disable(g.BLEND);into(T.A,T.B);g.viewport(0,0,n,n);g.useProgram(m.p);g.uniform2f(m.u('R'),n,n);g.enable(g.SCISSOR_TEST);
    /* In small pieces, so the graphics chip never works too long at once. */
    for(let y=0;y<n;y+=128)for(let x=0;x<n;x+=128){g.scissor(x,y,128,128);go();g.finish();}g.disable(g.SCISSOR_TEST);
    g.deleteProgram(m.p);P.hole=prog(G.vert,G.hole.replace('HALF',n/2+'.'));N=n;};
  /* Orange and blue, as in Style.java. */
  const K=[[.75,.11,.02,1,.42,.12,1,.9,.76],[.03,.1,.7,.1,.48,1,.8,.94,1]],ACC=[[1,.698,.478],[.549,.784,1]];
  const TAU=6.2831853,KY=.85,PK=.26,RO=.2,AF=Math.atan2(1,KY*Math.tan(RO));
  const hex=s=>[0,2,4].map(i=>parseInt(s.substr(i,2),16)/255);
  /* The planets of the design, and plain symbols (Tabler icons, MIT licence), no company's logo. */
  const f=p=>'<g fill="COLOUR">'+p.map(d=>'<path d="'+d+'"/>').join('')+'</g>';
  const LOOK={calculator:[2,'5d6b7a','9aa9b8','dfe9f2','9fc4e8'],calendar:[1,'7a2e1d','c4572f','f0c09a','ff9a6a',0,'#fff3e6'],camera:[2,'1f2738','47567a','7fe3ff','6fd0ff',0,'#e6f8ff'],clock:[0,'8a5a1e','e0aa4e','fff0c2','ffd27a',1,'#fff6df'],folder:[0,'8c4a2a','e3a873','fbe6cc','ffbe8a',0,'#fff4e0'],photo:[3,'3b1d6e','b04bd8','ffb3ec','d08bff',0,'#ffe6fb'],mail:[2,'3f6fa8','a9d0ee','ffffff','a6d6ff',0,'#fff'],place:[1,'0d5a5a','4fae62','e6e0a8','79e0b0',0,'#ff8b7a'],message:[0,'0e6a62','4cc9ae','d6fff0','74f0d4',0,'#f2fffb'],music:[0,'3a2a86','8f74ea','e6dbff','a995ff',1,'#f1ebff'],notes:[3,'8a6420','e3bd5e','fff3c7','ffdc8a',0,'#fff7dc'],phone:[3,'14602f','46c070','d8ffd9','7bf0a0',0,'#eafff0'],cloud:[3,'1b4fae','5fa8f0','ffffff','8cc8ff',0,'#fff']},NAMES=Object.keys(LOOK);
  const SIGN={
    phone:f(['M9 3a1 1 0 0 1 .877 .519l.051 .11l2 5a1 1 0 0 1 -.313 1.16l-.1 .068l-1.674 1.004l.063 .103a10 10 0 0 0 3.132 3.132l.102 .062l1.005 -1.672a1 1 0 0 1 1.113 -.453l.115 .039l5 2a1 1 0 0 1 .622 .807l.007 .121v4c0 1.657 -1.343 3 -3.06 2.998c-8.579 -.521 -15.418 -7.36 -15.94 -15.998a3 3 0 0 1 2.824 -2.995l.176 -.005h4z']),
    camera:f(['M15 3a2 2 0 0 1 1.995 1.85l.005 .15a1 1 0 0 0 .883 .993l.117 .007h1a3 3 0 0 1 2.995 2.824l.005 .176v9a3 3 0 0 1 -2.824 2.995l-.176 .005h-14a3 3 0 0 1 -2.995 -2.824l-.005 -.176v-9a3 3 0 0 1 2.824 -2.995l.176 -.005h1a1 1 0 0 0 1 -1a2 2 0 0 1 1.85 -1.995l.15 -.005h6zm-3 7a3 3 0 0 0 -2.985 2.698l-.011 .152l-.004 .15l.004 .15a3 3 0 1 0 2.996 -3.15z']),
    mail:f(['M22 7.535v9.465a3 3 0 0 1 -2.824 2.995l-.176 .005h-14a3 3 0 0 1 -2.995 -2.824l-.005 -.176v-9.465l9.445 6.297l.116 .066a1 1 0 0 0 .878 0l.116 -.066l9.445 -6.297z','M19 4c1.08 0 2.027 .57 2.555 1.427l-9.555 6.37l-9.555 -6.37a2.999 2.999 0 0 1 2.354 -1.42l.201 -.007h14z']),
    photo:f(['M8.813 11.612c.457 -.38 .918 -.38 1.386 .011l.108 .098l4.986 4.986l.094 .083a1 1 0 0 0 1.403 -1.403l-.083 -.094l-1.292 -1.293l.292 -.293l.106 -.095c.457 -.38 .918 -.38 1.386 .011l.108 .098l4.674 4.675a4 4 0 0 1 -3.775 3.599l-.206 .005h-12a4 4 0 0 1 -3.98 -3.603l6.687 -6.69l.106 -.095zm9.187 -9.612a4 4 0 0 1 3.995 3.8l.005 .2v9.585l-3.293 -3.292l-.15 -.137c-1.256 -1.095 -2.85 -1.097 -4.096 -.017l-.154 .14l-.307 .306l-2.293 -2.292l-.15 -.137c-1.256 -1.095 -2.85 -1.097 -4.096 -.017l-.154 .14l-5.307 5.306v-9.585a4 4 0 0 1 3.8 -3.995l.2 -.005h12zm-2.99 5l-.127 .007a1 1 0 0 0 0 1.986l.117 .007l.127 -.007a1 1 0 0 0 0 -1.986l-.117 -.007z']),
    clock:f(['M17 3.34a10 10 0 1 1 -14.995 8.984l-.005 -.324l.005 -.324a10 10 0 0 1 14.995 -8.336zm-5 2.66a1 1 0 0 0 -.993 .883l-.007 .117v5l.009 .131a1 1 0 0 0 .197 .477l.087 .1l3 3l.094 .082a1 1 0 0 0 1.226 0l.094 -.083l.083 -.094a1 1 0 0 0 0 -1.226l-.083 -.094l-2.707 -2.708v-4.585l-.007 -.117a1 1 0 0 0 -.993 -.883z']),
    cloud:f(['M10.04 4.305c2.195 -.667 4.615 -.224 6.36 1.176c1.386 1.108 2.188 2.686 2.252 4.34l.003 .212l.091 .003c2.3 .107 4.143 1.961 4.25 4.27l.004 .211c0 2.407 -1.885 4.372 -4.255 4.482l-.21 .005h-11.878l-.222 -.008c-2.94 -.11 -5.317 -2.399 -5.43 -5.263l-.005 -.216c0 -2.747 2.08 -5.01 4.784 -5.417l.114 -.016l.07 -.181c.663 -1.62 2.056 -2.906 3.829 -3.518l.244 -.08z']),
    message:f(['M5.821 4.91c3.899 -2.765 9.468 -2.539 13.073 .535c3.667 3.129 4.168 8.238 1.152 11.898c-2.841 3.447 -7.965 4.583 -12.231 2.805l-.233 -.101l-4.374 .931a1 1 0 0 1 -1.15 -1.25l1.15 -3.45l-.022 -.037c-2.21 -3.747 -1.209 -8.391 2.413 -11.119z']),
    music:f(['M9 17.500a3 3 0 1 1-2-2.830V5.200a1 1 0 0 1 .8-.980l10-2a1 1 0 0 1 1.200.980V15.500a3 3 0 1 1-2-2.830V7.400l-8 1.600z']),
    calendar:f(['M16 2a1 1 0 0 1 .993 .883l.007 .117v1h1a3 3 0 0 1 2.995 2.824l.005 .176v12a3 3 0 0 1 -2.824 2.995l-.176 .005h-12a3 3 0 0 1 -2.995 -2.824l-.005 -.176v-12a3 3 0 0 1 2.824 -2.995l.176 -.005h1v-1a1 1 0 0 1 1.993 -.117l.007 .117v1h6v-1a1 1 0 0 1 1 -1zm3 7h-14v9.625c0 .705 .386 1.286 .883 1.366l.117 .009h12c.513 0 .936 -.53 .993 -1.215l.007 -.16v-9.625z'])};
  let planets=false;const dress=async()=>{if(planets)return;planets=true;const s=1024;T.surf=tex(5,s*4,s*4,g.RGBA8,g.UNSIGNED_BYTE,g.LINEAR,g.CLAMP_TO_EDGE);g.disable(g.BLEND);square();into(T.surf);g.useProgram(P.surface.p);
    NAMES.forEach((k,i)=>{const l=LOOK[k];g.viewport(i%4*s,(i>>2)*s/2,s,s/2);['c0','c1','c2'].forEach((n,j)=>g.uniform3fv(P.surface.u(n),hex(l[1+j])));g.uniform2f(P.surface.u('M'),l[0],i+1);go();});
    const at=document.createElement('canvas');at.width=at.height=4096;const c=at.getContext('2d');for(const k in SIGN){const i=NAMES.indexOf(k),m=new Image();m.src='data:image/svg+xml,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="344" height="344" viewBox="0 0 24 24">'+SIGN[k].replace('COLOUR',LOOK[k][6])+'</svg>');await m.decode();c.drawImage(m,i%8*512+84,(i>>3)*512+84,344,344);}
    T.logo=tex(6,4096,4096,g.RGBA8,g.UNSIGNED_BYTE,g.LINEAR,g.CLAMP_TO_EDGE);g.pixelStorei(g.UNPACK_PREMULTIPLY_ALPHA_WEBGL,true);g.texImage2D(g.TEXTURE_2D,0,g.RGBA8,g.RGBA,g.UNSIGNED_BYTE,at);g.pixelStorei(g.UNPACK_PREMULTIPLY_ALPHA_WEBGL,false);g.generateMipmap(g.TEXTURE_2D);g.texParameteri(g.TEXTURE_2D,g.TEXTURE_MIN_FILTER,g.LINEAR_MIPMAP_LINEAR);};
  const ringScale=z=>Math.min(1,z/225)*Math.pow(Math.max(1,z/225),.7),wrap=d=>Math.atan2(Math.sin(d),Math.cos(d)),smooth=v=>{v=Math.max(0,Math.min(1,v));return v*v*(3-2*v);};
  const rnd=s=>()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296;};

  /* o: w h (pixels) k (how many times bigger it is drawn first) U (pixels per unit; the phone screen is 360 units wide)
     hole {x y z T charge glow peek uni} stars {n sky seed} ring {x y s ky turn} planets [{t a}] or [{t x y r}] glows [{x y rx ry c}] neb {a x y u} */
  async function draw(o){
    const k=o.k||3,W=o.w*k,H=o.h*k,U=o.U*k,vx=o.w/o.U/2,vy=o.h/o.U/2,h=o.hole,uni=h?.uni||0,col=new Float32Array(K[uni]),acc=ACC[uni],R=o.ring;if(Math.max(W,H)>g.getParameter(g.MAX_TEXTURE_SIZE))throw Error('Too big for this graphics chip');
    if(h)light(o.map||2048);if(o.planets?.length)await dress();
    g.disable(g.BLEND);square();
    if(h){into(T.hole);g.viewport(0,0,N,N);const p=P.hole;g.useProgram(p.p);['A','B','N'].forEach((n,i)=>g.uniform1i(p.u(n),i));g.uniform1f(p.u('T'),h.T);g.uniform1f(p.u('charge'),h.charge??.82);g.uniform1f(p.u('glow'),h.glow??1);g.uniform3fv(p.u('K[0]'),col);go();g.activeTexture(g.TEXTURE3);g.bindTexture(g.TEXTURE_2D,T.hole);g.generateMipmap(g.TEXTURE_2D);}
    const cloud=(u,w,hh,r)=>{const t=tex(4,w,hh,g.RGBA16F,g.HALF_FLOAT,g.LINEAR,g.CLAMP_TO_EDGE);into(t);g.viewport(0,0,w,hh);const p=P.cloud;g.useProgram(p.p);g.uniform1i(p.u('N'),2);g.uniform4f(p.u('R'),...r);g.uniform1f(p.u('u'),u);go();return t;};
    const veil=o.neb?cloud(o.neb.u||0,Math.round(W/2),Math.round(H/2),[vx*2/(o.neb.s||1),vy*2/(o.neb.s||1),o.neb.x||0,o.neb.y||0]):null,inside=h?cloud(1-uni,1024,1024,[90,90,135,355]):null;
    const big=tex(7,W,H,g.RGBA16F,g.HALF_FLOAT,g.NEAREST,g.CLAMP_TO_EDGE);into(big);g.viewport(0,0,W,H);g.clearColor(...(o.back||[.012,.008,.008]),1);g.clear(g.COLOR_BUFFER_BIT);g.enable(g.BLEND);g.blendFunc(g.ONE,g.ONE_MINUS_SRC_ALPHA);
    const bind=(u,t)=>{g.activeTexture(g.TEXTURE0+u);g.bindTexture(g.TEXTURE_2D,t);};
    if(veil){bind(4,veil);g.useProgram(P.plain.p);g.uniform1i(P.plain.u('P'),4);g.uniform1f(P.plain.u('a'),o.neb.a);go();}
    for(const G_ of o.glows||[]){g.useProgram(P.glow.p);g.uniform2f(P.glow.u('V'),vx,vy);g.uniform4f(P.glow.u('G'),G_.x,G_.y,G_.rx,G_.ry);g.uniform3fv(P.glow.u('C'),G_.c);go();}
    const dots=(d,at,sky,c,solid,U_)=>{const p=P.stars;g.useProgram(p.p);g.uniform4f(p.u('H'),...at,0);g.uniform2f(p.u('V'),vx,vy);g.uniform4fv(p.u('W[0]'),new Float32Array(12));g.uniform1f(p.u('U'),U_);g.uniform1f(p.u('par'),0);g.uniform1f(p.u('wide'),vx*2);g.uniform1f(p.u('sky'),sky);g.uniform3fv(p.u('C'),c);g.uniform1f(p.u('solid'),solid);g.bindBuffer(g.ARRAY_BUFFER,dyn);g.bufferData(g.ARRAY_BUFFER,new Float32Array(d),g.STREAM_DRAW);g.vertexAttribPointer(0,4,g.FLOAT,false,0,0);g.drawArrays(g.POINTS,0,d.length/4);};
    if(o.stars){const r=rnd(o.stars.seed||11),n=Math.round(520/(360*800)*vx*vy*4*(o.stars.n||1)),d=[];for(let i=0;i<n;i++){const x=r()*vx*2,y=r()*vy*2,z=(.6+r()*1.1)*(o.stars.size||1),q=r();if((o.stars.not||[]).some(b=>x>b[0]&&x<b[2]&&y>b[1]&&y<b[3]&&q>.45))continue;d.push(x,y,z,.12+.75*q*q*q);}dots(d,h?[h.x,h.y,h.z]:[0,-9000,0],o.stars.sky??1,[1,.95,.9],0,U);}
    if(h){square();bind(4,inside);const p=P.show;g.useProgram(p.p);g.uniform1i(p.u('S'),3);g.uniform1i(p.u('Q'),4);g.uniform4f(p.u('H'),h.x,h.y,h.z,0);g.uniform2f(p.u('V'),vx,vy);g.uniform1f(p.u('glow'),h.glow??1);g.uniform1f(p.u('peek'),h.peek??.5);g.uniform1f(p.u('fade'),1);g.uniform3fv(p.u('K[0]'),col);go();}
    if(R){const ky=R.ky||KY,ro=R.turn??RO,c=Math.cos(ro),s=Math.sin(ro),ss=R.s||ringScale(h.z),sx=R.sx||1,cx=R.x??h.x,cy=R.y??h.y+5;
      const pt=(a,m)=>{const q=1/(1-PK*Math.sin(a)),x=134*sx*m*Math.cos(a)*q,y=134*m*ky*Math.sin(a)*q;return[cx+(x*c-y*s)*ss,cy+(x*s+y*c)*ss,q];};
      const n=361,pts=Array.from({length:n},(_,i)=>pt(i*TAU/360,1)),d=[];for(const side of[-1,1])for(let i=0;i<n;i++){const a=pts[(i-1+360)%360],b=pts[(i+1)%360],dx=b[0]-a[0],dy=b[1]-a[1],l=Math.hypot(dx,dy)||1,e=(Math.sin(i*TAU/360)+1)/2,w=side*(((.6+e*1.1)*.5+.55))*(R.thick||1);d.push(pts[i][0],pts[i][1],(.09+.34*e*e)*(R.a??1),pts[i][0]-dy/l*w,pts[i][1]+dx/l*w,0);}
      g.useProgram(P.strip.p);g.uniform2f(P.strip.u('V'),vx,vy);g.uniform3f(P.strip.u('C'),1,.941,.894);g.bindBuffer(g.ARRAY_BUFFER,dyn);g.bufferData(g.ARRAY_BUFFER,new Float32Array(d),g.STREAM_DRAW);g.vertexAttribPointer(0,3,g.FLOAT,false,0,0);g.drawArrays(g.TRIANGLE_STRIP,0,n*2);g.drawArrays(g.TRIANGLE_STRIP,n*2,n*2);
      const r=rnd(7),e=[];for(let i=0;i<(R.dust??150);i++){const a=r()*TAU,m=1+(r()-.5)*(r()<.7?.13:.34),y=(r()-.5)*9,z=.4+r()*.9,q=(Math.sin(a)+1)/2,A=pt(a,m);e.push(A[0],A[1]+y*A[2]*ss,z*(.5+.75*q)*1.25,.1+.6*q);}
      dots(e,[0,-9000,0],R.a??1,acc.map(v=>1+(v-1)*.6),0,U*2);
      o.planets=(o.planets||[]).map(b=>{if(b.a===undefined)return b;const a=b.a+AF,A=pt(a,1),sn=Math.sin(a),lap=Math.abs(wrap(b.a+2.618));return{sn,x:A[0],y:A[1],r:22*A[2]*(1+.24*Math.pow(Math.max(0,Math.cos(b.a)),18))*(.45+.55*Math.min(1,ss))*Math.max(1,Math.pow(ss,.6))*(b.big||1)*(R.big||1),icon:smooth((Math.cos(b.a)+.25)/.55),dim:(.58+.42*(sn+1)/2)*(.06+.94*smooth(lap/.34)),...b};});}
    if(o.planets?.length){square();bind(5,T.surf);bind(6,T.logo);const p=P.planet;g.useProgram(p.p);g.uniform1i(p.u('A'),6);g.uniform1i(p.u('B'),5);g.uniform1i(p.u('N'),2);g.uniform3f(p.u('V'),vx,vy,1);g.uniform1f(p.u('px'),1.1/U);
      for(const b of[...o.planets].sort((a,b)=>(a.sn||0)-(b.sn||0))){const i=NAMES.indexOf(b.t),l=LOOK[b.t],lx=(o.sun?.[0]??h.x)-b.x,ly=(o.sun?.[1]??h.y)-b.y,m=Math.max(1,Math.hypot(lx,ly)),fr=b.front||.62,w=Math.min(1,m/60),q=Math.hypot(w,fr);g.uniform4f(p.u('C'),b.x,b.y,b.r,1);g.uniform3f(p.u('Q'),0,1,1);['c1','c2','c3'].forEach((n,j)=>g.uniform3fv(p.u(n),hex(l[2+j])));g.uniform3f(p.u('L'),lx/m*w/q,ly/m*w/q,fr/q);g.uniform4f(p.u('M'),i%4,i>>2,(b.turn??i)%TAU,l[5]&&b.ring!==0?1:0);g.uniform4f(p.u('I'),i%8,i>>3,SIGN[b.t]&&b.sign!==0?b.icon??1:0,b.dim??1);go();}}
    g.disable(g.BLEND);square();const out=tex(8,o.w,o.h,g.RGBA8,g.UNSIGNED_BYTE,g.NEAREST,g.CLAMP_TO_EDGE);into(out);g.viewport(0,0,o.w,o.h);bind(7,big);g.useProgram(P.last.p);g.uniform1i(P.last.u('S'),7);g.uniform1i(P.last.u('k'),k);g.uniform2f(P.last.u('R'),o.w,o.h);
    /* Row by row again for the same reason. */
    g.enable(g.SCISSOR_TEST);for(let y=0;y<o.h;y+=128){g.scissor(0,y,o.w,128);go();g.finish();}g.disable(g.SCISSOR_TEST);
    const d=new Uint8Array(o.w*o.h*4);g.readPixels(0,0,o.w,o.h,g.RGBA,g.UNSIGNED_BYTE,d);for(const t of[big,out,veil,inside])if(t)g.deleteTexture(t);const e=g.getError();if(e)throw Error('Graphics error '+e);
    const c=document.createElement('canvas');c.width=o.w;c.height=o.h;const x=c.getContext('2d',{willReadFrequently:true}),im=x.createImageData(o.w,o.h);for(let y=0;y<o.h;y++)im.data.set(d.subarray((o.h-1-y)*o.w*4,(o.h-y)*o.w*4),y*o.w*4);x.putImageData(im,0,0);return{c,x,planets:o.planets};
  }
  /* The finished picture as text, to carry it out of the page. */
  const pixels=x=>{const d=x.getImageData(0,0,x.canvas.width,x.canvas.height).data;let s='';for(let i=0;i<d.length;i+=32766)s+=btoa(String.fromCharCode(...d.subarray(i,i+32766)));return s;};
  return{draw,pixels,gpu,mapOf:n=>{light(n);into(T.A,T.B);const o=[];for(let i=0;i<2;i++){g.readBuffer(g.COLOR_ATTACHMENT0+i);const d=new Float32Array(n*n*4);g.readPixels(0,0,n,n,g.RGBA,g.FLOAT,d);o.push(d);}return o;}};
}
