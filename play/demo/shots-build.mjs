// The Play version, but it lists only the made-up apps. For store pictures only. node play/demo/shots-build.mjs
import fs from 'fs';import path from 'path';import {execFileSync} from 'child_process';import {fileURLToPath} from 'url';
const A=path.resolve(path.dirname(fileURLToPath(import.meta.url))+'/../..').replace(/\\/g,'/'),C=A+'/tmp/shots';fs.rmSync(C,{recursive:true,force:true});fs.mkdirSync(C+'/tools',{recursive:true});
for(const f of['src','res','assets'])fs.cpSync(A+'/'+f,C+'/'+f,{recursive:true});for(const f of['AndroidManifest.xml','version.json','tools/play.pro'])fs.copyFileSync(A+'/'+f,C+'/'+f);
const sub=(f,a,b,to=f)=>{const s=fs.readFileSync(f,'utf8');if(s.split(a).length!=2)throw Error('Not there once: '+a);fs.writeFileSync(to,s.replace(a,()=>b))};
sub(A+'/build.mjs',"KEY=A+'/key'","KEY='"+A+"/key'",C+'/build.mjs');
sub(C+'/src/op/blackhole/Apps.java','                String key = n.flattenToShortString()','                if (!n.getClassName().startsWith("op.demo.")) continue;\n                String key = n.flattenToShortString()');
execFileSync('node',[C+'/build.mjs','--friends'],{stdio:'inherit'});console.log(C+'/out/black-hole-friends.apk');
