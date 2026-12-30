#version 300 es
precision highp float;uniform sampler2D N;uniform vec4 R;uniform float u;in vec2 uv;out vec4 O;
float h(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float n(vec2 p){vec2 i=floor(p),f=p-i;f=f*f*(3.-2.*f);return texture(N,(i+f+.5)/256.).r;}
float fb(vec2 p){float a=.5,s=0.;for(int i=0;i<4;i++){s+=a*n(p);p=p*2.03+7.;a*=.5;}return s;}
float stars(vec2 s,float cell){vec2 g=s/cell,i=floor(g);float z=h(i+3.);vec2 o=.2+.6*vec2(h(i+11.),h(i+29.));return step(.62,z)*smoothstep(1.05/cell,.3/cell,length(fract(g)-o))*(.12+.75*pow(h(i+47.),3.));}
void main(){vec2 s=uv*R.xy+R.zw,q=s/150.+u*20.;float a=fb(q+fb(q*1.6+4.)*1.5),b=fb(q*1.5+9.);vec3 c=mix(mix(vec3(.6,.1,.03),vec3(1.,.6,.28),b),mix(vec3(.05,.1,.6),vec3(.25,.75,1.),b),u)*pow(a,2.6)*2.6+stars(s*1.7,15.)*1.3;O=vec4(c,1.);}
