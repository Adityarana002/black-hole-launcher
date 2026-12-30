#version 300 es
precision mediump float;in vec2 uv;uniform sampler2D P;uniform float a,on;out vec4 O;void main(){O=vec4(texture(P,uv).rgb*a,on);}
