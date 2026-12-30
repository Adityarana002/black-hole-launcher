#version 300 es
precision highp float;in vec2 v;uniform vec4 C;uniform vec3 c1,c2,c3,L;uniform vec4 M;uniform vec4 I;uniform sampler2D A,B,N;uniform float px;out vec4 O;
/* A: logos, 8 by 8. B: planet surfaces, 4 by 8. M: surface cell x y, turn, ring. I: logo cell x y, logo strength, brightness. */
void main(){float d=length(v),aa=px/C.z;if(d>1.99)discard;vec3 col=vec3(0.);float al=0.;vec2 q=mat2(.94,-.34,.34,.94)*v;float rg=0.;vec3 rc=vec3(0.);
if(M.w>.5){float rr=length(vec2(q.x,q.y/.27));rg=smoothstep(1.32,1.4,rr)*smoothstep(1.98,1.88,rr)*(.35+.65*texture(N,vec2(rr*15./256.,.3)).r)*(1.-.8*smoothstep(1.68,1.7,rr)*smoothstep(1.76,1.74,rr));rc=mix(c1,c2,.5)*(.45+.6*max(0.,dot(normalize(vec3(v,.2)),-L)*-.5+.5));}
if(rg>0.&&q.y<=0.){col=rc*rg*.8;al=rg*.8;}
if(d>=1.-aa)col+=c3*exp(-max(d-1.,0.)*7.)*.38*smoothstep(-.35,.9,dot(v/max(d,.01),L.xy))*step(1.,d)*smoothstep(1.75,1.2,d)*(1.-al);
float cov=smoothstep(1.+aa,1.-aa,d);if(cov>0.){float z=sqrt(max(0.,1.-d*d));vec3 m=vec3(v,z);float li=smoothstep(-.3,1.,dot(m,L));m.xy=mat2(.95,-.31,.31,.95)*m.xy;float a=M.z,ca=cos(a),sa=sin(a);m.xz=mat2(ca,sa,-sa,ca)*m.xz;
vec2 g=vec2(atan(m.x,m.z)*.15915494+.5,asin(clamp(m.y,-1.,1.))*.31830989+.5);g=clamp(g,vec2(.002,.004),vec2(.998,.996));vec3 c=texture(B,(M.xy+g)*vec2(.25,.125)).rgb*(.13+1.05*li);c+=c3*pow(1.-z,2.6)*(.1+.95*li)*.8;c*=mix(.72,1.,smoothstep(0.,.55,z));
if(M.w>.5){float sh=length(vec2(q.x,(q.y+.32)/.27));c*=1.-.35*smoothstep(1.3,1.4,sh)*smoothstep(1.98,1.9,sh)*step(-.32,q.y);}
/* The logo follows the round surface and is cut into it: the wall nearest the light is in shadow, the far wall catches it. */
if(I.z>0.&&d<.99){vec2 u=v*asin(min(d,.999))/max(d,.001)*.446+.5;if(u.x>.02&&u.x<.98&&u.y>.02&&u.y<.98){vec2 w=(I.xy+u)*.125,e=normalize(L.xy+vec2(1e-4))*max(.024,.62*px/C.z)*.125;float ld=max(0.,log2(57.*px/C.z));vec4 k=textureLod(A,w,ld);float s=textureLod(A,w,3.1).a*smoothstep(.95,.6,d),f=k.a,t=textureLod(A,w+e,ld).a,b=textureLod(A,w-e,ld).a;vec3 fl=k.rgb/max(f,.004)*(.4+.74*li);fl=mix(fl,fl*(.55+1.1*c),.3);fl*=1.-.7*(1.-t);fl+=(vec3(.5)+c3*.3)*(1.-b)*li;
c*=1.-min(.46,s*1.5)*I.z*(1.-f);c*=1.-.4*b*(1.-f)*I.z;c+=c3*.34*t*(1.-f)*li*I.z;c=mix(c,min(fl,vec3(1.)),f*I.z);}}
col=mix(col,c,cov);al=mix(al,1.,cov);}
if(rg>0.&&q.y>0.){col=mix(col,rc,rg*.8);al=mix(al,1.,rg*.8);}
O=vec4(col*I.w,al)*C.w;}
