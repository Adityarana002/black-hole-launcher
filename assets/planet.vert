#version 300 es
layout(location=0) in vec2 p;uniform vec4 C;uniform vec3 Q;uniform vec3 V;out vec2 v;void main(){v=p*2.;float c=cos(Q.x),s=sin(Q.x);vec2 w=mat2(c,-s,s,c)*v*Q.yz;w=mat2(c,s,-s,c)*w*C.z+C.xy;gl_Position=vec4(w.x/V.x-1.,(1.-w.y/V.y)*V.z,0.,1.);}
