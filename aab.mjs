// Builds out/black-hole-play.aab, the bundle Google Play wants, without Gradle or bundletool: node aab.mjs
// Same app as "node build.mjs --friends" (Home only). The version code comes from version.json, which this never changes: Play wants a higher one for every upload.
import fs from 'fs';import path from 'path';import {execFileSync} from 'child_process';import {fileURLToPath} from 'url';
const VERSION_NAME='1.0',TARGET='36',MIN='29',BUNDLETOOL='1.18.1'; // BUNDLETOOL is the bundletool release whose rules Play should follow for this bundle
const A=path.dirname(fileURLToPath(import.meta.url)).replaceAll('\\','/'),SDK=(process.env.BLACKHOLE_SDK||A+'/sdk'),BT=SDK+'/build-tools',JAR=SDK+'/platform/android.jar',T=A+'/tmp/aab',S=T+'/bundle',B=S+'/base',OUT=A+'/out/black-hole-play.aab',KS=A+'/key/sign.p12',PW=A+'/key/sign.txt';
const JDK=process.env.JAVA_HOME||fs.readdirSync('C:/Program Files/Java').filter(n=>/^jdk/.test(n)).map(n=>'C:/Program Files/Java/'+n).pop();
const run=(e,a,cwd)=>execFileSync(e,a,{stdio:['ignore','pipe','inherit'],windowsHide:true,cwd}).toString(),java=n=>JDK+'/bin/'+n+'.exe',walk=d=>fs.readdirSync(d,{withFileTypes:true}).flatMap(e=>e.isDirectory()?walk(d+'/'+e.name):[d+'/'+e.name]);
if(!fs.existsSync(KS)||!fs.existsSync(PW))throw Error('No signing key in key/. build.mjs makes it on its first run.');
const code=JSON.parse(fs.readFileSync(A+'/version.json')).code;if(!Number.isInteger(code)||code<1)throw Error('version.json has no usable code');
fs.rmSync(T,{recursive:true,force:true});for(const d of [T+'/classes',T+'/gen/op/blackhole',B+'/manifest',B+'/dex',A+'/out'])fs.mkdirSync(d,{recursive:true});

// The same steps as build.mjs, except that aapt2 writes its proto format.
fs.writeFileSync(T+'/gen/op/blackhole/Flavor.java','package op.blackhole;\n\nfinal class Flavor { static final boolean FULL = false; }\n');
const man=fs.readFileSync(A+'/AndroidManifest.xml','utf8').replace(/<!--FULL-->[\s\S]*?<!--\/FULL-->/g,'');if(/<!--\/?FULL-->/.test(man))throw Error('A FULL block in AndroidManifest.xml is not closed');fs.writeFileSync(T+'/AndroidManifest.xml',man);
fs.cpSync(A+'/res',T+'/res',{recursive:true});fs.rmSync(T+'/res/xml/shade.xml');{const f=T+'/res/values/strings.xml';fs.writeFileSync(f,fs.readFileSync(f,'utf8').replace(/<string name="shade">[\s\S]*?<\/string>/,''));}
run(BT+'/aapt2.exe',['compile','--dir',T+'/res','-o',T+'/res.zip']);
run(BT+'/aapt2.exe',['link','--proto-format','-I',JAR,'--manifest',T+'/AndroidManifest.xml','--java',T+'/gen','-A',A+'/assets','--min-sdk-version',MIN,'--target-sdk-version',TARGET,'--version-code',String(code),'--version-name',VERSION_NAME,'-o',T+'/proto.apk',T+'/res.zip']);
run(java('javac'),['--release','11','-Xlint:-options','-nowarn','-encoding','UTF-8','-classpath',JAR,'-d',T+'/classes',...walk(A+'/src'),...walk(T+'/gen')]);
run(java('java'),['-cp',BT+'/lib/d8.jar','com.android.tools.r8.R8','--release','--min-api',MIN,'--lib',JAR,'--pg-conf',A+'/tools/play.pro','--output',B+'/dex',...walk(T+'/classes')]);

// Lay it out the way a bundle wants it: base/manifest, base/dex, base/res, base/assets, base/resources.pb.
run(java('jar'),['--extract','--file',T+'/proto.apk'],B);fs.renameSync(B+'/AndroidManifest.xml',B+'/manifest/AndroidManifest.xml');

// BundleConfig.pb by hand (bundletool's config.proto): bundletool{version=2}=1, compression{uncompressed_glob=1}=3. Everything else stays at Play's defaults.
// The list is the one aapt2 uses, so webp stays stored and fonts, shaders and light.bin stay compressed, exactly as in the APK.
const field=(n,v)=>{const b=Buffer.from(v);let l=b.length,h=[n<<3|2];while(l>127){h.push(l&127|128);l>>>=7;}h.push(l);return Buffer.concat([Buffer.from(h),b]);};
const STORED='**.{jpg,jpeg,png,gif,webp,wav,mp2,mp3,ogg,aac,mid,midi,smf,jet,rtttl,imy,xmf,amr,awb,mpg,mpeg,mp4,m4a,m4v,3gp,3gpp,3g2,3gpp2,wma,wmv,webm,mkv}';
fs.writeFileSync(S+'/BundleConfig.pb',Buffer.concat([field(1,field(2,BUNDLETOOL)),field(3,field(1,STORED))]));

// Files are named one by one, because bundletool refuses a bundle that has folder entries in the zip.
const files=walk(S).map(f=>f.slice(S.length+1)).sort(),odd=files.filter(f=>!/^(BundleConfig\.pb|base\/(manifest\/AndroidManifest\.xml|dex\/classes\d*\.dex|resources\.pb|res\/.+|assets\/.+))$/.test(f));if(odd.length)throw Error('These do not belong in a bundle: '+odd.join(', '));
fs.writeFileSync(T+'/files.txt',files.map(f=>'-C "'+S+'" "'+f+'"').join('\n'));
run(java('jar'),['--create','--no-manifest','--file',T+'/unsigned.aab','@'+T+'/files.txt']);

// Play takes bundles signed by jarsigner, not apksigner. Only the paths of the key are used here.
run(java('jarsigner'),['-keystore',KS,'-storetype','PKCS12','-storepass:file',PW,'-digestalg','SHA-256','-sigalg','SHA256withRSA','-signedjar',T+'/signed.aab',T+'/unsigned.aab','hole']);
if(!/jar verified/.test(run(java('jarsigner'),['-verify',T+'/signed.aab'])))throw Error('The signature did not verify');
fs.copyFileSync(T+'/signed.aab',OUT);console.log('black-hole-play '+VERSION_NAME+' (code '+code+'), '+files.length+' files, '+(fs.statSync(OUT).size/1048576).toFixed(2)+' MB, signature verified: '+OUT);
