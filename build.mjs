// Builds out/black-hole.apk without Gradle: node build.mjs [--bump] [--friends]: full is for the C11, friends is for any Android phone
import fs from 'fs';import path from 'path';import crypto from 'crypto';import {execFileSync} from 'child_process';import {fileURLToPath} from 'url';
const A=path.dirname(fileURLToPath(import.meta.url)),SDK=(process.env.BLACKHOLE_SDK||A+'/sdk'),BT=SDK+'/build-tools',JAR=SDK+'/platform/android.jar',T=A+'/tmp/'+(process.argv.includes('--friends')?'f':'b'),OUT=A+'/out',KEY=A+'/key';
const JDK=process.env.JAVA_HOME||fs.readdirSync('C:/Program Files/Java').filter(n=>/^jdk/.test(n)).map(n=>'C:/Program Files/Java/'+n).pop();
const run=(e,a)=>execFileSync(e,a,{stdio:['ignore','pipe','inherit'],windowsHide:true}).toString(),java=n=>JDK+'/bin/'+n+'.exe',walk=d=>fs.readdirSync(d,{withFileTypes:true}).flatMap(e=>e.isDirectory()?walk(d+'/'+e.name):[d+'/'+e.name]);
const vf=A+'/version.json',V=fs.existsSync(vf)?JSON.parse(fs.readFileSync(vf)):{code:1};if(process.argv.includes('--bump'))V.code++;const MIN='29',FR=process.argv.includes('--friends'),NAME=FR?'black-hole-friends':'black-hole-c11';
fs.rmSync(T,{recursive:true,force:true});for(const d of[T+'/classes',T+'/gen',T+'/dex',OUT,KEY])fs.mkdirSync(d,{recursive:true});
fs.mkdirSync(T+'/gen/op/blackhole',{recursive:true});fs.writeFileSync(T+'/gen/op/blackhole/Flavor.java','package op.blackhole;\n\nfinal class Flavor { static final boolean FULL = '+!FR+'; }\n');
let man=fs.readFileSync(A+'/AndroidManifest.xml','utf8');if(FR)man=man.replace(/<!--FULL-->[\s\S]*?<!--\/FULL-->/g,'');fs.writeFileSync(T+'/AndroidManifest.xml',man);
// The version for everyone leaves out the accessibility service's settings and text, and every class it doesn't use.
if(FR){fs.cpSync(A+'/res',T+'/res',{recursive:true});fs.rmSync(T+'/res/xml/shade.xml');{const f=T+'/res/values/strings.xml';fs.writeFileSync(f,fs.readFileSync(f,'utf8').replace(/<string name="shade">[\s\S]*?<\/string>/,''));}}
run(BT+'/aapt2.exe',['compile','--dir',FR?T+'/res':A+'/res','-o',T+'/res.zip']);
run(BT+'/aapt2.exe',['link','-I',JAR,'--manifest',T+'/AndroidManifest.xml','--java',T+'/gen','-A',A+'/assets','--min-sdk-version',MIN,'--target-sdk-version',FR?'36':'28','--version-code',String(V.code),'--version-name',FR?'1.0':'0.'+V.code+' alpha','-o',T+'/a.apk',T+'/res.zip']);
run(java('javac'),['--release','11','-Xlint:-options','-nowarn','-encoding','UTF-8','-classpath',JAR,'-d',T+'/classes',...walk(A+'/src'),...walk(T+'/gen')]);
run(java('java'),['-cp',BT+'/lib/d8.jar','com.android.tools.r8.'+(FR?'R8':'D8'),'--release','--min-api',MIN,'--lib',JAR,...(FR?['--pg-conf',A+'/tools/play.pro']:[]),'--output',T+'/dex',...walk(T+'/classes')]);
run(java('jar'),['--update','--no-manifest','--file',T+'/a.apk','-C',T+'/dex','classes.dex']);
run(BT+'/zipalign.exe',['-f','-p','4',T+'/a.apk',T+'/b.apk']);
// The same key every time, or the phone refuses the update.
const ks=KEY+'/sign.p12',pw=KEY+'/sign.txt';if(!fs.existsSync(ks)){fs.writeFileSync(pw,crypto.randomBytes(24).toString('hex'));run(java('keytool'),['-genkeypair','-keystore',ks,'-storetype','PKCS12','-storepass:file',pw,'-alias','hole','-keyalg','RSA','-keysize','3072','-validity','12000','-dname','CN=Black Hole']);}
run(java('java'),['-jar',BT+'/lib/apksigner.jar','sign','--ks',ks,'--ks-pass','file:'+pw,'--out',T+'/c.apk',T+'/b.apk']);
console.log(run(java('java'),['-jar',BT+'/lib/apksigner.jar','verify','--verbose',T+'/c.apk']).split('\n').slice(0,4).join('\n'));
fs.copyFileSync(T+'/c.apk',OUT+'/'+NAME+'.apk');fs.writeFileSync(vf,JSON.stringify(V)+'\n');console.log(NAME+' 0.'+V.code+', '+(fs.statSync(OUT+'/'+NAME+'.apk').size/1048576).toFixed(2)+' MB');
