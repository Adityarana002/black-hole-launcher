// Works out once how gravity bends the light, and saves it. The phone only looks it up.
import fs from 'fs';const N=+process.argv[2]||384,F=new Float32Array(1),I=new Int32Array(F.buffer);
const half=v=>{F[0]=v;const x=I[0],s=(x>>16)&0x8000;let e=((x>>23)&255)-112,m=(x>>12)&0x7ff;if(e<=0)return s;m=(m+1)>>1;if(m&0x400){m=0;e++;}return s|(e<<10)|m;};
const A=new Uint16Array(N*N*4),B=new Uint16Array(N*N*4),ca=Math.cos(.314),sa=Math.sin(.314),cb=Math.cos(-.165),sb=Math.sin(-.165);
for(let j=0;j<N;j++)for(let i=0;i<N;i++){const u0=(i+.5-N/2)/N*2,v0=(j+.5-N/2)/N*2;
 // GLSL mat2(c,s,-s,c)*u with columns (c,s),(-s,c)
 const ux=ca*u0-sa*v0,uy=sa*u0+ca*v0;let p=[0,2.5,15],l=Math.hypot(ux*.62,uy*.62,1),v=[ux*.62/l,uy*.62/l,-1/l];{const y=v[1],z=v[2];v[1]=cb*y-sb*z;v[2]=sb*y+cb*z;}
 const L=[p[1]*v[2]-p[2]*v[1],p[2]*v[0]-p[0]*v[2],p[0]*v[1]-p[1]*v[0]],h=L[0]**2+L[1]**2+L[2]**2,hit=[];let inn=0;
 for(let k=0;k<900;k++){const r=Math.hypot(...p);if(r<1){inn=1;break;}if(r>24)break;const s=.022+.015*Math.max(r-2,0),q=[...p],f=-1.5*h/r**5*s;for(let c=0;c<3;c++)v[c]+=f*p[c];for(let c=0;c<3;c++)p[c]+=v[c]*s;
  if(q[1]*p[1]<0){const t=q[1]/(q[1]-p[1]),x=q[0]+(p[0]-q[0])*t,z=q[2]+(p[2]-q[2])*t,d=Math.hypot(x,z);if(d>2.3&&d<9.2&&hit.length<3)hit.push([x,z]);}}
 const o=(j*N+i)*4,[a,b,c]=hit;if(a){A[o]=half(a[0]);A[o+1]=half(a[1]);}if(b){A[o+2]=half(b[0]);A[o+3]=half(b[1]);}if(c){B[o]=half(c[0]);B[o+1]=half(c[1]);}B[o+2]=half(inn);}
fs.writeFileSync(process.argv[3],Buffer.concat([Buffer.from(A.buffer),Buffer.from(B.buffer)]));console.log(N,'done');
