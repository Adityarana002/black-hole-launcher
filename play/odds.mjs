// Odds of earning back the Google fee, from the install counts in search-words.md. Everything marked "guess" is a guess.
let s=12345;const R=()=>{s=(s*1103515245+12345)%2147483648;return (s+.5)/2147483648},N=()=>Math.sqrt(-2*Math.log(R()))*Math.cos(6.283185*R());
const ln=(lo,hi)=>{const m=(Math.log(lo)+Math.log(hi))/2,d=(Math.log(hi)-Math.log(lo))/2.563;return()=>Math.exp(m+d*N())}; // lo and hi hold the middle 80%
const fee=25*90; // guess: 90 rupees to a dollar, before the bank's charges
const run=(name,inst,per)=>{const I=ln(...inst),C=ln(.005,.033),n=200000;let a=0,b=0,c=0,v=[];for(let i=0;i<n;i++){const m=I()*C()*per;v.push(m);if(m>=fee)a++;if(m>=5000)b++;if(m>=10000)c++}v.sort((x,y)=>x-y);
console.log(name.padEnd(46),'fee back',Math.round(a/n*100)+'%','| 5,000:',Math.round(b/n*100)+'%','| 10,000:',Math.round(c/n*100)+'%','| middle: Rs',Math.round(v[n/2]))};
console.log('First six months, free with an unlock. 0.5 to 3.3 in 100 users buy (guess).');
run('India only, 49 each, no promotion',[250,4000],42);
run('Sold abroad too (80 kept on average), no promo',[250,4000],80);
run('India only, a few clips do fairly well',[1000,16000],42);
run('Sold abroad too, a few clips do fairly well',[1000,16000],80);
