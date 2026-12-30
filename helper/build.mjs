// node helper/build.mjs : builds out/black-hole-helper.apk, signed with Android's public test key. Only for the C11.
import fs from 'fs';import path from 'path';import {execFileSync} from 'child_process';import {fileURLToPath} from 'url';
const A=path.dirname(fileURLToPath(import.meta.url)),R=path.dirname(A),SDK=(process.env.BLACKHOLE_SDK||R+'/sdk'),BT=SDK+'/build-tools',JAR=SDK+'/platform/android.jar',T=R+'/tmp/h';
const JDK=fs.readdirSync('C:/Program Files/Java').filter(n=>/^jdk/.test(n)).map(n=>'C:/Program Files/Java/'+n).pop();
const run=(e,a)=>execFileSync(e,a,{stdio:['ignore','pipe','inherit'],windowsHide:true}).toString(),java=n=>JDK+'/bin/'+n+'.exe',walk=d=>fs.readdirSync(d,{withFileTypes:true}).flatMap(e=>e.isDirectory()?walk(d+'/'+e.name):[d+'/'+e.name]),sg=BT+'/lib/apksigner.jar';
fs.rmSync(T,{recursive:true,force:true});for(const d of['classes','dex','gen'])fs.mkdirSync(T+'/'+d,{recursive:true});
// The helper only listens to the app signed with this key.
const cert=run(java('java'),['-jar',sg,'verify','--print-certs',R+'/out/black-hole-c11.apk']).match(/SHA-256 digest: ([0-9a-f]{64})/)[1];
fs.writeFileSync(T+'/gen/Key.java','package op.blackhole.hand;\n\nfinal class Key { static final String CERT = "'+cert+'"; }\n');
run(BT+'/aapt2.exe',['link','-I',JAR,'--manifest',A+'/AndroidManifest.xml','--min-sdk-version','33','--target-sdk-version','28','--version-code','1','--version-name','1','-o',T+'/a.apk']);
run(java('javac'),['--release','11','-Xlint:-options','-nowarn','-encoding','UTF-8','-classpath',JAR,'-d',T+'/classes',...walk(A+'/src'),T+'/gen/Key.java']);
run(java('java'),['-cp',BT+'/lib/d8.jar','com.android.tools.r8.D8','--release','--min-api','33','--lib',JAR,'--output',T+'/dex',...walk(T+'/classes')]);
run(java('jar'),['--update','--no-manifest','--file',T+'/a.apk','-C',T+'/dex','classes.dex']);
run(BT+'/zipalign.exe',['-f','-p','4',T+'/a.apk',T+'/b.apk']);
run(java('java'),['-jar',sg,'sign','--key',A+'/key/platform.pk8','--cert',A+'/key/platform.x509.pem','--out',R+'/out/black-hole-helper.apk',T+'/b.apk']);
console.log('helper built');
