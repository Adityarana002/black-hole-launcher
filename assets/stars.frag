#version 300 es
precision mediump float;in float a;uniform vec3 C;uniform float solid;out vec4 O;void main(){float d=length(gl_PointCoord-.5)*2.;float v=a*smoothstep(1.,mix(.35,.72,solid),d);O=vec4(C*v,v*solid);}
