#version 300 es
precision highp float;in vec2 d;uniform sampler2D S,Q;uniform float glow,peek,fade;uniform vec3 K[3];out vec4 O;
void main(){float r=length(d);if(r>1.3)discard;vec2 u=vec2(d.x,-d.y);vec4 k=vec4(0.,0.,0.,1.);if(max(abs(u.x),abs(u.y))<.995)k=texture(S,u*.5+.5);
vec3 c=k.rgb*smoothstep(1.,.78,r);c+=K[1]*vec3(1.,.72,.67)*.06*glow*exp(-3.*abs(r-.4))*smoothstep(1.3,.4,r)*k.a;
float w=(r-0.2788)/.0062;c+=mix(K[1],K[2],.62)*(.5+.32*u.x/r)*exp(-w*w)*max(0.,1.-max(k.r,k.b)*1.2);float in_=(1.-k.a)*smoothstep(.36,.3,r)*max(0.,1.-dot(k.rgb,vec3(1.)));if(in_>.01)c+=texture(Q,d*1.25+.5).rgb*in_*peek;O=vec4(c,1.-k.a)*fade;}
