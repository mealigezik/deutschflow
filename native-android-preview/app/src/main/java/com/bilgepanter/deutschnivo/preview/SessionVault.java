package com.bilgepanter.deutschnivo.preview;
import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Account-scoped credential envelope. No plaintext credentials on disk, no backup. */
final class SessionVault {
    static final String ALIAS="dn_native_session_v1", PREF="dn_session_vault_v1";
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREF,Context.MODE_PRIVATE);}
    private static SecretKey key(boolean create)throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        java.security.Key existing=ks.getKey(ALIAS,null);
        if(existing instanceof SecretKey)return (SecretKey)existing;
        if(!create)return null;
        KeyGenerator g=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).setRandomizedEncryptionRequired(true).build());
        return g.generateKey();
    }
    private static byte[] aad(Context c){return (c.getPackageName()+":session-v1").getBytes(StandardCharsets.UTF_8);}
    static synchronized boolean save(Context c,NativeCloudClient.Session s){
        if(s==null||s.refreshToken==null||s.refreshToken.isEmpty())return false;
        try{
            JSONObject data=new JSONObject().put("uid",s.uid).put("access",s.accessToken).put("refresh",s.refreshToken).put("expiry",s.expiresAt);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.ENCRYPT_MODE,key(true));cipher.updateAAD(aad(c));
            byte[] encrypted=cipher.doFinal(data.toString().getBytes(StandardCharsets.UTF_8));
            return prefs(c).edit().putString("iv",Base64.encodeToString(cipher.getIV(),Base64.NO_WRAP))
                .putString("cipher",Base64.encodeToString(encrypted,Base64.NO_WRAP)).commit();
        }catch(Exception e){return false;}
    }
    static synchronized NativeCloudClient.Session load(Context c){
        try{
            String iv=prefs(c).getString("iv",""),data=prefs(c).getString("cipher","");if(iv.isEmpty()||data.isEmpty())return null;
            SecretKey key=key(false);if(key==null)return null;
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");cipher.init(Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,Base64.decode(iv,Base64.NO_WRAP)));cipher.updateAAD(aad(c));
            JSONObject row=new JSONObject(new String(cipher.doFinal(Base64.decode(data,Base64.NO_WRAP)),StandardCharsets.UTF_8));
            NativeCloudClient.Session s=new NativeCloudClient.Session(row.getString("access"),row.getString("uid"));
            s.setRefresh(row.getString("refresh"),row.getLong("expiry"));return s;
        }catch(Exception e){return null;}
    }
    static synchronized boolean clear(Context c){return prefs(c).edit().clear().commit();}
}
