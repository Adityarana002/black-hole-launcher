#version 300 es
layout(location=0) in vec2 p;uniform vec4 H;uniform vec2 V;out vec2 d;void main(){d=p*1.3;vec2 w=H.xy+d*H.z*.5;gl_Position=vec4(w.x/V.x-1.,1.-w.y/V.y,0.,1.);}
