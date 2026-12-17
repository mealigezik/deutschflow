import {suggest} from "./index.mjs";
import assert from "node:assert/strict";
const env=k=>({DN_UNMETERED_ENABLED:"yes",DN_INFERENCE_ORIGIN:"https://fixture.invalid",DN_INFERENCE_KEY:"fixture",SUPABASE_URL:"https://db.invalid"})[k];
let calls=0,allow=true,auth=true,modelStatus=200,raw=null,throwModel=false,quotaStatus=200;
const valid={meaning:"tren",explanation:"Verkehrsmittel",syn:"Bahn",coll:"Zug fahren",example:"Der Zug kommt.",extra:"ignore"};
const mock=async(url,opt)=>{
 calls++;
 if(url.endsWith("user"))return Response.json(auth?{id:"fixture"}:{});
 if(url.includes("rpc"))return Response.json(allow,{status:quotaStatus});
 assert(!JSON.stringify(opt).includes("test-session"));
 if(throwModel)throw Error("fixture timeout");
 const content=raw??JSON.stringify(valid);
 return Response.json({choices:[{message:{content}}]},{status:modelStatus});
};
const ask=(word="Zug",config=env,language="tr",authorization="Bearer test-session",method="POST")=>suggest(new Request("https://test.invalid",{method,headers:{authorization},...(method==="POST"?{body:JSON.stringify({word,language})}:{})}),config,mock);
assert.equal((await ask("a@b.de")).status,400);
assert.equal((await ask("Zug",env,"xx")).status,400);
assert.equal((await ask("a".repeat(81))).status,400);
assert.equal((await ask("Zug",env,"tr","invalid")).status,401);
assert.equal((await ask("Zug",env,"tr","Bearer test-session","GET")).status,405);
assert.equal((await ask("Zug",()=>undefined)).status,503);
assert.equal((await ask("Zug",k=>k==="DN_INFERENCE_ORIGIN"?"http://fixture.invalid":env(k))).status,503);
assert.equal(calls,0);
auth=false;assert.equal((await ask()).status,401);assert.equal(calls,1);
auth=true;allow=false;assert.equal((await ask()).status,429);assert.equal(calls,3);
allow=true;quotaStatus=500;assert.equal((await ask()).status,503);assert.equal(calls,5);
quotaStatus=200;const res=await ask();assert.equal(res.status,200);
assert.equal(res.headers.get("Cache-Control"),"no-store");
const data=await res.json();assert.equal(data.meaning,"tren");assert(!("extra" in data));
for(const invalid of [
 "{",
 JSON.stringify({...valid,meaning:""}),
 JSON.stringify({...valid,explanation:0}),
 JSON.stringify({...valid,example:"<script>"}),
 JSON.stringify({...valid,coll:"https://fixture.invalid"}),
 JSON.stringify({...valid,syn:"x".repeat(451)}),
 JSON.stringify({...valid,meaning:"x\u0000"}),
 JSON.stringify({...valid,example:"\u202Eexample"})
]){
 raw=invalid;
 const response=await ask();
 assert.equal(response.status,502);
 assert.deepEqual(await response.json(),{});
}
raw=null;modelStatus=503;assert.equal((await ask()).status,502);
modelStatus=200;throwModel=true;assert.equal((await ask()).status,502);
console.log("WORD_SUGGESTION_MOCK_PASS (invalid input, disabled, auth, quota, safe output, upstream failures)");
