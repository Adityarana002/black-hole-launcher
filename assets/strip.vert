#version 300 es
layout(location=0) in vec3 p;uniform vec2 V;out float a;void main(){a=p.z;gl_Position=vec4(p.x/V.x-1.,1.-p.y/V.y,0.,1.);}
