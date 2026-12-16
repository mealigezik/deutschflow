package com.bilgepanter.deutschnivo.preview;

import java.util.*;
import org.json.*;

/** Three-way merge for independent edits. Conflicting edits to the same item stop the transfer. */
final class StudyMerge {
    static boolean same(Object a,Object b){return Objects.equals(a==null?null:a.toString(),b==null?null:b.toString());}
    static Object pick(Object base,Object local,Object remote)throws NativeCloudClient.Conflict{
        if(same(local,remote)||same(remote,base))return local;
        if(same(local,base))return remote;
        throw new NativeCloudClient.Conflict();
    }
    static Set<String> keys(JSONObject... objects){
        Set<String> result=new TreeSet<>();
        for(JSONObject obj:objects){
            Iterator<String> names=obj.keys();
            while(names.hasNext())result.add(names.next());
        }
        return result;
    }
    static JSONObject entries(JSONObject data,String key)throws JSONException{
        if(key.equals("personal_cards_v1")){
            JSONArray cards=new JSONArray(data.optString(key,"[]"));
            JSONObject byId=new JSONObject();
            for(int i=0;i<cards.length();i++){
                JSONObject c=cards.getJSONObject(i);
                byId.put(c.getString("id"),c);
            }
            return byId;
        }
        return new JSONObject(data.optString(key,"{}"));
    }
    static Set<String> members(JSONObject obj,String k)throws JSONException{
        Set<String> set=new TreeSet<>();
        JSONArray arr=obj.optJSONArray(k);
        if(arr!=null)for(int i=0;i<arr.length();i++)set.add(arr.getString(i));
        return set;
    }
    static JSONObject merge(JSONObject base,JSONObject local,JSONObject remote)throws Exception{
        JSONObject out=new JSONObject();
        // Keep a day and its count together even across time-zone changes.
        if(!same(local.opt("aurora_day"),remote.opt("aurora_day"))&&
           !same(local.opt("aurora_today_cards"),base.opt("aurora_today_cards"))&&
           !same(remote.opt("aurora_today_cards"),base.opt("aurora_today_cards")))throw new NativeCloudClient.Conflict();
        for(String key:keys(base,local,remote)){
            Object b=base.opt(key),l=local.opt(key),r=remote.opt(key);
            if(same(l,r)||same(b,l)||same(b,r)){
                out.put(key,pick(b,l,r));
            }else if(StudySync.SETS.contains(key)){
                Set<String> old=members(base,key),left=members(local,key),right=members(remote,key);
                Set<String> union=new TreeSet<>(left);union.addAll(right);
                for(String id:old)if(!left.contains(id)||!right.contains(id))union.remove(id);
                out.put(key,new JSONArray(union));
            }else if(key.equals("review_state")||key.equals("personal_cards_v1")||key.equals("collections_v1")){
                JSONObject old=entries(base,key),left=entries(local,key),right=entries(remote,key);
                JSONObject merged=new JSONObject();JSONArray cards=new JSONArray();
                for(String id:keys(old,left,right)){
                    Object item=pick(old.opt(id),left.opt(id),right.opt(id));
                    if(item!=null){merged.put(id,item);cards.put(item);}
                }
                out.put(key,key.equals("personal_cards_v1")?cards.toString():merged.toString());
            }else throw new NativeCloudClient.Conflict();
        }
        StudySync.validate(out);
        return out;
    }
}
