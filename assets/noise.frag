#version 300 es
precision highp float;out vec4 O;
float h(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
void main(){O=vec4(h(floor(gl_FragCoord.xy)),0.,0.,1.);}
