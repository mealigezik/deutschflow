package com.bilgepanter.deutschnivo.preview;
import java.text.Normalizer;
import java.util.*;
/** Transparent fallback, never an official CEFR classification. No network or model dependency. */
final class CefrEstimate {
    private static final Set<String> BASIC=new HashSet<>(Arrays.asList("ich","du","er","sie","es","wir","ihr","sein","haben","kommen","gehen","machen","essen","trinken","haus","buch","tag","nacht","wasser","brot","mutter","vater","kind","gut","schlecht","groß","klein","hallo","danke","bitte","heute","morgen","ja","nein","und","oder"));
    private static final Set<String> ELEMENTARY=new HashSet<>(Arrays.asList("einkaufen","aufstehen","anrufen","ausgehen","mitkommen","aufmachen","zumachen","bezahlen","bestellen","warten","suchen","finden","reisen","lernen","wohnen","arbeiten","schule","bahnhof","wohnung","termin","kleidung","wetter","urlaub","frühstück","schlafen","lesen","schreiben","sprechen","fragen","antworten"));
    static String level(String word,String category){
        String w=Normalizer.normalize(word==null?"":word,Normalizer.Form.NFC).toLowerCase(Locale.GERMAN).trim().replaceAll("^(der|die|das|ein|eine)\\s+","");
        if(BASIC.contains(w))return "A1";
        if(ELEMENTARY.contains(w))return "A2";
        String t=category==null?"":category.toLowerCase(Locale.ROOT);
        if(w.matches(".*(?:phänomen|paradigma|epistem|jurisprudenz|hypothese|diskrepanz|interdisziplin|konzeptualis|widerspruchsfrei|verhältnismäßig|plasm[a-zäöü]+|ingenieurwesen).*"))return "C1";
        if(w.matches(".*(?:ung|keit|heit|ität|ismus|schaft|tion|sion|nis)$")||w.length()>17||w.matches(".*\\b(?:infolgedessen|angesichts|demzufolge|gleichwohl|inwieweit|wenngleich)\\b.*"))return "B2";
        if(t.contains("testdaf")||t.contains("akadem")||t.contains("statistik")||t.contains("grafik")||t.contains("technik")||t.contains("studium"))return "B2";
        return "B1";
    }
    private CefrEstimate(){}
}
