package com.bilgepanter.deutschnivo.preview;

import android.content.Context;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

final class NativeLocale {
    static final String[] CODES={"en","de","tr","ar","bg","es","fa","fr","hi","ko","pl","pt","ro","ru","uk","zh"};
    static final String[] NAMES={"English","Deutsch","Türkçe","العربية","Български","Español","فارسی","Français","हिन्दी","한국어","Polski","Português","Română","Русский","Українська","简体中文"};
    static final String[] FLAGS={"🇬🇧","🇩🇪","🇹🇷","🇸🇦","🇧🇬","🇪🇸","🇮🇷","🇫🇷","🇮🇳","🇰🇷","🇵🇱","🇵🇹","🇷🇴","🇷🇺","🇺🇦","🇨🇳"};
    final Context context; final JSONObject core, nativeStrings, english;
    private JSONObject pack=new JSONObject();
    final JSONObject extraStrings, cloudStrings, supplementalCards, englishCorrections;
    String cloud(String key){
        String value=lookup(cloudStrings.optJSONObject(language),key);
        return value.isEmpty()?lookup(cloudStrings.optJSONObject("en"),key):value;
    }
    String language="en";
    NativeLocale(Context c){
        context=c;
        JSONObject supplement=read("native-card-supplement.json");supplementalCards=supplement.optJSONObject("cards");englishCorrections=supplement.optJSONObject("englishCorrections");cloudStrings=read("native-cloud.json");core=read("native-core.json");nativeStrings=read("native-ui.json");english=read("translations/en.json").optJSONObject("ui");extraStrings=read("native-next-ui.json");
    }
    static boolean supports(String code){return Arrays.asList(CODES).contains(code);}
    static String name(String code){int i=Arrays.asList(CODES).indexOf(code);return NAMES[i<0?0:i];}
    void set(String code){language=supports(code)?code:"en";pack=language.equals("tr")||language.equals("de")?new JSONObject():read("translations/"+language+".json");}
    boolean rtl(){return language.equals("ar")||language.equals("fa");}
    JSONObject read(String asset){
        try(InputStream in=context.getAssets().open(asset);ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int count;while((count=in.read(buf))!=-1)bytes.write(buf,0,count);
            return new JSONObject(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
        }catch(Exception e){return new JSONObject();}
    }
    String lookup(JSONObject dictionary,String k){return dictionary==null?"":dictionary.optString(k,"");}
    String t(String key){
        if(language.equals("tr"))return key.equals("ChatGPT · Yeni kelimeler")?"Yeni kelimeler":key;
        String s=lookup(nativeStrings.optJSONObject(language),key);
        if(s.isEmpty())s=lookup(core.optJSONObject(language),key);
        if(s.isEmpty())s=lookup(pack.optJSONObject("ui"),key);
        if(s.isEmpty())s=lookup(nativeStrings.optJSONObject("en"),key);
        if(s.isEmpty())s=lookup(english,key);
        return s.isEmpty()?"—":s.trim();
    }
    String extra(String turkish,String german,String englishText){
        if(language.equals("tr"))return turkish;
        if(language.equals("de"))return german;
        String s=lookup(extraStrings.optJSONObject(language),englishText);
        if(s.isEmpty())s=lookup(nativeStrings.optJSONObject(language),turkish);
        if(s.isEmpty())s=lookup(core.optJSONObject(language),turkish);
        if(s.isEmpty())s=lookup(pack.optJSONObject("ui"),turkish);
        return s.isEmpty()?englishText:s;
    }
    private boolean matchesSource(JSONObject row,JSONObject card){
        return row!=null&&row.optString("word").equals(card.optString("word"))&&row.optString("source").equals(card.optString("meaning"));
    }
    private JSONObject supplemental(JSONObject card){
        JSONObject row=supplementalCards==null?null:supplementalCards.optJSONObject(card.optString("id"));
        return matchesSource(row,card)?row:null;
    }
    private JSONObject translation(JSONObject card){
        JSONObject corrected=language.equals("en")&&englishCorrections!=null?englishCorrections.optJSONObject(card.optString("id")):null;
        if(matchesSource(corrected,card))return corrected;
        JSONObject cards=pack.optJSONObject("cards");
        JSONObject row=cards==null?null:cards.optJSONObject(card.optString("id"));
        JSONObject entry=supplemental(card);
        if(matchesSource(row,card)&&!row.optString("meaning").trim().isEmpty()&&(entry==null||!entry.optBoolean("correction",false)))return row;
        if(entry==null)return null;
        String meaning=lookup(entry.optJSONObject("meaning"),language);
        if(meaning.trim().isEmpty())return null;
        try{return new JSONObject().put("meaning",meaning);}catch(JSONException ignored){return null;}
    }
    String germanExample(JSONObject card){
        String original=card.optString("example","");
        JSONObject entry=supplemental(card);
        if(entry!=null&&original.equals(entry.optString("originalExample")))return entry.optString("germanExample");
        return original;
    }
    boolean localCard(JSONObject card){return card.optString("id").startsWith("local:");}
    String meaningLanguage(JSONObject card){if(!localCard(card))return translated(card)?language:"de";String source=card.optString("meaning_language","tr");if(language.equals(source))return source;return card.optString("explanation").trim().isEmpty()?source:"de";}
    String meaning(JSONObject card){
        if(localCard(card))return meaningLanguage(card).equals("de")&&!card.optString("meaning_language","tr").equals("de")?card.optString("explanation"):card.optString("meaning");
        if(language.equals("tr"))return card.optString("meaning");
        if(language.equals("de"))return card.optString("explanation");
        JSONObject row=translation(card);
        String s=row==null?"":row.optString("meaning","");
        return s.trim().isEmpty()?card.optString("explanation"):s;
    }
    boolean translated(JSONObject card){if(localCard(card))return language.equals(meaningLanguage(card));JSONObject row=translation(card);return language.equals("tr")||language.equals("de")||(row!=null&&!row.optString("meaning","").trim().isEmpty());}
    String synonyms(JSONObject card){String text=card.optString("syn");return language.equals("tr")?text:text.replaceAll("\\([^)]*\\)","").replaceAll(" +"," ").trim();}
    String example(JSONObject card){
        String original=card.optString("example","");
        if(localCard(card)){if(language.equals(card.optString("meaning_language","tr")))return original;StringBuilder local=new StringBuilder();for(String line:original.split("\\n")){int split=line.indexOf(" = ");String de=split>=0?line.substring(0,split):line;if(!de.trim().isEmpty()){if(local.length()>0)local.append("\n");local.append(de.trim());}}return local.toString();}
        JSONObject row=translation(card);
        if(!language.equals("tr")&&row!=null&&original.equals(row.optString("originalExample"))&&!row.optString("example","").isEmpty())return row.optString("example");
        JSONObject entry=supplemental(card);
        if(entry!=null&&original.equals(entry.optString("originalExample"))){
            String german=entry.optString("germanExample");
            if(language.equals("tr"))return german+" = "+entry.optString("turkishExample");
            String corrected=lookup(entry.optJSONObject("examples"),language);
            if(!corrected.trim().isEmpty())return german+" = "+corrected;
            if(language.equals("en"))return german+" = "+entry.optString("englishExample");
            return german;
        }
        if(language.equals("tr"))return original;
        if(!original.contains(" = "))return original;
        StringBuilder b=new StringBuilder();for(String line:original.split("\\n")){int split=line.indexOf(" = ");String de=split>=0?line.substring(0,split):line;if(split>=0&&!de.trim().isEmpty()){if(b.length()>0)b.append("\n\n");b.append(de.trim());}}
        return b.toString();
    }
}
