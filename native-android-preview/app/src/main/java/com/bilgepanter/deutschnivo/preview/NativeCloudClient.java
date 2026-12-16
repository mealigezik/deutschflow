package com.bilgepanter.deutschnivo.preview;

import android.content.Context;
import org.json.*;
import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.UUID;

/** HTTPS access for the current authenticated account only. */
final class NativeCloudClient {
    static final String ORIGIN="https://cciwxluamfmywgqlsqbw.supabase.co";
    static final int MAX_BYTES=2_097_152;
    final String key;
    NativeCloudClient(Context context) throws IOException {
        Properties p=new Properties();
        try(InputStream in=context.getAssets().open("public-endpoint.properties")){p.load(in);}
        key=p.getProperty("key","");
        if(!ORIGIN.equals(p.getProperty("origin"))||!key.startsWith("sb_publishable_"))throw new IOException("Invalid public configuration");
    }
    static final class State {
        final long revision;
        final JSONObject payload;
        State(long revision,JSONObject payload){this.revision=revision;this.payload=payload;}
    }
    static final class Session {
        volatile String accessToken,refreshToken="";
        final String uid;
        volatile long expiresAt=0;
        Session(String accessToken,String uid){
            if(accessToken==null||accessToken.isEmpty()||accessToken.indexOf('\r')>=0||accessToken.indexOf('\n')>=0)throw new IllegalArgumentException("Invalid access token");
            this.accessToken=accessToken;
            this.uid=UUID.fromString(uid).toString();
        }
        void setRefresh(String token,long expiry){if(token==null||token.isEmpty()||token.length()>8192||token.indexOf('\r')>=0||token.indexOf('\n')>=0)throw new IllegalArgumentException("Invalid refresh token");refreshToken=token;expiresAt=expiry;}
    }
    static final class Conflict extends IOException {Conflict(){super("Cloud revision changed");}}
    String request(String path,String method,String token,JSONObject body) throws IOException {
        if(!path.startsWith("/auth/v1/")&&!path.startsWith("/rest/v1/")&&!path.equals("/functions/v1/word-suggestion"))throw new IOException("Invalid endpoint");
        HttpsURLConnection c=(HttpsURLConnection)new URL(ORIGIN+path).openConnection();
        c.setRequestMethod(method);c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(12000);
        c.setRequestProperty("apikey",key);c.setRequestProperty("Accept","application/json");
        if(token!=null)c.setRequestProperty("Authorization","Bearer "+token);
        try{
            if(body!=null){byte[] data=body.toString().getBytes(StandardCharsets.UTF_8);if(data.length>MAX_BYTES)throw new IOException("Request too large");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.setFixedLengthStreamingMode(data.length);try(OutputStream out=c.getOutputStream()){out.write(data);}}
            int code=c.getResponseCode();if(code<200||code>=300)throw new IOException("Cloud request failed ("+code+")");
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];int n;while((n=in.read(buffer))!=-1){if(out.size()+n>MAX_BYTES+4096)throw new IOException("Response too large");out.write(buffer,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);
            }
        }finally{c.disconnect();}
    }
    Session verifySession(String accessToken) throws IOException,JSONException {
        if(accessToken==null||accessToken.isEmpty()||accessToken.indexOf('\r')>=0||accessToken.indexOf('\n')>=0)throw new IOException("Invalid session");
        JSONObject user=new JSONObject(request("/auth/v1/user","GET",accessToken,null));
        return new Session(accessToken,user.getString("id"));
    }
    Session fromAuthReply(JSONObject reply)throws IOException,JSONException{
        Session verified=verifySession(reply.getString("access_token"));
        if(!verified.uid.equals(reply.getJSONObject("user").getString("id")))throw new SecurityException("Account mismatch");
        long seconds=reply.optLong("expires_in",3600);
        if(seconds<1||seconds>604800)throw new IOException("Invalid token lifetime");
        verified.setRefresh(reply.getString("refresh_token"),System.currentTimeMillis()+seconds*1000L);
        return verified;
    }
    Session renew(Session session)throws IOException,JSONException{
        if(session.refreshToken.isEmpty())throw new IOException("Sign-in required");
        Session fresh=fromAuthReply(new JSONObject(request("/auth/v1/token?grant_type=refresh_token","POST",null,new JSONObject().put("refresh_token",session.refreshToken))));
        if(!session.uid.equals(fresh.uid))throw new SecurityException("Account mismatch");
        return fresh;
    }
    State read(Session session) throws IOException,JSONException {
        JSONArray rows=new JSONArray(request("/rest/v1/deutschnivo_native_state_v1?select=user_id,revision,payload&user_id=eq."+session.uid,"GET",session.accessToken,null));
        if(rows.length()==0)return new State(0,new JSONObject().put("schema",1));
        if(rows.length()!=1)throw new IOException("Unexpected cloud record count");
        JSONObject row=rows.getJSONObject(0);
        if(!session.uid.equals(row.getString("user_id")))throw new IOException("Account mismatch");
        long rev=row.getLong("revision");JSONObject payload=row.getJSONObject("payload");
        if(rev<1||payload.optInt("schema")!=1)throw new IOException("Unsupported state schema");
        return new State(rev,payload);
    }
    long compareAndSet(Session session,long expected,JSONObject payload) throws IOException,JSONException {
        if(expected<0||payload==null||payload.optInt("schema")!=1)throw new IOException("Invalid state");
        JSONObject body=new JSONObject().put("p_expected",expected).put("p_payload",payload);
        JSONArray rows=new JSONArray(request("/rest/v1/rpc/deutschnivo_native_state_cas","POST",session.accessToken,body));
        if(rows.length()==0)throw new Conflict();
        if(rows.length()!=1)throw new IOException("Unexpected write response");
        long rev=rows.getJSONObject(0).getLong("revision");if(rev!=expected+1)throw new IOException("Unexpected revision");return rev;
    }
}
