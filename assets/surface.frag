#version 300 es
precision highp float;in vec2 uv;uniform vec3 c0,c1,c2;uniform vec2 M;out vec4 O;
float h(vec3 p){p=fract(p*.3183099+.1);p*=17.;return fract(p.x*p.y*p.z*(p.x+p.y+p.z));}
float n(vec3 x){vec3 i=floor(x),f=fract(x);f=f*f*(3.-2.*f);return mix(mix(mix(h(i),h(i+vec3(1,0,0)),f.x),mix(h(i+vec3(0,1,0)),h(i+vec3(1,1,0)),f.x),f.y),mix(mix(h(i+vec3(0,0,1)),h(i+vec3(1,0,1)),f.x),mix(h(i+vec3(0,1,1)),h(i+vec3(1,1,1)),f.x),f.y),f.z);}
float F(vec3 p){return .5*n(p)+.27*n(p*2.03+3.)+.115+.15*n(p*4.1+7.)-.075+.08*n(p*8.3+1.)-.04;}
vec3 surf(vec3 m){float t=M.x;vec3 s=m+M.y*3.7;if(t<.5){float b=.5+.5*sin(m.y*12.+F(s*2.4)*4.5);vec3 c=mix(c0,c1,b);return mix(c,c2,smoothstep(.5,.74,F(s*vec3(2.5,9.,2.5)))*.75);}
if(t<1.5){float e=F(s*2.3);vec3 c=mix(c0*(.7+.6*e),c1*(.6+.8*F(s*6.)),smoothstep(.47,.52,e));c=mix(c,c2,smoothstep(.6,.72,e)*.8);return mix(c,c2,smoothstep(.8,.9,abs(m.y)+(e-.5)*.35));}
if(t<2.5){float k=1.-abs(2.*F(s*2.7)-1.);vec3 c=mix(c0,c1,smoothstep(.3,.7,F(s*1.7+4.)));return mix(c,c2,smoothstep(.86,.985,k)*.85);}
float w=F(s*1.6+vec3(F(s*1.9),F(s*1.7+5.),0.)*2.6);vec3 c=mix(c0,c1,smoothstep(.3,.62,w));return mix(c,c2,smoothstep(.58,.76,w)*.85);}
void main(){float a=(uv.x-.5)*6.2831853,b=(uv.y-.5)*3.14159265;O=vec4(clamp(surf(vec3(sin(a)*cos(b),sin(b),cos(a)*cos(b))),0.,1.),1.);}
