package com.bilgepanter.deutschnivo.preview;

import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.net.*;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.Pattern;

/** Only anonymous, explicitly shared vocabulary. Never sends credentials or accesses a web UI. */
final class CatalogRepository {
    private static final String ORIGIN="https://cciwxluamfmywgqlsqbw.supabase.co";
    private static final int PAGE=200, MAX_ROWS=20000, MAX_BYTES=12_000_000;
    private static final String FIELDS="id,word,meaning,explanation,syn,coll,example,category,priority,owner_id";
    private static final Pattern REJECT=Pattern.compile("(?iu)\\b(?:hurens(?:ohn|öhne)|fotze[n]?|wichser[n]?|drecksau|schlampe[n]?|miststück[e]?|arschloch|arschlöcher|fick(?:en| dich)|motherfucker|nigger[s]?)\\b");
    static final String[] TEXT_FIELDS={"word","meaning","explanation","syn","coll","example","category"};
    private final Context context;
    private final AtomicFile cache;
    CatalogRepository(Context context) {
        this.context=context.getApplicationContext();
        cache=new AtomicFile(new File(this.context.getFilesDir(),"public-catalog.json"));
    }
    ArrayList<JSONObject> load() throws IOException, JSONException {
        try {
            ArrayList<JSONObject> rows=parse(new JSONArray(new String(cache.readFully(),StandardCharsets.UTF_8)));
            if(!rows.isEmpty())return rows;
        } catch(Exception ignored) { /* validated bundled fallback */ }
        JSONArray bundled=new JSONArray();
        for(int i=1;i<=6;i++)try(InputStream in=context.getAssets().open("vocabulary-"+i+".json")){
            JSONArray part=new JSONArray(read(in));
            for(int j=0;j<part.length();j++)bundled.put(part.getJSONObject(j));
        }
        return parse(bundled);
    }
    ArrayList<JSONObject> refresh() throws IOException, JSONException {
        Properties p=new Properties();
        try(InputStream in=context.getAssets().open("public-endpoint.properties")){p.load(in);}
        String key=p.getProperty("key","");
        if(!ORIGIN.equals(p.getProperty("origin"))||!key.startsWith("sb_publishable_"))throw new IOException("Invalid public configuration");
        JSONArray all=new JSONArray();
        int last=0;
        for(int page=0;page<=MAX_ROWS/PAGE;page++){
            String url=ORIGIN+"/rest/v1/deutschakademie_cards?select="+FIELDS+"&owner_id=is.null&id=gt."+last+"&order=id.asc&limit="+PAGE;
            HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
            c.setRequestMethod("GET"); c.setRequestProperty("apikey",key); c.setRequestProperty("Accept","application/json");
            c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(false);
            JSONArray chunk;
            try {
                if(c.getResponseCode()!=200)throw new IOException("Public catalog request rejected");
                try(InputStream in=c.getInputStream()){chunk=new JSONArray(read(in));}
            } finally {c.disconnect();}
            if(chunk.length()>PAGE)throw new IOException("Unexpected page size");
            for(int j=0;j<chunk.length();j++){
                JSONObject row=chunk.getJSONObject(j);
                if(!row.has("owner_id")||!row.isNull("owner_id"))throw new IOException("Non-public row rejected");
                int id=row.getInt("id");
                if(id<=last)throw new IOException("Invalid pagination");
                last=id;row.remove("owner_id");all.put(row);
            }
            if(all.length()>MAX_ROWS)throw new IOException("Catalog too large");
            if(chunk.length()<PAGE){
                ArrayList<JSONObject> cleaned=parse(all);
                if(cleaned.isEmpty())throw new IOException("Empty catalog");
                byte[] bytes=new JSONArray(cleaned).toString().getBytes(StandardCharsets.UTF_8);
                if(bytes.length>MAX_BYTES)throw new IOException("Catalog too large");
                FileOutputStream out=cache.startWrite();
                try {out.write(bytes);cache.finishWrite(out);}catch(IOException e){cache.failWrite(out);throw e;}
                return cleaned;
            }
        }
        throw new IOException("Incomplete catalog");
    }
    static boolean meaningMatches(JSONObject fact,String meaning){
        if(fact.has("meaning"))return meaning.equals(fact.optString("meaning"));
        try{
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256").digest(meaning.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex=new StringBuilder(64);
            for(byte b:digest)hex.append(Character.forDigit((b&255)>>>4,16)).append(Character.forDigit(b&15,16));
            return hex.toString().equals(fact.optString("meaning_sha"));
        }catch(java.security.NoSuchAlgorithmException ignored){return false;}
    }
    private ArrayList<JSONObject> parse(JSONArray raw) throws JSONException,IOException {
        ArrayList<JSONObject> result=new ArrayList<>();HashSet<Integer> ids=new HashSet<>();
        JSONObject facts = new JSONObject();
        try(InputStream input=context.getAssets().open("word-facts.json")){
            facts=new JSONObject(read(input));
        }catch(IOException|JSONException ignored){ /* Optional overlay. Keep base cards. */ }
        if(raw.length()==0||raw.length()>MAX_ROWS)throw new IOException("Invalid catalog size");
        for(int i=0;i<raw.length();i++){
            JSONObject row=raw.getJSONObject(i);
            if(row.has("owner_id")&&!row.isNull("owner_id"))throw new IOException("Non-public row rejected");
            int id=row.getInt("id");
            if(id<=0||!ids.add(id)||row.optString("word","").trim().isEmpty()||row.optString("meaning","").trim().isEmpty())throw new IOException("Invalid catalog row");
            JSONObject clean=new JSONObject(); clean.put("id",id);clean.put("priority",row.optInt("priority",0));
            boolean rejected=false;
            for(String field:TEXT_FIELDS){
                String value=row.isNull(field)?"":row.optString(field,"");
                if(value.length()>30000)throw new IOException("Oversized text");
                if(REJECT.matcher(value).find())rejected=true;
                clean.put(field,value);
            }
            JSONObject fact=facts.optJSONObject(Integer.toString(id));
            if(fact!=null && clean.getString("word").equals(fact.optString("word"))
                    && meaningMatches(fact,clean.getString("meaning"))){
                for(String key:new String[]{"cefr_level","cefr_source","topic","pos","plural","present","preterite","perfect","valency","hint_symbol"})
                    if(fact.has(key))clean.put(key,fact.getString(key));
            }
            if(!clean.optString("cefr_level").matches("[ABC][12]")){
                clean.put("cefr_level",CefrEstimate.level(clean.getString("word"),clean.optString("category")));clean.put("cefr_source","estimated");
            }
            if(!rejected)result.add(clean);
        }
        return result;
    }
    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
        while((n=in.read(b))!=-1){if(out.size()+n>MAX_BYTES)throw new IOException("Response too large");out.write(b,0,n);}
        return new String(out.toByteArray(),StandardCharsets.UTF_8);
    }
}
