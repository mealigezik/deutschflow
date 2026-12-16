package com.bilgepanter.deutschnivo.preview;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;
import android.util.Base64;
import android.widget.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Account profiles use an in-memory session. Process death always returns to guest mode. */
final class CloudAccount {
    static final String CALLBACK="https://deutschnivo.bilgepanter.com/android/oauth/callback";
    static volatile NativeCloudClient.Session current;
    static String verifier;
    static long expires;
    static String encode(byte[] bytes){
        return Base64.encodeToString(bytes,Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING);
    }
    static String takeVerifier(){
        String s=verifier;verifier=null;
        return SystemClock.elapsedRealtime()<expires?s:null;
    }
    static void login(MainActivity a){
        if(current!=null)return;
        try{
            byte[] raw=new byte[48];new SecureRandom().nextBytes(raw);
            verifier=encode(raw);expires=SystemClock.elapsedRealtime()+300000;
            String challenge=encode(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)));
            Uri url=Uri.parse(NativeCloudClient.ORIGIN+"/auth/v1/authorize").buildUpon()
                .appendQueryParameter("provider","google").appendQueryParameter("redirect_to",CALLBACK)
                .appendQueryParameter("prompt","select_account").appendQueryParameter("code_challenge",challenge)
                .appendQueryParameter("code_challenge_method","s256").build();
            a.startActivity(new Intent(Intent.ACTION_VIEW,url));
        }catch(Exception ignored){verifier=null;notifyUser(a,a.locale.cloud("unavailable"));}
    }
    static void switchTo(Activity activity,NativeCloudClient.Session session){
        current=session;verifier=null;
        if(session!=null){
            SharedPreferences account=activity.getSharedPreferences(file(session),0);
            if(!account.contains("onboarding_v1_done")){
                String language=activity.getSharedPreferences(file(null),0).getString("app_language","en");
                account.edit().putString("app_language",language).putBoolean("onboarding_v1_done",true).apply();
            }
        }
        activity.startActivity(new Intent(activity,MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }
    static String file(NativeCloudClient.Session session){
        return session==null?"native_preview_progress":"dn_study_"+session.uid;
    }
    static void notifyUser(MainActivity a,String msg){Toast.makeText(a,msg,Toast.LENGTH_LONG).show();}
    static void controls(MainActivity a,LinearLayout panel){
        NativeCloudClient.Session session=a.accountSession;
        if(session==null){
            a.add(panel,a.action("Google",false,()->login(a)),10);
            return;
        }
        a.add(panel,a.action(a.locale.cloud("sync"),false,()->a.dialog().setTitle(a.locale.cloud("sync"))
            .setMessage(a.locale.cloud("syncConsent"))
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->sync(a,session)).show()),10);
        a.add(panel,a.action(a.locale.cloud("out"),false,()->switchTo(a,null)),10);
        a.add(panel,a.action(a.locale.cloud("delete"),false,()->a.startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse("https://deutschnivo.bilgepanter.com/kelime/delete-account.html")))),10);
    }
    static void sync(MainActivity a,NativeCloudClient.Session session){
        if(current!=session||a.accountSession!=session||session==null||a.syncBusy)return;
        SharedPreferences prefs=a.prefs;
        a.syncBusy=true;
        final int request=++a.syncRequest;
        a.worker.execute(()->{
            try{
                JSONObject snapshot=StudySync.capture(prefs);
                String local=StudySync.canonical(snapshot);
                StudySync.Result result=StudySync.exchange(new NativeCloudClient(a),session,snapshot,
                        prefs.getString(StudySync.BASE,"{}"),prefs.getLong(StudySync.REV,0));
                a.runOnUiThread(()->{
                    a.syncBusy=false;
                    if(current!=session||a.isFinishing()||a.isDestroyed())return;
                    try{
                        if(!local.equals(StudySync.canonical(StudySync.capture(prefs)))){notifyUser(a,a.locale.cloud("pending"));return;}
                        if(!StudySync.install(prefs,result.data,result.revision))throw new java.io.IOException();
                        a.retryCount=0;
                        notifyUser(a,a.locale.cloud("sync")+" ✓");
                        if(!local.equals(StudySync.canonical(result.data)))switchTo(a,session);
                    }catch(Exception ignored){notifyUser(a,a.locale.cloud("pending"));}
                });
            }catch(Exception error){
                a.runOnUiThread(()->{
                    a.syncBusy=false;
                    if(current==session&&!a.isFinishing()&&!a.isDestroyed()&&request==a.syncRequest
                            &&error instanceof java.io.IOException&&!(error instanceof NativeCloudClient.Conflict)
                            &&a.retryCount<3){
                        long delay=5000L << a.retryCount++;
                        a.catalogHandler.postDelayed(()->{
                            if(current==session&&request==a.syncRequest&&a.hasWindowFocus()&&a.page==5)sync(a,session);
                        },delay);
                    }
                    if(current==session&&!a.isFinishing()&&!a.isDestroyed())
                        notifyUser(a,error instanceof NativeCloudClient.Conflict?a.locale.cloud("conflict"):a.locale.cloud("pending"));
                });
            }
        });
    }
    static void suggest(MainActivity a,EditText[] fields,String[] keys,Spinner language){
        NativeCloudClient.Session session=a.accountSession;
        if(session==null||session!=current||!a.getPackageName().endsWith(".dev"))return;
        String word=fields[0].getText().toString().trim();
        if(word.isEmpty()||word.length()>80){notifyUser(a,a.locale.cloud("word"));return;}
        int index=language.getSelectedItemPosition();
        if(index<0)return;
        a.dialog().setTitle("AI · QA").setMessage(a.locale.cloud("aiConsent"))
        .setNegativeButton(android.R.string.cancel,null)
        .setPositiveButton(android.R.string.ok,(d,i)->a.worker.execute(()->{
            try{
                JSONObject input=new JSONObject().put("word",word).put("language",NativeLocale.CODES[index]);
                JSONObject response=new JSONObject(new NativeCloudClient(a).request(
                        "/functions/v1/word-suggestion","POST",session.accessToken,input));
                a.runOnUiThread(()->{
                    if(a.isDestroyed()||a.isFinishing()||session!=current||!fields[0].isAttachedToWindow()
                            ||!word.equals(fields[0].getText().toString().trim())||index!=language.getSelectedItemPosition())return;
                    for(int n=1;n<=5;n++){
                        String value=response.optString(keys[n],"").trim();
                        if(fields[n].length()==0&&value.length()<=450)fields[n].setText(value);
                    }
                    notifyUser(a,a.locale.cloud("review"));
                });
            }catch(Exception ignored){
                a.runOnUiThread(()->{if(!a.isDestroyed()&&session==current)notifyUser(a,a.locale.cloud("unavailable"));});
            }
        })).show();
    }
}
