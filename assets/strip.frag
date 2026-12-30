#version 300 es
precision mediump float;in float a;uniform vec3 C;out vec4 O;void main(){O=vec4(C*a,a);}
