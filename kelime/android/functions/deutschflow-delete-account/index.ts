import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2.95.0";
const origin = "https://mealigezik.github.io";
const cors = { "Access-Control-Allow-Origin": origin, "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info", "Access-Control-Allow-Methods": "POST, OPTIONS", "Vary": "Origin", "Cache-Control": "no-store" };
const response = (data: Record<string,unknown>, status = 200) => new Response(JSON.stringify(data), {status, headers: {...cors,"Content-Type":"application/json"}});
Deno.serve(async (req: Request) => {
  if(req.headers.get("origin") !== origin) return response({error:"Origin not allowed"},403);
  if(req.method === "OPTIONS") return new Response(null,{status:204,headers:cors});
  if(req.method !== "POST") return response({error:"Method not allowed"},405);
  const authorization=req.headers.get("Authorization");
  const token=authorization?.match(/^Bearer (\S+)$/i)?.[1];
  if(!token) return response({error:"Sign in required"},401);
  try {
    const url=Deno.env.get("SUPABASE_URL")!,key=Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!;
    const admin=createClient(url,key,{auth:{persistSession:false,autoRefreshToken:false,detectSessionInUrl:false}});
    const {data:{user},error:authError}=await admin.auth.getUser(token);
    if(authError || !user || !user.email || user.is_anonymous) return response({error:"Sign in required"},401);
    const body=await req.json().catch(()=>null);
    if(body?.confirm!=="DELETE_MY_DEUTSCHFLOW_ACCOUNT" || typeof body?.email!=="string" || body.email.trim().toLowerCase()!==user.email.toLowerCase()) return response({error:"Confirm your own account email"},400);
    const lastSignIn=Date.parse(user.last_sign_in_at??"");
    if(!Number.isFinite(lastSignIn)||Date.now()-lastSignIn>10*60*1000) return response({error:"Sign out and sign in again to confirm your identity"},403);
    // No target user ID is accepted from a client. FK cascades remove this user's private cards, reviews, edits, skills, profile and practice history.
    const loggedOut=await admin.auth.admin.signOut(token,"global");
    if(loggedOut.error) return response({error:"Could not revoke sessions; no data was deleted"},503);
    const result=await admin.auth.admin.deleteUser(user.id,false);
    if(result.error) return response({error:"Account deletion failed. Sign in again and retry"},503);
    return response({deleted:true});
  } catch { return response({error:"Unable to process request"},500); }
});