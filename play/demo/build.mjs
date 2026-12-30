// Made-up apps with home-drawn symbols, only for the store pictures. Never goes on Play. node play/demo/build.mjs
import fs from 'fs';import path from 'path';import crypto from 'crypto';import {execFileSync} from 'child_process';import {fileURLToPath} from 'url';
const D=path.dirname(fileURLToPath(import.meta.url)),A=D+'/../..',T=A+'/tmp/demo',SDK=(process.env.BLACKHOLE_SDK||A+'/sdk'),BT=SDK+'/build-tools',JAR=SDK+'/platform/android.jar';
const JDK=process.env.JAVA_HOME||fs.readdirSync('C:/Program Files/Java').filter(n=>/^jdk/.test(n)).map(n=>'C:/Program Files/Java/'+n).pop(),java=n=>JDK+'/bin/'+n+'.exe';
const run=(e,a)=>execFileSync(e,a,{stdio:['ignore','pipe','inherit'],windowsHide:true}).toString();
const c=(x,y,r)=>`M${x-r} ${y}a${r} ${r} 0 1 0 ${2*r} 0a${r} ${r} 0 1 0 ${-2*r} 0z`,b=(x,y,w,h,r)=>`M${x+r} ${y}h${w-2*r}a${r} ${r} 0 0 1 ${r} ${r}v${h-2*r}a${r} ${r} 0 0 1 ${-r} ${r}h${-(w-2*r)}a${r} ${r} 0 0 1 ${-r} ${-r}v${-(h-2*r)}a${r} ${r} 0 0 1 ${r} ${-r}z`;
const APPS={
Books:['#c2553d','M3 5c3.200-1.200 6-1 8.300.6v13.900c-2.300-1.500-5.100-1.700-8.300-.6zM21 5c-3.200-1.200-6-1-8.300.6v13.900c2.300-1.500 5.100-1.700 8.300-.6z'],
Browser:['#2f6fd0',c(12,12,9.5)+'M16.800 7.200l-2.700 6.900-6.900 2.700 2.700-6.900z'],
Calendar:['#d8433f',b(3,4.500,18,16.500,3)+b(7,2,2,4,1)+b(15,2,2,4,1)+b(6,10,12,1.800,.9)+b(6,14.500,7.500,1.800,.9)],
Camera:['#2b8fb5','M8.500 4h7l1.700 2.500H19a3 3 0 0 1 3 3V17a3 3 0 0 1-3 3H5a3 3 0 0 1-3-3V9.500a3 3 0 0 1 3-3h1.800z'+c(12,13,4.200)+c(12,13,2.300)],
Clock:['#c08a3a',c(12,12,9.800)+'M11 6.500h2v5l3.800 2.300-1 1.700L11 12.600z'],
Files:['#3f7de0','M2.500 6.500a2.500 2.500 0 0 1 2.500-2.500h4.500l2.300 2.500H19A2.500 2.500 0 0 1 21.500 9v8.500A2.500 2.500 0 0 1 19 20H5a2.500 2.500 0 0 1-2.500-2.500z'],
Fitness:['#e0703a',b(2,9,2.500,6,1)+b(5.200,6.500,3,11,1.200)+b(15.800,6.500,3,11,1.200)+b(19.500,9,2.500,6,1)+b(7.500,10.900,9,2.200,.3)],
Games:['#7a4fd6','M7 6.500h10a5 5 0 0 1 4.900 4l1 5.200a2.700 2.700 0 0 1-4.700 2.200L16 15.500H8l-2.200 2.400a2.700 2.700 0 0 1-4.700-2.200l1-5.200A5 5 0 0 1 7 6.500z'+b(6,9,1.600,4.800,.5)+b(4.400,10.600,4.800,1.600,.5)+c(15.300,12.200,1.100)+c(17.900,10,1.100)],
Garden:['#3f9a4c','M4 20C3 10 9 4 21 3.500 21.500 15 15.500 20.500 7.500 18.500L5.800 21zM7.500 16.500C10 12.500 13 10 16.500 8c-3 2.800-5.500 5.500-7.300 9z'],
Mail:['#4a86c8','M2 7.500l10 6.800 10-6.800V17a2.500 2.500 0 0 1-2.500 2.500h-15A2.500 2.500 0 0 1 2 17zM2.300 5.700A2.500 2.500 0 0 1 4.500 4.500h15a2.500 2.500 0 0 1 2.200 1.200L12 12.200z'],
Maps:['#2f9c6a','M12 2a7.500 7.500 0 0 1 7.500 7.500C19.500 15 12 22 12 22S4.500 15 4.500 9.500A7.500 7.500 0 0 1 12 2z'+c(12,9.500,2.900)],
Messages:['#1f9f7a','M12 3c5.500 0 10 3.700 10 8.300s-4.500 8.300-10 8.300c-1.200 0-2.300-.2-3.400-.5L3.500 21.500l1-4.500C3 15.500 2 13.500 2 11.300 2 6.700 6.500 3 12 3z'],
Music:['#7c5ae0','M9 4.500L20.500 2v13.700a3.300 3.300 0 1 1-2.300-3.100V7.300l-6.900 1.500v9.400A3.300 3.300 0 1 1 9 15.100z'],
Notes:['#d9a52c','M5.500 2.500h13A2.500 2.500 0 0 1 21 5v9.500L14.500 21h-9A2.500 2.500 0 0 1 3 18.500V5a2.500 2.500 0 0 1 2.500-2.500z'+b(6.500,7,11,1.700,.8)+b(6.500,11,7.500,1.700,.8)],
Phone:['#38a558','M6.500 2.500L9.800 2l2 5-2.600 2c1 2.400 3.200 4.700 5.800 5.800l2-2.600 5 2-.5 3.300c-.3 2-1.500 3.500-3.500 3.500C10 21 3 14 3 6c0-2 1.500-3.200 3.500-3.500z'],
Photos:['#3a78c8',b(2.500,4,19,16,3)+'M5 17l4.500-6 3.200 4 2.300-2.800L19 17z'+c(16,8.600,1.700)],
Radio:['#b0457e','M5 9.500L17.500 3l.8 1.700L9.500 9H19a2.500 2.500 0 0 1 2.500 2.500v7A2.500 2.500 0 0 1 19 21H5a2.500 2.500 0 0 1-2.500-2.500v-6A2.500 2.500 0 0 1 5 9.500z'+c(8,15,2.700)+b(13.500,13,5,1.700,.8)+b(13.500,16,5,1.700,.8)],
Recipes:['#cf6a4a','M7 11a4.300 4.300 0 1 1 1.500-8 5 5 0 0 1 7 0A4.300 4.300 0 1 1 17 11v5H7zM7 17.500h10V20a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1z'],
Shop:['#c84a7c','M7.500 8V7a4.500 4.500 0 0 1 9 0v1H20l1 11.500a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2L4 8zM9.500 8h5V7a2.500 2.500 0 0 0-5 0z'],
Sketch:['#5a6fd8','M16.500 2.800a2.300 2.300 0 0 1 3.300 0l1.400 1.400a2.300 2.300 0 0 1 0 3.300L9 19.700 3 21l1.300-6zM14 6.500l3.500 3.500 1-1L15 5.500z'],
Sleep:['#4a4fa8','M13 2.500A9.500 9.500 0 1 0 21.500 15 8 8 0 0 1 13 2.500z'],
Travel:['#3d94c0','M12 2c1 0 1.700 1 1.700 2.200v5L21.500 14v2l-7.800-2.300v4.500L16 20v1.500l-4-1.200-4 1.200V20l2.300-1.800v-4.500L2.500 16v-2l7.800-4.800v-5C10.300 3 11 2 12 2z'],
Wallet:['#8a6a48','M4.500 5H18a2 2 0 0 1 2 2v1h.5A1.500 1.500 0 0 1 22 9.500V18a2.500 2.500 0 0 1-2.500 2.500h-15A2.500 2.500 0 0 1 2 18V7.500A2.500 2.500 0 0 1 4.500 5z'+c(17.300,14.200,1.600)],
Weather:['#4a90d6','M7 20a5 5 0 0 1-.6-10A6.500 6.500 0 0 1 18.700 11.600 4.300 4.300 0 0 1 18 20z']};
fs.rmSync(T,{recursive:true,force:true});fs.mkdirSync(T+'/res/drawable',{recursive:true});fs.mkdirSync(T+'/res/values',{recursive:true});
const E=x=>x.toLowerCase();let acts='';
for(const[n,[col,p]]of Object.entries(APPS)){
 fs.writeFileSync(T+`/res/drawable/f_${E(n)}.xml`,`<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><group android:translateX="32.400" android:translateY="32.400" android:scaleX="1.8" android:scaleY="1.8"><path android:fillColor="#fff" android:fillType="evenOdd" android:pathData="${p}"/></group></vector>`);
 fs.writeFileSync(T+`/res/drawable/a_${E(n)}.xml`,`<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@color/${E(n)}"/><foreground android:drawable="@drawable/f_${E(n)}"/></adaptive-icon>`);
 acts+=`<activity-alias android:name="op.demo.${n}" android:targetActivity="android.app.Activity" android:label="${n}" android:icon="@drawable/a_${E(n)}" android:exported="true"><intent-filter><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent-filter></activity-alias>`;
}
fs.writeFileSync(T+'/res/values/c.xml','<resources>'+Object.entries(APPS).map(([n,[k]])=>`<color name="${E(n)}">${k}</color>`).join('')+'</resources>');
fs.writeFileSync(T+'/m.xml',`<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="op.demo"><uses-sdk android:minSdkVersion="26" android:targetSdkVersion="33"/><application android:label="Demo" android:hasCode="false" android:theme="@android:style/Theme.Material.NoActionBar"><activity android:name="android.app.Activity" android:exported="true"/>${acts}</application></manifest>`);
run(BT+'/aapt2.exe',['compile','--dir',T+'/res','-o',T+'/r.zip']);run(BT+'/aapt2.exe',['link','-I',JAR,'--manifest',T+'/m.xml','-o',T+'/a.apk',T+'/r.zip']);run(BT+'/zipalign.exe',['-f','4',T+'/a.apk',T+'/b.apk']);
const pw=crypto.randomBytes(12).toString('hex');run(java('keytool'),['-genkeypair','-keystore',T+'/k.p12','-storetype','PKCS12','-storepass',pw,'-alias','d','-keyalg','RSA','-keysize','2048','-validity','30','-dname','CN=Demo']);
run(java('java'),['-jar',BT+'/lib/apksigner.jar','sign','--ks',T+'/k.p12','--ks-pass','pass:'+pw,'--out',T+'/demo.apk',T+'/b.apk']);console.log('demo.apk with '+Object.keys(APPS).length+' made-up apps');
