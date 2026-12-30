#version 300 es
precision highp float;in vec2 uv;uniform sampler2D P;uniform vec4 H;uniform vec2 V;uniform vec4 S;uniform vec2 C;uniform vec4 W[3];out vec4 O;
/* The picture bends round the hole, like light would, and rings run over it. It gets darker behind the words and round the hole, and soft and dim when Home isn't in front.
   S: how much behind the clock and the names, how much Home shows, unused. C: the middle of the hole at rest, its size at rest. */
void main(){vec2 s=vec2(uv.x,1.-uv.y)*2.*V,e=s-H.xy;float r=length(e)/(H.z*.5),r2=max(dot(e,e),1.),E=H.z*.2;vec2 dp=vec2(0.);float lw=0.;
for(int i=0;i<3;i++)if(W[i].w>0.){vec2 w=s-W[i].xy;float l=length(w),z=(l-W[i].z*430.)/27.,k=exp(-z*z)*W[i].w*exp(-W[i].z*2.1);dp+=w/max(l,1.)*k*z*-1.4+w/max(l,1.)*k;lw+=k;}
vec2 u=(s-dp*22.-e*E*E/r2)/(2.*V);float hm=S.z,bl=(1.-hm)*mix(.5,1.,max(smoothstep(.5,.12,u.y),smoothstep(.5,.88,u.y)));vec3 c=textureLod(P,u,0.).rgb;
if(bl>.01){float l=bl*4.6,o=pow(2.,l)*.7/512.;vec3 m=vec3(0.);for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)m+=textureLod(P,u+vec2(float(i),float(j)*.5)*o,l).rgb;c=m/9.;}
float t=smoothstep(330.,190.,s.y-V.y+C.x)*hm,b=smoothstep(C.y-120.,C.y+14.,s.y)*hm;c*=mix(vec3(1.),S.x*vec3(1.,.98,1.05),t)*mix(vec3(1.),S.y*vec3(1.,.98,1.05),b);
O=vec4(c*mix(.08,1.,smoothstep(.4,1.,r))*mix(.13,1.,hm)*(1.+lw*1.5),1.);}
