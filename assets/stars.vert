#version 300 es
layout(location=0) in vec4 p;uniform vec4 H;uniform vec2 V;uniform vec4 W[3];uniform float U,par,sky;out float a;
void main(){vec2 s=vec2(mod(p.x-par+360.,360.),p.y),e=s-H.xy;float r=max(length(e),1.),E=H.z*.2,q=(r+sqrt(r*r+4.*E*E))*.5;s=H.xy+e*q/r;for(int i=0;i<3;i++)if(W[i].w>0.){vec2 w=s-W[i].xy;float l=max(length(w),1.),z=(l-W[i].z*430.)/27.;s+=w/l*exp(-z*z)*W[i].w*exp(-W[i].z*2.1)*9.;}
a=p.w*sky;gl_Position=vec4(s.x/V.x-1.,1.-s.y/V.y,0.,1.);gl_PointSize=max(1.,p.z*U);}
