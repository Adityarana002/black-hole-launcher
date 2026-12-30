#version 300 es
precision highp float;uniform sampler2D A,B,N;uniform float T,charge,glow;uniform vec3 K[3];out vec4 O;
float n(vec2 p){vec2 i=floor(p),f=p-i;f=f*f*(3.-2.*f);return texture(N,(i+f+.5)/256.).r;}
float st(float a,vec2 e){float k=7./a-T;float c=cos(k),s=sin(k);vec2 q=vec2(c*e.x-s*e.y,s*e.x+c*e.y);k=7./a-T*1.6;c=cos(k);s=sin(k);vec2 w=vec2(c*e.x-s*e.y,s*e.x+c*e.y);
return .42*n(vec2(a*2.6,q.x*1.8+5.))+.32*n(vec2(a*7.,q.y*2.1+9.))+.2*n(vec2(a*17.,w.x*2.+3.))+.1*n(vec2(a*34.,w.y+1.));}
void add(vec2 m,float edge,inout vec3 c,inout float al){float a=length(m);if(a<1.||a>=edge||al<.02)return;vec2 e=m/a;float f=smoothstep(2.4,2.9,a)*pow(max(1.-(a-2.4)/(edge-2.4),0.),1.7),d=1.-.7*e.x,k=pow(st(a,e)*1.25,1.7),t=clamp(f*d*1.15,0.,1.)*mix(.55,1.,smoothstep(.05,.45,charge));
vec3 x=mix(K[0],K[1],smoothstep(0.,.45,t));x=mix(x,K[2],smoothstep(.4,1.,t));c+=al*x*f*k*d*4.2*glow;al*=1.-clamp(f*k*1.3,0.,.85);}
void main(){ivec2 t=ivec2(gl_FragCoord.xy);vec4 a=texelFetch(A,t,0),b=texelFetch(B,t,0);if(a.x==0.&&a.y==0.&&b.z<.5){O=vec4(0.,0.,0.,1.);return;}
float edge=mix(3.7,8.8,sqrt(charge));vec3 c=vec3(0.);float al=1.;add(a.xy,edge,c,al);{float k0=al;vec3 c0=c;vec2 g=fwidth(a.zw);add(a.zw,edge,c,al);float ok=1.-smoothstep(1.2,3.,length(g))*smoothstep(.302,.29,length(gl_FragCoord.xy/192.-1.));c=mix(c0,c,ok);al=mix(k0,al,ok);}al*=1.-step(.5,b.z);O=vec4(1.-exp(-c*1.4),al);}
