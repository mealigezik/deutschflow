import {uiText as U} from './localization.js';
const W=[0.212,1.2931,2.3065,8.2956,6.4133,0.8334,3.0194,0.001,1.8722,0.1666,0.796,1.4835,0.0614,0.2629,1.6483,0.6014,1.8729,0.5425,0.0912,0.0658,0.1542], DAY=86400000;
export function rate(old,rating,now=Date.now()){
 const g=['again','hard','good','easy'].indexOf(rating)+1;if(!g)throw Error('Invalid rating');
 let s=old?.stability,d=old?.difficulty;
 if(s==null&&old?.attempts){s=Math.max(.212,(old.due_at-old.last_at)/DAY);d=Math.max(1,Math.min(10,6+old.lapses*.4-old.stage*.3))}
 if(s==null||d==null){s=W[g-1];d=W[4]-Math.exp(W[5]*(g-1))+1}
 else{ s=Math.max(.01,s);d=Math.min(10,Math.max(1,d));let elapsed=Math.max(0,(now-(old?.last_at??now))/DAY),r=Math.pow(1+(Math.pow(.9,-1/W[20])-1)*elapsed/s,-W[20]),od=d;
 d=W[7]*(W[4]-Math.exp(W[5]*3)+1)+(1-W[7])*(d-W[6]*(g-3)*(10-d)/9);
 if(elapsed<1){let inc=Math.exp(W[17]*(g-3+W[18]))*Math.pow(s,-W[19]);s*=g>=2?Math.max(1,inc):Math.min(1,inc)}
 else if(g===1)s=Math.min(s,W[11]*Math.pow(od,-W[12])*(Math.pow(s+1,W[13])-1)*Math.exp(W[14]*(1-r)));
 else s*=1+Math.exp(W[8])*(11-od)*Math.pow(s,-W[9])*(Math.exp(W[10]*(1-r))-1)*(g===2?W[15]:1)*(g===4?W[16]:1);
 }
 s=Math.min(36500,Math.max(.01,s));d=Math.min(10,Math.max(1,d));
 return {...old,attempts:(old?.attempts||0)+1,correct:(old?.correct||0)+(g>=3?1:0),lapses:(old?.lapses||0)+(g===1?1:0),stage:g===1?0:s>=21?4:s>=7?3:s>=3?2:1,stability:s,difficulty:d,due_at:now+(g===1?600000:Math.max(1,Math.round(s))*DAY),last_at:now,last_rating:rating}
}
export const normalize=s=>String(s??'').normalize('NFC').trim().toLocaleLowerCase('de-DE').replace(/[.!?,;:]+$/,'').replace(/\s+/g,' ');
export function exercise(w,mode,reverse=false){
 if(mode==='article'){let m=w.word.match(/^(der|die|das)\s+(.+)$/i);return m?{prompt:m[2],answer:m[1],options:['der','die','das']}:null}
 if(mode==='listen')return {prompt:U('Duyduğun Almanca kelimeyi yaz'),answer:w.word};
 if(mode==='write')return {prompt:reverse?w.word:w.meaning,answer:reverse?w.meaning:w.word,alternatives:reverse?w.meaning.split(/[;,]/):[]};
 if(mode==='cloze'||mode==='collocation'){
 let target=w.word.replace(/^(der|die|das|ein|eine)\s+/i,'').trim(),source=mode==='cloze'?(w.example||'').split(' = ')[0]:(w.coll||'').split(';').find(x=>x.toLocaleLowerCase('de-DE').includes(target.toLocaleLowerCase('de-DE')));
 if(!source||!target)return null;
 let pattern=new RegExp('(^|[^\\p{L}])('+target.replace(/[.*+?^${}()|[\]\\]/g,'\\$&')+')(?=$|[^\\p{L}])','iu'),m=source.match(pattern);
 return m?{prompt:source.replace(pattern,(_,lead)=>lead+'_____'),answer:m[2]}:null;
 }
 return {prompt:reverse?w.meaning:w.word,answer:reverse?w.word:w.meaning};
}
export function matches(input,q){return [q.answer,...(q.alternatives||[])].some(a=>normalize(a)===normalize(input))}

