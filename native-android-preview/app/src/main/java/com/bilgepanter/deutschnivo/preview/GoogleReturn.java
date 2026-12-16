package com.bilgepanter.deutschnivo.preview;

import android.app.Activity;
import android.os.Bundle;
import android.net.Uri;
import org.json.JSONObject;

/** HTTPS App Link PKCE callback. Never put tokens in intents, logs, or preferences. */
public final class GoogleReturn extends Activity {
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        Uri uri=getIntent().getData();
        setIntent(new android.content.Intent());
        if(uri==null||!uri.isHierarchical()||uri.getFragment()!=null||
                !CloudAccount.CALLBACK.equals(uri.buildUpon().clearQuery().build().toString())||
                uri.getQueryParameters("code").size()!=1){finish();return;}
        String code=uri.getQueryParameter("code");
        String verifier=CloudAccount.takeVerifier();
        if(verifier==null||code==null||code.length()>512||code.isEmpty()){finish();return;}
        new Thread(()->{
            try{
                NativeCloudClient api=new NativeCloudClient(this);
                JSONObject body=new JSONObject().put("auth_code",code).put("code_verifier",verifier);
                JSONObject reply=new JSONObject(api.request("/auth/v1/token?grant_type=pkce","POST",null,body));
                NativeCloudClient.Session verified=api.verifySession(reply.getString("access_token"));
                if(!verified.uid.equals(reply.getJSONObject("user").getString("id")))throw new SecurityException();
                runOnUiThread(()->{
                    if(!isFinishing()&&!isDestroyed()&&CloudAccount.current==null)CloudAccount.switchTo(this,verified);
                });
            }catch(Exception ignored){runOnUiThread(()->{
                android.widget.Toast.makeText(this,"Google sign-in failed",android.widget.Toast.LENGTH_LONG).show();
                finish();
            });}
        }).start();
    }
}
