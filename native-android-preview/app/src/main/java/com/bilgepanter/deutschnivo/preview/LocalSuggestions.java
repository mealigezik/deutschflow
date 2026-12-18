package com.bilgepanter.deutschnivo.preview;

import android.widget.*;
import org.json.*;

final class LocalSuggestions {
    static final String PROVIDER="com.bilgepanter.deutschnivo.nano.Suggest";
    static boolean installed(){
        if(android.os.Build.VERSION.SDK_INT<26)return false;
        try{Class.forName(PROVIDER,false,LocalSuggestions.class.getClassLoader());return true;}
        catch(ClassNotFoundException|LinkageError unavailable){return false;}
    }
    static JSONObject parse(String raw)throws JSONException{
        if(raw==null||raw.length()>5000)throw new JSONException("Invalid size");
        String text=raw.trim().replaceFirst("^```(?:json)?","").replaceFirst("```$","").trim();
        if(!text.startsWith("{")||!text.endsWith("}"))throw new JSONException("No object");
        JSONObject data=new JSONObject(text),result=new JSONObject();
        for(String key:new String[]{"meaning","explanation","syn","coll","example"}){
            if(!(data.opt(key) instanceof String))throw new JSONException("Invalid field");
            String value=data.getString(key).trim();
            if(value.length()>450||value.matches("(?is).*(https?:|[<>\\p{Cc}\\p{Cf}]).*"))throw new JSONException("Unsafe field");
            result.put(key,value);
        }
        if(result.getString("meaning").isEmpty()||result.getString("explanation").isEmpty())throw new JSONException("Incomplete");
        return result;
    }
    static void offer(MainActivity a,EditText[] fields,String[] keys,Spinner language){
        String word=fields[0].getText().toString().trim();
        final NativeCloudClient.Session account=a.accountSession;
        int index=language.getSelectedItemPosition();
        if(index<0||!word.matches("[\\p{L}\\p{M} ’'-]{1,80}")){CloudAccount.notifyUser(a,a.locale.cloud("word"));return;}
        a.dialog().setTitle("Gemini Nano · "+NativeLocale.NAMES[index])
            .setMessage(a.locale.cloud("review")).setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->a.worker.execute(()->{
                try{
                    String raw=(String)Class.forName(PROVIDER).getMethod("generate",android.content.Context.class,String.class,String.class)
                        .invoke(null,a.getApplicationContext(),word,NativeLocale.NAMES[index]);
                    JSONObject result=parse(raw);
                    a.runOnUiThread(()->{
                        if(CloudAccount.current!=account||!fields[0].isAttachedToWindow()||a.isDestroyed()||a.isFinishing()
                                ||!word.equals(fields[0].getText().toString().trim())||index!=language.getSelectedItemPosition())return;
                        for(int n=1;n<=5;n++)if(fields[n].length()==0)fields[n].setText(result.optString(keys[n]));
                        CloudAccount.notifyUser(a,a.locale.cloud("review"));
                    });
                }catch(Exception|LinkageError error){
                    a.runOnUiThread(()->{if(CloudAccount.current==account&&!a.isDestroyed()&&!a.isFinishing()&&fields[0].isAttachedToWindow())CloudAccount.notifyUser(a,a.locale.cloud("unavailable"));});
                }
            })).show();
    }
}
