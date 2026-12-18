package com.bilgepanter.deutschnivo.preview;

import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** The cached account preferences are the durable outbox. Never copy a guest or another account. */
final class StudySync {
    static final String BASE="sync_base_v1", REV="sync_revision_v1";
    static final Set<String> SETS=new HashSet<>(Arrays.asList("learned","favorite_ids_v1","deep_saved",
            "quiz_missed","learning_achievements","aurora_days","aurora_today_cards"));
    static final Set<String> STRINGS=new HashSet<>(Arrays.asList("aurora_day","review_state","personal_cards_v1","collections_v1"));
    static boolean allowed(String k){
        return SETS.contains(k)||STRINGS.contains(k)||k.startsWith("own_sentence_")||
                k.equals("quiz_correct")||k.equals("quiz_answered");
    }
    static JSONObject capture(SharedPreferences prefs) throws JSONException {
        JSONObject data=new JSONObject();
        Map<String,?> all=prefs.getAll();
        for(String k:new TreeSet<>(all.keySet()))if(allowed(k)){
            Object value=all.get(k);
            if(value instanceof Set){
                TreeSet<String> sorted=new TreeSet<>();
                for(Object item:(Set<?>)value)sorted.add((String)item);
                value=new JSONArray(sorted);
            }
            data.put(k,value);
        }
        return data;
    }
    static String canonical(JSONObject data)throws JSONException{
        TreeSet<String> keys=new TreeSet<>();
        Iterator<String> names=data.keys();while(names.hasNext())keys.add(names.next());
        JSONObject sorted=new JSONObject();
        for(String k:keys)sorted.put(k,data.get(k));
        return sorted.toString();
    }
    static void validate(JSONObject data)throws JSONException{
        Iterator<String> keys=data.keys();
        while(keys.hasNext()){
            String k=keys.next();Object v=data.get(k);
            if(!allowed(k))throw new JSONException("Unknown key");
            if(SETS.contains(k)){
                JSONArray a=data.getJSONArray(k);
                for(int i=0;i<a.length();i++)if(!(a.get(i) instanceof String))throw new JSONException("Invalid set");
            }else if(k.startsWith("quiz_")){
                if(!(v instanceof Integer)||(Integer)v<0)throw new JSONException("Invalid score");
            }else if(!(v instanceof String))throw new JSONException("Invalid field");
        }
        if(data.optInt("quiz_correct",0)>data.optInt("quiz_answered",0))throw new JSONException("Invalid score");
        JSONArray cards=new JSONArray(data.optString("personal_cards_v1","[]"));
        HashSet<String> ids=new HashSet<>();
        for(int i=0;i<cards.length();i++){
            JSONObject row=cards.getJSONObject(i);
            String id=row.getString("id");
            if(!id.startsWith("local:")||!ids.add(id)||row.getString("word").trim().isEmpty()
                    ||row.getString("meaning").trim().isEmpty())throw new JSONException("Invalid card");
        }
        JSONObject groups=new JSONObject(data.optString("collections_v1","{}"));
        Iterator<String> names=groups.keys();
        while(names.hasNext())groups.getJSONArray(names.next());
        JSONObject reviews=new JSONObject(data.optString("review_state","{}"));
        Iterator<String> it=reviews.keys();
        while(it.hasNext()){
            JSONObject r=reviews.getJSONObject(it.next());
            long due=r.getLong("due"),interval=r.getLong("interval"),last=r.optLong("last",0);
            int n=r.getInt("reviews"),correct=r.getInt("correct");
            if(due<last||last<0||interval<=0||interval>ReviewScheduler.MAX_INTERVAL||n<1||correct<0||correct>n)
                throw new JSONException("Invalid schedule");
        }
    }
    enum Action { PUSH, PULL, ACK, CONFLICT }
    static Action decide(String base,String local,String remote){
        if(local.equals(remote))return Action.ACK;
        if(base.equals(local))return Action.PULL;
        if(base.equals(remote))return Action.PUSH;
        return Action.CONFLICT;
    }
    static boolean install(SharedPreferences prefs,JSONObject data,long revision)throws JSONException{
        validate(data);
        SharedPreferences.Editor edit=prefs.edit();
        for(String k:prefs.getAll().keySet())if(allowed(k))edit.remove(k);
        Iterator<String> it=data.keys();
        while(it.hasNext()){
            String k=it.next();
            if(SETS.contains(k)){
                JSONArray a=data.getJSONArray(k);
                Set<String> values=new HashSet<>();
                for(int i=0;i<a.length();i++)values.add(a.getString(i));
                edit.putStringSet(k,values);
            }else if(k.startsWith("quiz_"))edit.putInt(k,data.getInt(k));
            else edit.putString(k,data.getString(k));
        }
        return edit.putLong(REV,revision).putString(BASE,canonical(data)).commit();
    }
    // A successful upload can be acknowledged without replacing newer local edits.
    static boolean acknowledgeUpload(SharedPreferences prefs,JSONObject sent,long revision)throws JSONException{
        validate(sent);
        if(revision<prefs.getLong(REV,0))return false;
        return prefs.edit().putLong(REV,revision).putString(BASE,canonical(sent)).commit();
    }
    static final class Result {
        final JSONObject data;final long revision;final Action action;
        Result(JSONObject data,long revision,Action action){this.data=data;this.revision=revision;this.action=action;}
    }
    static Result exchange(NativeCloudClient api,NativeCloudClient.Session session,
                           JSONObject local,String base,long revision)throws Exception{
        validate(local);
        NativeCloudClient.State state=api.read(session);
        if(state.revision<revision)throw new NativeCloudClient.Conflict();
        if(state.revision==0)local=LegacyProgress.firstSync(api,session,local);
        JSONObject remote=state.revision==0?new JSONObject():state.payload.getJSONObject("study");
        if(state.revision>0&&!session.uid.equals(state.payload.getString("owner")))throw new SecurityException();
        validate(remote);
        Action action=decide(base,canonical(local),canonical(remote));
        if(action==Action.CONFLICT){
            local=StudyMerge.merge(new JSONObject(base),local,remote);
            if(canonical(local).equals(canonical(remote)))return new Result(remote,state.revision,Action.ACK);
            action=Action.PUSH;
        }
        if(action==Action.PUSH){
            JSONObject payload=new JSONObject().put("schema",1).put("owner",session.uid).put("study",local);
            return new Result(local,api.compareAndSet(session,state.revision,payload),action);
        }
        return new Result(remote,state.revision,action);
    }
}
