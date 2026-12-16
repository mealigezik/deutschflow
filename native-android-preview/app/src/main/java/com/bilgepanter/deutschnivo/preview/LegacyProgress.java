package com.bilgepanter.deutschnivo.preview;

import org.json.*;
import java.util.*;

/** One-time read of this account's web progress. No writes to web tables. */
final class LegacyProgress {
    static JSONObject firstSync(NativeCloudClient api, NativeCloudClient.Session session, JSONObject local)throws Exception{
        JSONObject result=new JSONObject(local.toString());
        JSONObject reviews=new JSONObject(local.optString("review_state","{}"));
        TreeSet<String> learned=new TreeSet<>();
        JSONArray known=local.optJSONArray("learned");
        if(known!=null)for(int i=0;i<known.length();i++)learned.add(known.getString(i));
        int after=0;
        for(int page=0;page<100;page++){
            String path="/rest/v1/deutschakademie_progress?select=user_id,card_id,attempts,correct,due_at,last_at,last_rating,stability,difficulty"
                +"&user_id=eq."+session.uid+"&card_id=gt."+after+"&order=card_id.asc&limit=200";
            JSONArray rows=new JSONArray(api.request(path,"GET",session.accessToken,null));
            for(int i=0;i<rows.length();i++){
                JSONObject row=rows.getJSONObject(i);
                if(!session.uid.equals(row.getString("user_id")))throw new SecurityException();
                int id=row.getInt("card_id");
                if(id<=after)throw new JSONException("Invalid ordering");
                after=id;
                merge(row,reviews,learned);
            }
            if(rows.length()<200){
                if(reviews.length()>0)result.put("review_state",reviews.toString());
                if(!learned.isEmpty())result.put("learned",new JSONArray(learned));
                StudySync.validate(result);
                return result;
            }
        }
        throw new JSONException("Incomplete progress");
    }
    static void merge(JSONObject row,JSONObject target,Set<String> learned)throws JSONException{
        String id=Integer.toString(row.getInt("card_id"));
        if(target.has(id)||row.getInt("attempts")==0)return;
        long last=row.getLong("last_at"),due=row.getLong("due_at");
        if(last<0||due<last)throw new JSONException("Invalid dates");
        long interval=Math.min(ReviewScheduler.MAX_INTERVAL,Math.max(1,due-last));
        String grade=row.optString("last_rating","").toUpperCase(Locale.ROOT);
        JSONObject state=new JSONObject().put("last",last).put("due",due).put("interval",interval)
            .put("reviews",row.getInt("attempts")).put("correct",row.getInt("correct"))
            .put("stability",row.optDouble("stability",Math.max(.212,interval/(double)ReviewScheduler.DAY)))
            .put("difficulty",row.optDouble("difficulty",5.5)).put("lastRating",grade);
        if(grade.equals("GOOD")||grade.equals("EASY"))learned.add(id);
        target.put(id,state);
    }
}
