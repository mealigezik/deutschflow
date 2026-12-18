package com.bilgepanter.deutschnivo.preview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Native Android views. Shared-catalog refresh only; learning progress stays on this device. */
public final class MainActivity extends Activity {
    NativeCloudClient.Session accountSession;
    boolean syncBusy;
    int syncRequest,retryCount;
    int BG=0xff111925, PANEL=0xff1b2636, EDGE=0xff354358, GOLD=0xfff9bb19, WHITE=0xfff8fafc, MUTED=0xffa6b3c6;
    static final int BRAND=0xfff9bb19, INK=0xff142235, MINT=0xff69ddb0;
    boolean light=false, motion=true, haptics=false, soundEffects=false, flipping=false;
    int DAILY_GOAL=20;
    final ArrayList<String> sessionIds=new ArrayList<>();
    String sessionTitle="";
    boolean reverseCards=false, visualHints=true;
    float germanSpeechRate=.92f;
    String preferredGermanVoice="";
    final String[] hintKeys={"","mountain","fork","sprout","balance","link","clock","shield","book","home","check"};
    String hintKey(JSONObject card){
        if(card.has("hint_symbol")){String explicit=val(card,"hint_symbol");if(Arrays.asList(hintKeys).contains(explicit))return explicit;}
        switch(val(card,"word").trim().toLowerCase(Locale.GERMAN)){
            case "die herausforderung":case "überwinden":case "bewältigen":case "das hindernis":return "mountain";
            case "die entscheidung":case "entscheiden":case "die alternative":return "fork";
            case "die entwicklung":case "wachsen":case "das wachstum":return "sprout";
            case "die verantwortung":case "die gerechtigkeit":case "abwägen":return "balance";
            case "der zusammenhang":case "die verbindung":case "verknüpfen":return "link";
            case "die zeit":case "die frist":case "die dauer":return "clock";
            case "der schutz":case "schützen":case "die sicherheit":return "shield";
            case "das buch":case "lesen":return "book";
            case "das haus":case "das zuhause":return "home";
            case "überprüfen":case "die überprüfung":return "check";
            default:return "";
        }
    }
    static final int REMINDER_PERMISSION=1403;
    void reminderSetting(LinearLayout p){
        Switch sw=new Switch(this);sw.setText(ui("Günlük hatırlatma","Tägliche Erinnerung","Daily reminder"));sw.setTextColor(WHITE);sw.setMinHeight(dp(48));sw.setChecked(prefs.getBoolean(StudyReminderReceiver.ENABLED,false)&&StudyReminderReceiver.permitted(this));
        sw.setOnCheckedChangeListener((v,on)->{
            if(on&&android.os.Build.VERSION.SDK_INT>=33&&checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS},REMINDER_PERMISSION);return;}
            if(on&&!StudyReminderReceiver.permitted(this)){Toast.makeText(this,ui("Bildirim iznini cihaz ayarlarından aç.","Aktiviere Benachrichtigungen in den Geräteeinstellungen.","Enable notifications in device settings."),Toast.LENGTH_LONG).show();sw.setChecked(false);return;}
            prefs.edit().putBoolean(StudyReminderReceiver.ENABLED,on).apply();StudyReminderReceiver.schedule(this);
        });add(p,sw,8);
        int h=prefs.getInt(StudyReminderReceiver.HOUR,19),m=prefs.getInt(StudyReminderReceiver.MINUTE,0);
        add(p,action(ui("Hatırlatma saati","Erinnerungszeit","Reminder time")+" · "+String.format(Locale.ROOT,"%02d:%02d",h,m),false,()->new android.app.TimePickerDialog(this,(view,hour,minute)->{prefs.edit().putInt(StudyReminderReceiver.HOUR,hour).putInt(StudyReminderReceiver.MINUTE,minute).apply();StudyReminderReceiver.schedule(this);render();},h,m,true).show()),6);
    }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results){
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REMINDER_PERMISSION){prefs.edit().putBoolean(StudyReminderReceiver.ENABLED,results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED&&StudyReminderReceiver.permitted(this)).apply();StudyReminderReceiver.schedule(this);render();}
    }
    void hintSetting(LinearLayout p){
        Switch sw=new Switch(this);sw.setText(ui("Görsel ipuçları","Bildhinweise","Visual hints"));sw.setTextColor(WHITE);sw.setChecked(visualHints);sw.setMinHeight(dp(48));sw.setOnCheckedChangeListener((v,on)->{visualHints=on;prefs.edit().putBoolean("visual_hints_v1",on).apply();});add(p,sw,8);
    }
    final HashSet<String> favoriteIds=new HashSet<>();
    final ArrayList<JSONObject> personalCards=new ArrayList<>();
    int sourceFilter=0;
    final LinkedHashMap<String,HashSet<String>> collections=new LinkedHashMap<>();
    static final int EXPORT_PERSONAL=1402;
    void loadCollections(){
        try{JSONObject data=new JSONObject(prefs.getString("collections_v1","{}"));Iterator<String> names=data.keys();while(names.hasNext()){String name=names.next();JSONArray ids=data.optJSONArray(name);if(ids==null)continue;HashSet<String> set=new HashSet<>();for(int i=0;i<ids.length();i++)set.add(ids.optString(i));collections.put(name,set);}}
        catch(JSONException e){android.util.Log.w("DeutschNivoNative","Collections could not be decoded");}
    }
    boolean saveCollections(LinkedHashMap<String,HashSet<String>> next){
        try{JSONObject data=new JSONObject();for(Map.Entry<String,HashSet<String>> e:next.entrySet())data.put(e.getKey(),new JSONArray(e.getValue()));if(!prefs.edit().putString("collections_v1",data.toString()).commit())return false;collections.clear();collections.putAll(next);return true;}
        catch(JSONException e){return false;}
    }
    LinkedHashMap<String,HashSet<String>> copyCollections(){
        LinkedHashMap<String,HashSet<String>> next=new LinkedHashMap<>();for(Map.Entry<String,HashSet<String>> e:collections.entrySet())next.put(e.getKey(),new HashSet<>(e.getValue()));return next;
    }
    void collectionNameDialog(String existing){
        EditText name=new EditText(this);name.setSingleLine(true);name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});name.setText(existing==null?"":existing);
        AlertDialog d=dialog().setTitle(existing==null?ui("Yeni koleksiyon","Neue Sammlung","New collection"):ui("Koleksiyonu yeniden adlandır","Sammlung umbenennen","Rename collection")).setView(name).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Kaydet"),null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String value=name.getText().toString().trim();if(value.isEmpty()){name.setError(ui("Zorunlu","Erforderlich","Required"));return;}
            for(String old:collections.keySet())if(!old.equals(existing)&&old.equalsIgnoreCase(value)){name.setError(ui("Bu ad zaten var","Name bereits vorhanden","Name already exists"));return;}
            LinkedHashMap<String,HashSet<String>> next=copyCollections();HashSet<String> members=existing==null?new HashSet<>():next.remove(existing);next.put(value,members==null?new HashSet<>():members);
            if(saveCollections(next)){d.dismiss();manageCollections();}else Toast.makeText(this,ui("Kaydedilemedi","Speichern fehlgeschlagen","Save failed"),Toast.LENGTH_LONG).show();
        }));d.show();
    }
    void manageCollections(){
        openStudy(ui("Koleksiyonlarım","Meine Sammlungen","My collections"),body->{
            add(body,action(ui("Yeni koleksiyon","Neue Sammlung","New collection"),true,()->{closeStudy();collectionNameDialog(null);}),4);
            for(String name:collections.keySet()){
                HashSet<String> ids=collections.get(name);int count=0;for(JSONObject card:cards)if(ids.contains(val(card,"id")))count++;
                add(body,action(name+" · "+count,false,()->{
                    String[] options={ui("Kart çalış","Karten lernen","Study cards"),ui("Yeniden adlandır","Umbenennen","Rename"),ui("Koleksiyonu sil","Sammlung löschen","Delete collection")};
                    dialog().setTitle(name).setItems(options,(d,i)->{
                        if(i==0){ArrayList<JSONObject> pool=new ArrayList<>();for(JSONObject card:cards)if(ids.contains(val(card,"id")))pool.add(card);closeStudy();startSession(pool,name);}
                        else if(i==1){closeStudy();collectionNameDialog(name);}
                        else dialog().setTitle(options[2]+"?").setMessage(ui("Kelimeler silinmez.","Wörter bleiben erhalten.","Words will not be deleted.")).setNegativeButton(tr("İptal"),null).setPositiveButton(ui("Sil","Löschen","Delete"),(q,w)->{LinkedHashMap<String,HashSet<String>> next=copyCollections();next.remove(name);if(saveCollections(next))manageCollections();}).show();
                    }).show();
                }),8);
            }
        });
    }
    void editMembership(JSONObject card){
        if(collections.isEmpty()){Toast.makeText(this,ui("Önce koleksiyon oluştur.","Erstelle zuerst eine Sammlung.","Create a collection first."),Toast.LENGTH_LONG).show();return;}
        String id=val(card,"id");String[] names=collections.keySet().toArray(new String[0]);boolean[] checked=new boolean[names.length];for(int i=0;i<names.length;i++)checked[i]=collections.get(names[i]).contains(id);
        dialog().setTitle(ui("Koleksiyonlara ekle","Zu Sammlungen hinzufügen","Add to collections")).setMultiChoiceItems(names,checked,(d,i,on)->checked[i]=on).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Kaydet"),(d,w)->{
            LinkedHashMap<String,HashSet<String>> next=copyCollections();for(int i=0;i<names.length;i++){HashSet<String> set=next.get(names[i]);if(checked[i])set.add(id);else set.remove(id);}if(!saveCollections(next))Toast.makeText(this,ui("Kaydedilemedi","Speichern fehlgeschlagen","Save failed"),Toast.LENGTH_LONG).show();
        }).show();
    }
    Spinner selection(LinearLayout body,String heading,String[] labels,int index){
        add(body,label(heading,13,MUTED,true),10);Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,labels));spinner.setSelection(Math.max(0,Math.min(index,labels.length-1)));add(body,spinner,5);return spinner;
    }
    CheckBox[] checkOptions(LinearLayout body,String title,String[] names){
        add(body,label(title,13,MUTED,true),10);CheckBox[] checks=new CheckBox[names.length];LinearLayout line=null;
        for(int i=0;i<names.length;i++){if(i%2==0){line=row();add(body,line,0);}CheckBox b=new CheckBox(this);b.setText(names[i]);b.setTextColor(WHITE);b.setMinHeight(dp(44));line.addView(b,new LinearLayout.LayoutParams(0,-2,1));checks[i]=b;}return checks;
    }
    void showStudyBuilder(){
        applyPendingCatalog();LinearLayout body=column();body.setPadding(dp(18),dp(10),dp(18),dp(12));body.setBackgroundColor(BG);ScrollView sc=new ScrollView(this);sc.addView(body);
        String[] sourceNames={ui("Tüm kelimeler","Alle Wörter","All words"),ui("Ortak kelimeler","Gemeinsame Wörter","Shared words"),ui("Kişisel kelimeler","Meine Wörter","My words"),ui("Favoriler","Favoriten","Favorites")};
        Spinner source=selection(body,ui("Kelime kaynağı","Wortquelle","Word source"),sourceNames,sourceFilter);
        ArrayList<String> collKeys=new ArrayList<>(collections.keySet());ArrayList<String> collNames=new ArrayList<>();collNames.add(ui("Tümü","Alle","All"));collNames.addAll(collKeys);Spinner collection=selection(body,ui("Koleksiyon","Sammlung","Collection"),collNames.toArray(new String[0]),0);
        ArrayList<String> categories=new ArrayList<>();for(JSONObject card:cards){String category=card.optString("topic",val(card,"category"));if(!category.isEmpty()&&!categories.contains(category))categories.add(category);}Collections.sort(categories);
        ArrayList<String> topicNames=new ArrayList<>();topicNames.add(ui("Tümü","Alle","All"));for(String key:categories)topicNames.add(key.equals("personal")?ui("Kişisel","Persönlich","Personal"):key);
        Spinner topic=selection(body,ui("Konu / kategori","Thema / Kategorie","Topic / category"),topicNames.toArray(new String[0]),0);
        String[] levelKeys={"A1","A2","B1","B2","C1","C2",""};String[] levelNames={"A1","A2","B1","B2","C1","C2",ui("Bilinmiyor","Unbekannt","Unknown")};
        CheckBox[] levels=checkOptions(body,ui("Seviye (boş = tümü)","Niveau (leer = alle)","Level (empty = all)"),levelNames);
        String[] gradeLabels={tr("Tekrar"),tr("Zor"),tr("İyi"),tr("Kolay"),ui("Yeni","Neu","New"),ui("Eski derece yok","Ohne alte Bewertung","Legacy unrated")};
        CheckBox[] grades=checkOptions(body,ui("Zorluk (boş = tümü)","Bewertung (leer = alle)","Rating (empty = all)"),gradeLabels);
        Spinner amount=selection(body,ui("Kart sayısı","Kartenzahl","Number of cards"),new String[]{"10","20","50",ui("Tümü","Alle","All")},1);
        AlertDialog d=dialog().setTitle(ui("Kendi çalışmanı oluştur","Lernsitzung erstellen","Create study session")).setView(sc).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Başla"),null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            HashSet<String> selectedLevels=new HashSet<>();for(int i=0;i<levels.length;i++)if(levels[i].isChecked())selectedLevels.add(levelKeys[i]);
            boolean anyGrade=false;for(CheckBox check:grades)if(check.isChecked())anyGrade=true;
            ArrayList<JSONObject> pool=new ArrayList<>();for(JSONObject card:cards){String id=val(card,"id");if(!validSource(card,source.getSelectedItemPosition()))continue;
                int ci=collection.getSelectedItemPosition();if(ci>0&&!collections.get(collKeys.get(ci-1)).contains(id))continue;
                int ti=topic.getSelectedItemPosition();if(ti>0&&!card.optString("topic",val(card,"category")).equals(categories.get(ti-1)))continue;
                if(!selectedLevels.isEmpty()&&!selectedLevels.contains(cardLevel(card)))continue;
                if(anyGrade){ReviewScheduler.Rating g=lastGrades.get(id);int gi=g==null?(reviews.containsKey(id)?5:4):Arrays.asList(gradeValues).indexOf(g);if(gi<0||!grades[gi].isChecked())continue;}pool.add(card);
            }
            if(pool.isEmpty()){Toast.makeText(this,tr("Bu grupta henüz kart yok."),Toast.LENGTH_LONG).show();return;}
            long now=System.currentTimeMillis();pool.sort(Comparator.comparingLong(card->{ReviewScheduler.State s=reviews.get(val(card,"id"));return s==null?now:s.due;}));int[] counts={10,20,50,Integer.MAX_VALUE};int count=Math.min(pool.size(),counts[amount.getSelectedItemPosition()]);
            d.dismiss();startSession(new ArrayList<>(pool.subList(0,count)),ui("Kişisel çalışma","Eigene Lernsitzung","Custom study"));
        }));d.show();
    }
    void bulkPersonal(){
        EditText input=new EditText(this);input.setMinLines(5);input.setMaxLines(12);input.setGravity(Gravity.TOP);input.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(100000)});
        input.setHint(ui("Her satır: kelime = anlam","Pro Zeile: Wort = Bedeutung","One line: word = meaning"));
        AlertDialog d=dialog().setTitle(ui("Toplu kelime ekle","Wörter gesammelt hinzufügen","Bulk add words")).setView(input).setNegativeButton(tr("İptal"),null).setPositiveButton(ui("Kontrol et","Prüfen","Review"),null).create();
        d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            String[] lines=input.getText().toString().split("\\r?\\n");ArrayList<JSONObject> next=new ArrayList<>(personalCards);HashSet<String> seen=new HashSet<>();for(JSONObject old:next)seen.add(normalizePersonal(val(old,"word")));int added=0,duplicates=0;
            try{for(int i=0;i<lines.length;i++){String line=lines[i].trim();if(line.isEmpty())continue;String[] pair=line.contains("\t")?line.split("\t",2):line.split("\\s+=\\s+",2);
                    if(pair.length!=2||pair[0].trim().isEmpty()||pair[1].trim().isEmpty()||pair[0].trim().length()>250||pair[1].trim().length()>250||added>=200){input.setError(ui("Geçersiz satır: ","Ungültige Zeile: ","Invalid line: ")+(i+1));return;}
                    String word=pair[0].trim();if(!seen.add(normalizePersonal(word))){duplicates++;continue;}JSONObject card=new JSONObject().put("id","local:"+UUID.randomUUID()).put("word",word).put("meaning",pair[1].trim()).put("meaning_language",locale.language).put("category","personal").put("cefr_level",CefrEstimate.level(word,"personal")).put("cefr_source","estimated");next.add(card);added++;
                }
                if(added==0){input.setError(ui("Yeni kelime yok","Keine neuen Wörter","No new words"));return;}final int count=added,dupes=duplicates;
                dialog().setTitle(ui("Toplu eklemeyi onayla","Import bestätigen","Confirm import")).setMessage(count+" "+ui("yeni kelime","neue Wörter","new words")+" · "+dupes+" "+ui("mükerrer atlandı","Duplikate übersprungen","duplicates skipped")).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Kaydet"),(q,w)->{
                    if(persistPersonal(next)){d.dismiss();restoreAll("");page=2;sourceFilter=2;gradeFilter=null;legacyFilter=false;search="";render();}else Toast.makeText(this,ui("Kaydedilemedi","Speichern fehlgeschlagen","Save failed"),Toast.LENGTH_LONG).show();
                }).show();
            }catch(JSONException e){input.setError(ui("Geçersiz veri","Ungültige Daten","Invalid data"));}
        }));d.show();
    }
    String normalizePersonal(String value){return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFC).trim().toLowerCase(Locale.GERMAN).replaceAll("\\s+"," ");}
    void exportPersonal(){
        android.content.Intent intent=new android.content.Intent(android.content.Intent.ACTION_CREATE_DOCUMENT);intent.addCategory(android.content.Intent.CATEGORY_OPENABLE);intent.setType("text/csv");intent.putExtra(android.content.Intent.EXTRA_TITLE,"DeutschNivo-my-words.csv");try{startActivityForResult(intent,EXPORT_PERSONAL);}catch(android.content.ActivityNotFoundException e){Toast.makeText(this,ui("Dosya seçici bulunamadı","Dateiauswahl nicht verfügbar","File picker unavailable"),Toast.LENGTH_LONG).show();}
    }
    static String csvCell(String text){
        String probe=java.text.Normalizer.normalize(text,java.text.Normalizer.Form.NFKC);
        int i=0;
        while(i<probe.length()){
            char c=probe.charAt(i);
            if(!Character.isWhitespace(c)&&!Character.isSpaceChar(c)&&Character.getType(c)!=Character.FORMAT)break;
            i++;
        }
        if((i<probe.length()&&"=+-@".indexOf(probe.charAt(i))>=0)||text.startsWith("\t")||text.startsWith("\r")||text.startsWith("\n"))text="'"+text;
        return "\""+text.replace("\"","\"\"")+"\"";
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,android.content.Intent data){
        super.onActivityResult(requestCode,resultCode,data);if(requestCode!=EXPORT_PERSONAL||resultCode!=RESULT_OK||data==null||data.getData()==null)return;
        String[] fields={"word","meaning","meaning_language","explanation","syn","coll","example","cefr_level","cefr_source","hint_symbol","plural","present","preterite","perfect","valency","pos"};StringBuilder csv=new StringBuilder(android.text.TextUtils.join(",",fields)).append("\r\n");
        for(JSONObject card:personalCards){for(int i=0;i<fields.length;i++){if(i>0)csv.append(',');csv.append(csvCell(val(card,fields[i])));}csv.append("\r\n");}
        try(OutputStream out=getContentResolver().openOutputStream(data.getData())){if(out==null)throw new IOException("No output");out.write(csv.toString().getBytes(StandardCharsets.UTF_8));Toast.makeText(this,tr("Kaydedildi"),Toast.LENGTH_SHORT).show();}catch(IOException|SecurityException e){Toast.makeText(this,ui("Dışa aktarılamadı","Export fehlgeschlagen","Export failed"),Toast.LENGTH_LONG).show();}
    }
    String ui(String turkish,String german,String english){return locale.extra(turkish,german,english);}
    JSONObject exactSharedWord(String word){String q=normalizePersonal(word);if(q.isEmpty())return null;JSONObject found=null;for(JSONObject card:catalogOrder){if(normalizePersonal(val(card,"word")).equals(q)){if(found!=null)return null;found=card;}}return found;}
    String cardLevel(JSONObject card){
        String value=card.optString("cefr_level",card.optString("level","")).trim().toUpperCase(Locale.ROOT);
        return value.matches("A[12]|B[12]|C[12]")?value:"";
    }
    boolean isPersonal(JSONObject card){return card.optString("id").startsWith("local:");}
    boolean validSource(JSONObject card,int source){
        return source==0||source==1&&!isPersonal(card)||source==2&&isPersonal(card)||source==3&&favoriteIds.contains(card.optString("id"));
    }
    void loadPersonal(){
        try{
            JSONArray list=new JSONArray(prefs.getString("personal_cards_v1","[]"));
            HashSet<String> ids=new HashSet<>();
            for(int i=0;i<list.length();i++){
                JSONObject row=list.optJSONObject(i);
                if(row!=null&&isPersonal(row)&&!row.optString("word").trim().isEmpty()&&!row.optString("meaning").trim().isEmpty()&&ids.add(row.optString("id")))personalCards.add(row);
            }
        }catch(JSONException e){android.util.Log.w("DeutschNivoNative","Personal catalog could not be decoded");}
    }
    boolean persistPersonal(ArrayList<JSONObject> next){
        JSONArray a=new JSONArray();for(JSONObject row:next)a.put(row);
        if(!prefs.edit().putString("personal_cards_v1",a.toString()).commit())return false;
        personalCards.clear();personalCards.addAll(next);return true;
    }
    void restoreAll(String id){sessionIds.clear();sessionTitle="";orderRoute(id);save();}
    void startSession(List<JSONObject> pool,String title){
        applyPendingCatalog();sessionIds.clear();
        HashSet<String> available=new HashSet<>();for(JSONObject row:cards)available.add(val(row,"id"));
        for(JSONObject row:pool){String id=val(row,"id");if(available.contains(id)&&!sessionIds.contains(id))sessionIds.add(id);}
        if(sessionIds.isEmpty()){sessionTitle="";Toast.makeText(this,tr("Bu grupta henüz kart yok."),Toast.LENGTH_SHORT).show();return;}
        sessionTitle=title;restoreCard(sessionIds.get(0));save();go(1);
    }
    int sessionCount(){return sessionIds.isEmpty()?cards.size():sessionIds.size();}
    int sessionIndex(){if(sessionIds.isEmpty())return cursor;return Math.max(0,sessionIds.indexOf(val(cards.get(cursor),"id")));}
    void startGradeCards(ReviewScheduler.Rating g){ArrayList<JSONObject> pool=new ArrayList<>();for(JSONObject c:cards)if(lastGrades.get(val(c,"id"))==g)pool.add(c);startSession(pool,gradeTitle(g));}
    void endSession(){sessionIds.clear();sessionTitle="";go(3);}
    void chooseDailyGoal(){
        String[] options={"10","20","30","50"};int selected=Arrays.asList(options).indexOf(String.valueOf(DAILY_GOAL));
        dialog().setTitle(ui("Günlük hedef","Tagesziel","Daily goal")).setSingleChoiceItems(options,selected,(d,i)->{
            DAILY_GOAL=Integer.parseInt(options[i]);prefs.edit().putInt("daily_goal_v1",DAILY_GOAL).apply();d.dismiss();render();
        }).setNegativeButton(tr("İptal"),null).show();
    }
    void toggleFavorite(JSONObject card){
        String id=val(card,"id");if(!favoriteIds.add(id))favoriteIds.remove(id);
        prefs.edit().putStringSet("favorite_ids_v1",new HashSet<>(favoriteIds)).apply();
    }
    final HashSet<String> practiceDays=new HashSet<>(), todayCards=new HashSet<>();
    String practiceDate="", ratedId="";
    ReviewScheduler.Rating feedbackRating=null;
    final class UndoState {
        final String id,day;
        final ReviewScheduler.State state;
        final ReviewScheduler.Rating grade;
        final boolean wasLearned;
        final HashSet<String> days,today,earned;
        UndoState(String id){this.id=id;day=practiceDate;state=reviews.get(id);grade=lastGrades.get(id);wasLearned=learned.contains(id);days=new HashSet<>(practiceDays);today=new HashSet<>(todayCards);earned=new HashSet<>(achievements);}
        void restore(){if(state==null)reviews.remove(id);else reviews.put(id,state);if(grade==null)lastGrades.remove(id);else lastGrades.put(id,grade);if(wasLearned)learned.add(id);else learned.remove(id);practiceDate=day;practiceDays.clear();practiceDays.addAll(days);todayCards.clear();todayCards.addAll(today);achievements.clear();achievements.addAll(earned);}
    }
    UndoState undoState;
    SwipeCardSurface activeFace;
    LinearLayout answerDetails, ratingsArea; boolean expandedDetails=false; int cardHeight=234;
    int[] faceColors;
    JSONObject activeCard;
    android.media.ToneGenerator feedbackTone;
    String dayKey(long time){return new java.text.SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date(time));}
    void syncDay(){String now=dayKey(System.currentTimeMillis());if(!now.equals(practiceDate)){practiceDate=now;todayCards.clear();}}
    void loadPractice(){practiceDate=prefs.getString("aurora_day","");practiceDays.addAll(prefs.getStringSet("aurora_days",Collections.emptySet()));todayCards.addAll(prefs.getStringSet("aurora_today_cards",Collections.emptySet()));syncDay();}
    void recordPractice(String id){syncDay();todayCards.add(id);practiceDays.add(practiceDate);prefs.edit().putString("aurora_day",practiceDate).putStringSet("aurora_days",new HashSet<>(practiceDays)).putStringSet("aurora_today_cards",new HashSet<>(todayCards)).apply();}
    int streak(){Calendar c=Calendar.getInstance();if(!practiceDays.contains(dayKey(c.getTimeInMillis())))c.add(Calendar.DAY_OF_YEAR,-1);int n=0;while(practiceDays.contains(dayKey(c.getTimeInMillis()))){n++;c.add(Calendar.DAY_OF_YEAR,-1);}return n;}
    boolean animate(){return motion&&(android.os.Build.VERSION.SDK_INT<26||android.animation.ValueAnimator.areAnimatorsEnabled());}
    void applyTheme(){BG=light?0xfff5f2ea:0xff111925;PANEL=light?0xfffffdf8:0xff1b2636;EDGE=light?0xffb3becb:0xff354358;GOLD=light?0xff805600:BRAND;WHITE=light?INK:0xfff8fafc;MUTED=light?0xff536078:0xffa6b3c6;
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(light?(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(android.os.Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0)):0);
        if(root!=null)root.setBackgroundColor(BG);
    }
    void toggleTheme(){light=!light;prefs.edit().putBoolean("aurora_light",light).apply();applyTheme();render();}
    AlertDialog.Builder dialog(){return new AlertDialog.Builder(this,light?android.R.style.Theme_Material_Light_Dialog_Alert:android.R.style.Theme_Material_Dialog_Alert);}
    void clearFeedback(){ratedId="";feedbackRating=null;expandedDetails=false;undoState=null;}
    void reward(ReviewScheduler.Rating rating){if(haptics&&activeFace!=null)activeFace.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);if(soundEffects&&(rating==ReviewScheduler.Rating.GOOD||rating==ReviewScheduler.Rating.EASY)){try{if(feedbackTone==null)feedbackTone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,30);feedbackTone.startTone(android.media.ToneGenerator.TONE_PROP_ACK,120);}catch(RuntimeException ignored){}}}
    
    final ArrayList<JSONObject> cards = new ArrayList<>();
    final ArrayList<JSONObject> catalogOrder = new ArrayList<>();
    final HashSet<String> learned = new HashSet<>();
    final HashMap<String,ReviewScheduler.State> reviews = new HashMap<>();
    final HashMap<String,ReviewScheduler.Rating> lastGrades=new HashMap<>();
    final HashSet<String> achievements=new HashSet<>();
    final HashSet<String> deepSaved=new HashSet<>(),quizMissed=new HashSet<>();
    int quizAnswered=0,quizCorrect=0;
    AlertDialog studyDialog;
    String germanOnly(String value){return value.replaceAll("\\([^)]*\\)","").trim();}
    String originalSentence(String value){int i=value.indexOf(" = ");return (i<0?value:value.substring(0,i)).trim();}
    ArrayList<String> exampleLines(JSONObject card){ArrayList<String> result=new ArrayList<>();for(String x:locale.example(card).split("\\n+"))if(!x.trim().isEmpty())result.add(x.trim());return result;}
    
    ReviewScheduler.Rating gradeFilter=null;
    boolean legacyFilter=false;
    int wordLimit=80;
    final String[] gradeNames={"Tekrar","Zor","İyi","Kolay"};
    final ReviewScheduler.Rating[] gradeValues={ReviewScheduler.Rating.AGAIN,ReviewScheduler.Rating.HARD,ReviewScheduler.Rating.GOOD,ReviewScheduler.Rating.EASY};
    final int[] gradeColors={0xffe6ad9c,0xffe4c47d,0xff83d6b3,0xffb1c4ed};
    final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    CatalogRepository catalog;
    boolean refreshing=false;
    static final long CATALOG_SYNC_INTERVAL_MS=6L*60*60*1000;
    static final long CATALOG_RETRY_MS=15L*60*1000;
    long lastAutoAttempt=0;
    ArrayList<JSONObject> pendingCatalog;
    final android.os.Handler catalogHandler=new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable catalogTick=new Runnable(){public void run(){maybeRefreshCatalog();catalogHandler.postDelayed(this,CATALOG_RETRY_MS);}};
    String catalogStatus="Paket içindeki ortak katalog";
    SharedPreferences prefs;
    NativeLocale locale;
    int setupStep=-1;
    boolean editingProfile=false;
    String level="unknown", goal="TestDaF";
    final String[] levelValues={"unknown","A1","A2","B1","B2","C1","C2"};
    final String[] goalValues={"general","career","university","exam","TestDaF","telc","DSH","Goethe","ÖSD"};
    String tr(String key){return locale.t(key);}
    String levelName(){return level.equals("unknown")?tr("Henüz bilmiyorum"):level;}
    String goalName(String g){switch(g){case "general":return tr("Genel Almancamı geliştirmek");case "career":return tr("İş ve kariyer");case "university":return tr("Almanya’da üniversite okumak");case "exam":return tr("Sınav hazırlığı");default:return g;}}

    LinearLayout root, content, nav;
    ScrollView scroll;
    TextToSpeech tts;
    boolean ttsReady=false, revealed=false;
    int page=0, cursor=0;
    String search="";
    final String[] tabs={"Plan", "Kartlar", "Kelimeler", "İlerleme", "Koç"};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        CloudAccount.restore(this);accountSession=CloudAccount.current;
        prefs=getSharedPreferences(CloudAccount.file(accountSession),MODE_PRIVATE);
        if(state!=null&&!CloudAccount.file(accountSession).equals(state.getString("scope")))state=null;
        light=prefs.getBoolean("aurora_light",false);motion=prefs.getBoolean("aurora_motion",true);haptics=prefs.getBoolean("aurora_haptics",false);soundEffects=prefs.getBoolean("aurora_sound",false);loadPractice();
        locale=new NativeLocale(this);
        locale.set(prefs.getString("app_language","en"));
        level=prefs.getString("profile_level","unknown");if(!Arrays.asList(levelValues).contains(level))level="unknown";
        goal=prefs.getString("profile_goal","TestDaF");if(!Arrays.asList(goalValues).contains(goal))goal="general";
        setupStep=prefs.getBoolean("onboarding_v1_done",false)?-1:0;
        learned.addAll(prefs.getStringSet("learned", Collections.emptySet()));
        loadReviews();achievements.addAll(prefs.getStringSet("learning_achievements",Collections.emptySet()));
        deepSaved.addAll(prefs.getStringSet("deep_saved",Collections.emptySet()));quizMissed.addAll(prefs.getStringSet("quiz_missed",Collections.emptySet()));
        quizAnswered=prefs.getInt("quiz_answered",0);quizCorrect=prefs.getInt("quiz_correct",0);
        catalog=new CatalogRepository(this);
        DAILY_GOAL=prefs.getInt("daily_goal_v1",20);if(!Arrays.asList(10,20,30,50).contains(DAILY_GOAL))DAILY_GOAL=20;
        preferredGermanVoice=prefs.getString("german_voice_v1","");germanSpeechRate=prefs.getFloat("german_rate_v1",.92f);
        reverseCards=prefs.getBoolean("reverse_cards_v1",false);visualHints=prefs.getBoolean("visual_hints_v1",true);favoriteIds.addAll(prefs.getStringSet("favorite_ids_v1",Collections.emptySet()));loadPersonal();loadCollections();
        loadCatalog();
        cursor=cards.isEmpty()?0:Math.min(Math.max(0,prefs.getInt("cursor",0)),cards.size()-1);
        restoreCard(prefs.getString("cursor_id",""));
        if(state!=null){page=Math.max(0,Math.min(5,state.getInt("page",0)));search=state.getString("search","");revealed=state.getBoolean("revealed",false);setupStep=state.getInt("setupStep",setupStep);editingProfile=state.getBoolean("editingProfile",false);locale.set(state.getString("language",locale.language));level=state.getString("level",level);goal=state.getString("goal",goal);}
        root=column(); root.setBackgroundColor(BG);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);}
            else {v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());}
            return insets;
        });
        if(android.os.Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        setContentView(root); applyTheme(); root.requestApplyInsets();
        tts=new TextToSpeech(this,status->catalogHandler.post(()->{if(!isDestroyed()&&status==TextToSpeech.SUCCESS&&tts!=null)configureGermanVoice();}));
        render();
    }
    @Override protected void onResume(){
        super.onResume();
        StudyReminderReceiver.schedule(this);
        catalogHandler.removeCallbacks(catalogTick);
        catalogHandler.postDelayed(catalogTick,1500);
    }
    @Override protected void onPause(){catalogHandler.removeCallbacks(catalogTick);super.onPause();}
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("scope",CloudAccount.file(accountSession));out.putInt("page",page);out.putString("search",search);out.putBoolean("revealed",revealed);out.putInt("setupStep",setupStep);out.putBoolean("editingProfile",editingProfile);out.putString("language",locale.language);out.putString("level",level);out.putString("goal",goal);}
    @Override protected void onDestroy(){catalogHandler.removeCallbacksAndMessages(null);worker.shutdownNow();if(feedbackTone!=null){feedbackTone.release();feedbackTone=null;}if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private void loadCatalog(){
        try { catalogOrder.addAll(catalog.load()); orderRoute(""); }
        catch(Exception e){android.util.Log.e("DeutschNivoNative","Catalog unavailable");orderRoute("");}
    }
    boolean testdafRoute(){return goal.equals("TestDaF");}
    void orderRoute(String currentId){
        cards.clear();cards.addAll(catalogOrder);cards.addAll(personalCards);
        if(testdafRoute())cards.sort(Comparator.comparingInt(c->StudyRoute.priority(val(c,"category"))));
        cursor=0;restoreCard(currentId);
    }
    void restoreCard(String id){for(int i=0;i<cards.size();i++)if(id.equals(val(cards.get(i),"id"))){cursor=i;return;}}
    void maybeRefreshCatalog(){
        if(isFinishing()||isDestroyed()||refreshing)return;
        if(pendingCatalog!=null&&page==0&&setupStep<0&&!flipping&&(studyDialog==null||!studyDialog.isShowing())){
            applyPendingCatalog();render();
        }
        long now=System.currentTimeMillis();
        long last=prefs.getLong("catalog_last_success",0);
        if((last<=0||now<last||now-last>=CATALOG_SYNC_INTERVAL_MS)
            &&(lastAutoAttempt==0||now<lastAutoAttempt||now-lastAutoAttempt>=CATALOG_RETRY_MS)){
            lastAutoAttempt=now;refreshCatalog(false);
        }
    }
    void applyPendingCatalog(){
        if(pendingCatalog==null||!sessionIds.isEmpty())return;
        String current=cards.isEmpty()?"":val(cards.get(cursor),"id");
        catalogOrder.clear();catalogOrder.addAll(pendingCatalog);pendingCatalog=null;
        orderRoute(current);save();
    }
    void refreshCatalog(){refreshCatalog(true);}
    void refreshCatalog(boolean manual){
        if(refreshing)return;
        refreshing=true;
        if(manual){catalogStatus="Ortak katalog kontrol ediliyor…";render();}
        worker.execute(()->{
            try{
                ArrayList<JSONObject> updated=catalog.refresh();
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    refreshing=false;catalogStatus="Ortak katalog güncellendi";
                    prefs.edit().putLong("catalog_last_success",System.currentTimeMillis()).apply();
                    pendingCatalog=updated;
                    // Do not interrupt a card flip, gesture, quiz, or the user's search.
                    if(page==0&&setupStep<0&&!flipping&&(studyDialog==null||!studyDialog.isShowing())){
                        applyPendingCatalog();render();
                    }
                });
            }catch(Exception e){
                runOnUiThread(()->{if(isFinishing()||isDestroyed())return;refreshing=false;catalogStatus="Bağlantı kurulamadı; kayıtlı katalog korunuyor.";if(manual&&page==0&&setupStep<0)render();});
            }
        });
    }
    void loadReviews(){
        try {
            JSONObject saved=new JSONObject(prefs.getString("review_state","{}"));
            Iterator<String> keys=saved.keys();
            while(keys.hasNext()){
                String id=keys.next();JSONObject x=saved.getJSONObject(id);
                long due=x.getLong("due"),interval=x.getLong("interval");int n=x.getInt("reviews"),correct=x.getInt("correct");
                long last=x.optLong("last",Math.max(0,due-interval));
                double stability=x.optDouble("stability",Math.max(.212,interval/(double)ReviewScheduler.DAY)),difficulty=x.optDouble("difficulty",5.5);
                if(due>=0&&interval>0&&interval<=ReviewScheduler.MAX_INTERVAL&&n>0&&correct>=0&&correct<=n&&last>=0&&last<=due&&Double.isFinite(stability)&&Double.isFinite(difficulty))
                    {reviews.put(id,new ReviewScheduler.State(due,interval,last,n,correct,ReviewScheduler.clamp(stability,.01,36500),ReviewScheduler.clamp(difficulty,1,10)));
                    try{lastGrades.put(id,ReviewScheduler.Rating.valueOf(x.optString("lastRating","")));}catch(IllegalArgumentException ignored){}
                    }
            }
        } catch(JSONException e){android.util.Log.w("DeutschNivoNative","Review data unavailable");}
    }
    int dueCount(){
        long now=System.currentTimeMillis();int n=0;
        for(JSONObject c:cards){ReviewScheduler.State x=reviews.get(val(c,"id"));if(x!=null&&x.due<=now)n++;}
        return n;
    }
    int countLearned(){int n=0;for(JSONObject c:cards)if(learned.contains(val(c,"id")))n++;return n;}
    int newCount(){int n=0;for(JSONObject c:cards)if(!reviews.containsKey(val(c,"id")))n++;return n;}
    void startReview(){
        applyPendingCatalog();long now=System.currentTimeMillis();
        ArrayList<JSONObject> due=new ArrayList<>(),fresh=new ArrayList<>();
        for(JSONObject card:cards){ReviewScheduler.State r=reviews.get(val(card,"id"));if(r==null)fresh.add(card);else if(r.due<=now)due.add(card);}
        due.sort(Comparator.comparingLong(card->reviews.get(val(card,"id")).due));
        due.addAll(fresh);
        if(due.isEmpty()){go(1);return;}
        startSession(new ArrayList<>(due.subList(0,Math.min(DAILY_GOAL,due.size()))),tr("Bugünkü çalışma"));
    }
    void rate(JSONObject card,ReviewScheduler.Rating rating){
        String id=val(card,"id");if(page!=1||setupStep>=0||activeCard==null||!id.equals(val(activeCard,"id"))||id.equals(ratedId)||flipping||CloudAccount.current!=accountSession)return;
        syncDay();UndoState before=new UndoState(id);
        ReviewScheduler.State state=ReviewScheduler.review(before.state,rating,System.currentTimeMillis());
        reviews.put(id,state);lastGrades.put(id,rating);if(rating==ReviewScheduler.Rating.GOOD||rating==ReviewScheduler.Rating.EASY)learned.add(id);else if(rating==ReviewScheduler.Rating.AGAIN)learned.remove(id);
        todayCards.add(id);practiceDays.add(practiceDate);collectAchievements();
        if(!saveReviews()){before.restore();Toast.makeText(this,tr("İlerleme kaydedilemedi. Yeniden dene."),Toast.LENGTH_LONG).show();return;}
        undoState=before;ratedId=id;feedbackRating=rating;reward(rating);renderRatings();updateDailyLabel();
    }
    void undoRating(){
        if(page!=1||setupStep>=0||undoState==null||activeCard==null||!undoState.id.equals(ratedId)||!undoState.id.equals(val(activeCard,"id"))||flipping||CloudAccount.current!=accountSession)return;
        syncDay();UndoState after=new UndoState(undoState.id);undoState.restore();syncDay();
        if(!saveReviews()){after.restore();Toast.makeText(this,tr("İlerleme kaydedilemedi. Yeniden dene."),Toast.LENGTH_LONG).show();return;}
        clearFeedback();renderRatings();updateDailyLabel();
    }
    boolean saveReviews(){
        JSONObject all=new JSONObject();
        try{
            for(Map.Entry<String,ReviewScheduler.State> e:reviews.entrySet()){
                ReviewScheduler.State s=e.getValue();
                all.put(e.getKey(),new JSONObject().put("due",s.due).put("interval",s.interval).put("last",s.last).put("stability",s.stability).put("difficulty",s.difficulty).put("reviews",s.reviews).put("correct",s.correct).put("lastRating",lastGrades.containsKey(e.getKey())?lastGrades.get(e.getKey()).name():""));
            }
            return prefs.edit().putString("review_state",all.toString()).putStringSet("learned",new HashSet<>(learned)).putString("aurora_day",practiceDate).putStringSet("aurora_days",new HashSet<>(practiceDays)).putStringSet("aurora_today_cards",new HashSet<>(todayCards)).putStringSet("learning_achievements",new HashSet<>(achievements)).commit();
        }catch(JSONException e){return false;}
    }
    int dp(float d){return Math.round(d*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.VERTICAL);return x;}
    LinearLayout row(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.HORIZONTAL);x.setGravity(Gravity.CENTER_VERTICAL);return x;}
    GradientDrawable shape(int color,int border,int radius){GradientDrawable x=new GradientDrawable();x.setColor(color);x.setCornerRadius(dp(radius));if(border!=0)x.setStroke(dp(1),border);return x;}
    TextView label(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(true);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    void add(LinearLayout parent,View view,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(view,p);}
    Button action(String s,boolean primary,Runnable click){Button b=new Button(this);b.setText(s);b.setTextColor(primary?INK:WHITE);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setBackground(shape(primary?BRAND:PANEL,primary?0:EDGE,14));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setOnClickListener(v->click.run());return b;}
    LinearLayout panel(){LinearLayout p=column();p.setPadding(dp(20),dp(18),dp(20),dp(18));p.setBackground(shape(PANEL,EDGE,22));add(content,p,14);return p;}
    void title(LinearLayout p,String text){add(p,label(text,14,MUTED,true),0);}
    void go(int dest){if(dest!=1){sessionIds.clear();sessionTitle="";}page=dest;revealed=false;clearFeedback();if(dest==0||dest==1||dest==2)applyPendingCatalog();if(dest==2){gradeFilter=null;legacyFilter=false;search="";wordLimit=80;}render();}
    void render(){flipping=false;activeFace=null;activeCard=null;answerDetails=null;ratingsArea=null;dailyLabel=null;dailySegments=null;root.removeAllViews();applyTheme();root.setLayoutDirection(locale.rtl()?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        LinearLayout header=row();header.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);header.setPadding(dp(16),dp(6),dp(10),dp(8));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.header_symbol);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);header.addView(logo,new LinearLayout.LayoutParams(dp(36),dp(40)));
        TextView name=label("DeutschNivo",20,WHITE,true);android.text.SpannableString brand=new android.text.SpannableString("DeutschNivo");brand.setSpan(new android.text.style.ForegroundColorSpan(light?0xff805600:BRAND),7,11,0);name.setText(brand);name.setSingleLine(true);name.setIncludeFontPadding(false);name.setPadding(dp(7),0,dp(5),0);name.setGravity(Gravity.CENTER_VERTICAL);name.setTextSize(21);name.setHorizontallyScrolling(false);name.setEllipsize(null);
        // Fit the entire brand using measured width, even on compact displays or larger font settings.
        name.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{
            int available=r-l-name.getPaddingLeft()-name.getPaddingRight();
            if(available<=0)return;
            android.text.TextPaint paint=new android.text.TextPaint(name.getPaint());
            float base=android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,21,getResources().getDisplayMetrics());
            paint.setTextSize(base);
            float width=paint.measureText("DeutschNivo");
            float fitted=Math.min(base,base*Math.max(1,available-2)/Math.max(1,width));
            if(Math.abs(name.getTextSize()-fitted)>.4f)name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,fitted);
        });header.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
        Button language=languageButton(true);header.addView(language,new LinearLayout.LayoutParams(dp(50),dp(44)));
        if(setupStep<0){
            ImageButton theme=iconButton(light?"moon":"sun",tr(light?"Koyu tema":"Açık tema"),this::toggleTheme,false);
            ImageButton account=iconButton("account",tr("Hesabım"),()->go(5),false);
            for(ImageButton v:new ImageButton[]{theme,account}){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(44),dp(44));lp.leftMargin=dp(4);header.addView(v,lp);}
        }
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setVerticalScrollBarEnabled(false);content=column();content.setPadding(dp(16),dp(4),dp(16),dp(22));scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(setupStep>=0){onboarding();return;}
        switch(page){case 0:plan();break;case 1:study();break;case 2:vocabulary();break;case 3:progress();break;case 4:coach();break;case 5:account();break;}
        LinearLayout bottom=column();bottom.setBackgroundColor(BG);bottom.setPadding(dp(20),0,dp(20),dp(4));divider(bottom,0);
        nav=row();nav.setPadding(0,dp(6),0,0);String[] icons={"home","cards","book","chart","spark"};
        int[] order={0,2,1,3,4};nav.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        for(int i:order){
            final int target=i;boolean central=i==1;int color=central?(i==page?INK:GOLD):(i==page?GOLD:MUTED);
            TextView v=label(tr(tabs[i]),central?11:10,color,central||i==page);v.setGravity(Gravity.CENTER);v.setIncludeFontPadding(false);v.setMinHeight(dp(48));v.setMaxLines(2);
            int iconSize=central?27:22;android.graphics.drawable.Drawable icon=new PremiumIcon(icons[i],color,dp(iconSize));icon.setBounds(0,0,dp(iconSize),dp(iconSize));v.setCompoundDrawables(null,icon,null,null);v.setCompoundDrawablePadding(dp(4));
            v.setPadding(0,dp(central?7:5),0,dp(5));if(central)v.setBackground(shape(i==page?BRAND:PANEL,i==page?0:GOLD,18));v.setContentDescription(tr(tabs[i]));v.setSelected(i==page);v.setClickable(true);v.setFocusable(true);v.setOnClickListener(w->go(target));LinearLayout.LayoutParams tabLp=new LinearLayout.LayoutParams(0,dp(central?60:52),central?1.22f:1);if(central){tabLp.leftMargin=dp(3);tabLp.rightMargin=dp(3);}nav.addView(v,tabLp);
        }bottom.addView(nav);root.addView(bottom);

    }
    Button languageButton(boolean compact){
        String caption=compact?locale.language.toUpperCase(Locale.ROOT):"Language · "+NativeLocale.name(locale.language);
        Button b=action(caption,false,this::languageDialog);
        android.graphics.drawable.Drawable globe=new PremiumIcon("globe",WHITE,dp(compact?18:23));globe.setBounds(0,0,dp(compact?18:23),dp(compact?18:23));b.setCompoundDrawablesRelative(globe,null,null,null);
        b.setCompoundDrawableTintList(ColorStateList.valueOf(WHITE));b.setCompoundDrawablePadding(dp(compact?4:8));b.setTextSize(compact?12:15);
        b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(compact?4:12),0,dp(compact?4:12),0);
        b.setContentDescription("Language · "+NativeLocale.name(locale.language));
        if(android.os.Build.VERSION.SDK_INT>=26)b.setTooltipText("Language · "+tr("Arayüz dili"));
        return b;
    }
    void languageDialog(){
        String[] choices=new String[NativeLocale.CODES.length];int selected=0;
        for(int i=0;i<choices.length;i++){choices[i]=NativeLocale.FLAGS[i]+"  "+NativeLocale.NAMES[i];if(NativeLocale.CODES[i].equals(locale.language))selected=i;}
        dialog().setTitle("Language · Sprache · "+tr("Arayüz dili")).setSingleChoiceItems(choices,selected,(d,which)->{
            locale.set(NativeLocale.CODES[which]);search="";revealed=false;
            if(setupStep<0)prefs.edit().putString("app_language",locale.language).apply();
            d.dismiss();render();
        }).setNegativeButton(tr("İptal"),null).show();
    }
    void onboarding(){
        LinearLayout p=panel();title(p,"DEUTSCHNIVO  ·  "+(setupStep+1)+" / 3");
        if(setupStep==0){
            add(p,label(tr("Hoş geldin"),30,WHITE,true),12);
            add(p,label("Language · Sprache · "+tr("Arayüz dili"),18,GOLD,true),14);
            add(p,label(tr("İstediğin dili seç. Daha sonra Hesabım bölümünden değiştirebilirsin."),16,MUTED,false),10);
            add(p,languageButton(false),16);
            add(p,action(tr("Devam et"),true,()->{setupStep=1;render();}),20);
        }else if(setupStep==1){
            add(p,label(tr("Öğrenme profilin"),27,WHITE,true),10);
            add(p,label(tr("Seviyeni ve hedefini seç."),16,MUTED,false),8);
            titleField(p,tr("Almanca seviyen"));
            add(p,action(levelName(),false,()->chooseValue(true)),8);
            titleField(p,tr("Hedefin"));
            add(p,action(goalName(goal),false,()->chooseValue(false)),8);
            add(p,action(tr(editingProfile?"Kaydet":"Devam et"),true,()->{if(editingProfile)finishProfile();else{setupStep=2;render();}}),18);
            add(p,action(tr("Geri"),false,()->{if(editingProfile){setupStep=-1;editingProfile=false;level=prefs.getString("profile_level","unknown");goal=prefs.getString("profile_goal","TestDaF");render();}else{setupStep=0;render();}}),8);
        }else{
            add(p,label(tr("Hesabım"),28,WHITE,true),10);add(p,label(tr("Misafir / yerel profil"),20,GOLD,true),12);
            add(p,label(tr("Google hesabı bağlı değil"),16,WHITE,true),12);
            add(p,action(tr("Bu cihazda devam et"),true,this::finishProfile),18);
            add(p,action(tr("Geri"),false,()->{setupStep=1;render();}),8);
        }
    }
    void titleField(LinearLayout p,String text){add(p,label(text,14,MUTED,true),18);}
    void chooseValue(boolean forLevel){
        String[] values=forLevel?levelValues:goalValues;String[] labels=new String[values.length];int current=0;
        for(int i=0;i<values.length;i++){labels[i]=forLevel?(values[i].equals("unknown")?tr("Henüz bilmiyorum"):values[i]):goalName(values[i]);if(values[i].equals(forLevel?level:goal))current=i;}
        dialog().setTitle(tr(forLevel?"Almanca seviyen":"Hedefin")).setSingleChoiceItems(labels,current,(d,i)->{if(forLevel)level=values[i];else goal=values[i];d.dismiss();render();}).setNegativeButton(tr("İptal"),null).show();
    }
    void finishProfile(){
        if(!prefs.edit().putString("app_language",locale.language).putString("profile_level",level).putString("profile_goal",goal).putBoolean("onboarding_v1_done",true).commit()){Toast.makeText(this,tr("Profil kaydedilemedi."),Toast.LENGTH_LONG).show();return;}
        String current=editingProfile&&!cards.isEmpty()?val(cards.get(cursor),"id"):"";orderRoute(current);save();setupStep=-1;page=editingProfile?5:0;editingProfile=false;render();
    }
    void account(){
        LinearLayout p=panel();title(p,tr("Hesabım"));if(accountSession==null){add(p,label(tr("Misafir / yerel profil"),24,WHITE,true),12);
        add(p,label(tr("Google hesabı bağlı değil"),16,GOLD,true),10);
        }else add(p,label("Google",18,GOLD,true),10);
        CloudAccount.controls(this,p);
        LinearLayout q=panel();title(q,tr("Öğrenme profilin"));titleField(q,tr("Arayüz dili"));add(q,label(NativeLocale.name(locale.language),20,WHITE,true),5);
        add(q,languageButton(false),10);
        titleField(q,tr("Almanca seviyen"));add(q,label(levelName(),24,WHITE,true),5);
        titleField(q,tr("Hedefin"));add(q,label(goalName(goal),18,WHITE,false),5);
        add(q,action(tr("Profilini düzenle"),true,()->{editingProfile=true;setupStep=1;render();}),16);
        LinearLayout settings=panel();title(settings,tr("Ayarlar"));
        setting(settings,"Animasyonlar",motion,"aurora_motion",v->motion=v);
        setting(settings,"Titreşim",haptics,"aurora_haptics",v->haptics=v);
        setting(settings,"Ses efektleri",soundEffects,"aurora_sound",v->soundEffects=v);
        add(settings,action(ui("Günlük hedef","Tagesziel","Daily goal")+" · "+DAILY_GOAL,false,this::chooseDailyGoal),8);
        Switch direction=new Switch(this);direction.setText(ui("Ters yönlü kartlar","Umgekehrte Karten","Reverse cards"));direction.setTextColor(WHITE);direction.setChecked(reverseCards);direction.setMinHeight(dp(48));direction.setOnCheckedChangeListener((v,on)->{reverseCards=on;prefs.edit().putBoolean("reverse_cards_v1",on).apply();});add(settings,direction,8);
        hintSetting(settings);
        reminderSetting(settings);
        add(settings,action(ui("Almanca ses ayarları","Deutsche Stimme","German voice settings"),false,this::voiceSettings),8);
        add(settings,action(privacyLabel(),false,this::openPrivacyPolicy),12);
    }
    private static final String PRIVACY_URL="https://deutschnivo.bilgepanter.com/kelime/privacy.html";
    String privacyLabel(){
        switch(locale.language){
            case "tr":return "Gizlilik politikası";
            case "de":return "Datenschutzerklärung";
            case "ar":return "سياسة الخصوصية";
            case "bg":return "Политика за поверителност";
            case "es":return "Política de privacidad";
            case "fa":return "سیاست حفظ حریم خصوصی";
            case "fr":return "Politique de confidentialité";
            case "hi":return "गोपनीयता नीति";
            case "ko":return "개인정보 처리방침";
            case "pl":return "Polityka prywatności";
            case "pt":return "Política de privacidade";
            case "ro":return "Politica de confidențialitate";
            case "ru":return "Политика конфиденциальности";
            case "uk":return "Політика конфіденційності";
            case "zh":return "隐私政策";
            default:return "Privacy policy";
        }
    }
    void openPrivacyPolicy(){
        try{
            startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse(PRIVACY_URL)));
        }catch(android.content.ActivityNotFoundException unavailable){
            dialog().setTitle(privacyLabel()).setMessage(PRIVACY_URL).setPositiveButton(android.R.string.ok,null).show();
        }
    }
    interface Toggle {void changed(boolean value);}
    void setting(LinearLayout p,String key,boolean checked,String pref,Toggle toggle){Switch sw=new Switch(this);sw.setText(tr(key));sw.setTextColor(WHITE);sw.setTextSize(16);sw.setMinHeight(dp(48));sw.setChecked(checked);sw.setOnCheckedChangeListener((v,on)->{toggle.changed(on);prefs.edit().putBoolean(pref,on).apply();});add(p,sw,8);}
    TextView dailyLabel;LinearLayout dailySegments;
    void divider(LinearLayout p,int top){View v=new View(this);v.setBackgroundColor(EDGE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(top);p.addView(v,lp);}
    void daily(LinearLayout parent){syncDay();LinearLayout line=row();TextView heading=label(tr("Bugünkü çalışma").toUpperCase(Locale.forLanguageTag(locale.language)),11,MUTED,true);heading.setIncludeFontPadding(false);line.addView(heading,new LinearLayout.LayoutParams(0,-2,1));dailyLabel=label("",13,WHITE,true);dailyLabel.setIncludeFontPadding(false);line.addView(dailyLabel);add(parent,line,0);dailySegments=row();dailySegments.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);for(int i=0;i<DAILY_GOAL;i++){View v=new View(this);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(4),1);if(i>0)lp.leftMargin=dp(3);dailySegments.addView(v,lp);}add(parent,dailySegments,9);updateDailyLabel();}
    void updateDailyLabel(){syncDay();if(dailyLabel!=null)dailyLabel.setText(todayCards.size()+" / "+DAILY_GOAL);if(dailySegments!=null)for(int i=0;i<dailySegments.getChildCount();i++)dailySegments.getChildAt(i).setBackground(shape(i<todayCards.size()?(light?0xff237b59:MINT):EDGE,0,4));}
    int reviewedCount(){int n=0;for(JSONObject c:cards)if(reviews.containsKey(val(c,"id")))n++;return n;}
    int gradeCount(ReviewScheduler.Rating g){int n=0;for(JSONObject c:cards)if(lastGrades.get(val(c,"id"))==g)n++;return n;}
    int unknownGradeCount(){int n=0;for(JSONObject c:cards){String id=val(c,"id");if(reviews.containsKey(id)&&!lastGrades.containsKey(id))n++;}return n;}
    void collectAchievements(){if(reviewedCount()>0)achievements.add("first");if(todayCards.size()>=DAILY_GOAL)achievements.add("daily");if(streak()>=3)achievements.add("three");if(streak()>=7)achievements.add("seven");if(reviewedCount()>=100)achievements.add("hundred");}
    void updateAchievements(){int before=achievements.size();collectAchievements();if(achievements.size()!=before)prefs.edit().putStringSet("learning_achievements",new HashSet<>(achievements)).apply();}
    void practiceSummary(LinearLayout p){daily(p);LinearLayout r=row();
        TextView streakLabel=label(streak()+" "+tr("gün")+" · "+tr("Çalışma serisi"),15,WHITE,true);r.addView(streakLabel,new LinearLayout.LayoutParams(0,-2,1));
        TextView milestone=label(reviewedCount()+" "+tr("Çalışılan kartlar"),14,GOLD,true);milestone.setGravity(Gravity.END);r.addView(milestone,new LinearLayout.LayoutParams(0,-2,1));add(p,r,10);}
    void achievementRow(LinearLayout p,String id,String icon,String title,String target){boolean earned=achievements.contains(id);LinearLayout r=row();r.setPadding(0,dp(9),0,dp(9));int accent=earned?(light?0xff24684d:MINT):MUTED;ImageView v=new ImageView(this);v.setImageDrawable(new PremiumIcon(earned?"check":icon,accent,dp(24)));r.addView(v,new LinearLayout.LayoutParams(dp(38),dp(38)));LinearLayout words=column();add(words,label(tr(title),15,WHITE,true),0);add(words,label(target,12,MUTED,false),2);r.addView(words,new LinearLayout.LayoutParams(0,-2,1));r.addView(label(earned?"✓":"·",18,accent,true));add(p,r,0);}
    void achievementPanel(){updateAchievements();LinearLayout p=panel();title(p,tr("Başarılar"));add(p,label(achievements.size()+" / 5",26,GOLD,true),6);achievementRow(p,"first","cards","İlk çalışma",Math.min(reviewedCount(),1)+" / 1");achievementRow(p,"daily","spark","Günlük hedef",Math.min(todayCards.size(),DAILY_GOAL)+" / "+DAILY_GOAL);achievementRow(p,"three","check","3 günlük seri",Math.min(streak(),3)+" / 3");achievementRow(p,"seven","spark","7 günlük seri",Math.min(streak(),7)+" / 7");achievementRow(p,"hundred","book","100 kart çalış",Math.min(reviewedCount(),100)+" / 100");}
    void plan(){LinearLayout p=panel();title(p,tr("Hoş geldin"));add(p,label(tr("Almanca yolculuğun"),32,WHITE,true),12);add(p,label(testdafRoute()?"TestDaF · B2 / C1":tr("B1 - C2 · Kelime çalışması"),17,MUTED,false),8);add(p,label(levelName(),36,GOLD,true),14);add(p,label(goalName(goal),16,WHITE,false),5);
        LinearLayout m=panel();practiceSummary(m);LinearLayout c=panel();title(c,tr("Kartlar"));add(c,label(catalogOrder.size()+" "+tr("ortak kart")+" · "+personalCards.size()+" "+ui("kişisel","persönlich","personal"),23,WHITE,true),9);add(c,label(tr(catalogStatus)+" "+tr("İlerleme bu cihazda saklanır."),15,MUTED,false),8);add(c,action(tr("Devam et"),true,()->go(1)),14);add(c,action(ui("Kendi çalışmanı oluştur","Lernsitzung erstellen","Create study session"),false,this::showStudyBuilder),8);
        Button refresh=action(tr(refreshing?"Güncelleniyor…":"Ortak kataloğu güncelle"),false,this::refreshCatalog);refresh.setEnabled(!refreshing);add(c,refresh,8);
        LinearLayout d=panel();title(d,tr("BUGÜNKÜ PLAN"));if(testdafRoute())add(d,label("TestDaF · B2 / C1",14,GOLD,true),5);add(d,label(tr("Kelime tekrarı"),24,WHITE,true),10);add(d,label(counts(),16,MUTED,false),8);add(d,action(tr("Başla"),true,this::startReview),14);
    }
    String counts(){return dueCount()+" "+tr("Tekrar gerekli")+" · "+newCount()+" "+tr("Yeni");}
    String val(JSONObject o,String k){return o.optString(k,"");}
    String categoryName(JSONObject card){if(isPersonal(card))return ui("Kişisel kelimeler","Meine Wörter","My words");String category=val(card,"category");return category.equals("TestDaF & bağlaçlar")?tr("Akademik kelimeler ve ifadeler"):tr(category);}
    String wordType(JSONObject card){
        String w=val(card,"word").trim();
        if(w.matches("^(der|die|das) [\\p{Lu}].*"))return tr("İsim");
        if(w.equals("außerdem")||w.equals("zudem")||w.equals("darüber hinaus")||w.equals("dennoch")||w.equals("deshalb")||w.equals("daher")||w.equals("folglich")||w.equals("trotzdem"))return tr("Bağlayıcı zarf");
        if(Arrays.asList("und","oder","aber","denn","sondern","weil","obwohl","wenn","dass","damit","während","nachdem","bevor","falls","sodass","indem","ob","als","bis","seitdem").contains(w))return tr("Bağlaç");
        return "";
    }
    void study(){
        if(cards.isEmpty()){add(content,label(tr("Yerel kelime kataloğu yüklenemedi."),20,WHITE,true),20);return;}
        if(!sessionIds.isEmpty())add(content,action(ui("Oturumdan çık","Lernsitzung verlassen","Exit session"),false,this::endSession),0);
        activeCard=cards.get(cursor);faceColors=AuroraPalette.cardColors(cursor,cards.size());
        int screenWidth=getResources().getConfiguration().screenWidthDp, screenHeight=getResources().getConfiguration().screenHeightDp;
        cardHeight=Math.max(150,Math.min(250,Math.min(Math.round((screenWidth-48)*.687f),screenHeight-465)));
        content.setPadding(dp(22),dp(12),dp(22),dp(18));daily(content);
        LinearLayout meta=row();meta.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        LinearLayout info=column();if(testdafRoute())add(info,label("TestDaF · B2 / C1",14,light?0xff3d5982:AuroraPalette.colors(val(activeCard,"category"))[2],true),0);
        add(info,label(sessionIds.isEmpty()?categoryName(activeCard):sessionTitle,12,MUTED,false),3);
        meta.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout guide=column();guide.setGravity(Gravity.END);
        add(guide,label("← "+tr("Sonraki")+"  → "+tr("Önceki"),10,MUTED,false),0);
        add(guide,label("↑ "+tr("Göster")+"  ↓ "+tr("Gizle"),10,MUTED,false),0);
        meta.addView(guide,new LinearLayout.LayoutParams(-2,-2));add(content,meta,16);
        FrameLayout stack=new FrameLayout(this);stack.setClipChildren(false);stack.setClipToPadding(false);
        for(int i=0;i<2;i++){View layer=new View(this);layer.setBackground(shape(faceColors[0],faceColors[2],22));layer.setAlpha(i==0?.48f:.72f);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,dp(cardHeight));lp.setMargins(dp(i==0?10:7),dp(i==0?8:4),dp(i==0?10:7),0);stack.addView(layer,lp);layer.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        activeFace=new SwipeCardSurface(this,this::cardSwipe,()->showAnswer(!revealed));
        activeFace.setId(R.id.swipe_card_surface);activeFace.setPadding(dp(18),dp(14),dp(18),dp(14));activeFace.setGravity(Gravity.CENTER);activeFace.setCameraDistance(dp(8000));activeFace.setLayoutDirection(View.LAYOUT_DIRECTION_LOCALE);
        FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,dp(cardHeight));fp.leftMargin=dp(2);fp.rightMargin=dp(2);stack.addView(activeFace,fp);
        LinearLayout.LayoutParams slp=new LinearLayout.LayoutParams(-1,dp(cardHeight+9));slp.topMargin=dp(9);content.addView(stack,slp);renderFace();
        ratingsArea=column();add(content,ratingsArea,0);renderRatings();
        LinearLayout controls=row();controls.setGravity(Gravity.CENTER);controls.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        compactControl(controls,"left",tr("Önceki kart"),()->move(-1));compactControl(controls,"speaker",tr("Almanca seslendir"),()->speak(val(activeCard,"word")));compactControl(controls,"right",tr("Sonraki kart"),()->move(1));add(content,controls,16);
        answerDetails=column();add(content,answerDetails,12);renderAnswerDetails();
    }
    ImageButton iconButton(String key,String desc,Runnable run,boolean round){
        ImageButton b=new ImageButton(this);b.setImageDrawable(new PremiumIcon(key,WHITE,dp(23)));b.setScaleType(ImageView.ScaleType.CENTER);b.setPadding(0,0,0,0);b.setBackground(shape(PANEL,EDGE,round?24:12));b.setContentDescription(desc);b.setOnClickListener(v->run.run());if(android.os.Build.VERSION.SDK_INT>=26)b.setTooltipText(desc);return b;
    }
    void compactControl(LinearLayout p,String key,String desc,Runnable run){
        ImageButton b=iconButton(key,desc,run,key.equals("speaker"));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(dp(44),dp(44));lp.leftMargin=dp(8);lp.rightMargin=dp(8);p.addView(b,lp);
    }
    void renderFace(){
        if(activeFace==null||activeCard==null)return;SwipeCardSurface v=activeFace;v.removeAllViews();
        int ink=revealed?INK:0xfff8fafc;int sub=revealed?0xff536078:0xffe1eaf5;
        v.setBackground(shape(revealed?faceColors[1]:faceColors[0],revealed?faceColors[2]:faceColors[2],22));
        LinearLayout top=row();top.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        boolean meaningSide=reverseCards?!revealed:revealed;
        String faceLanguage=meaningSide?locale.meaningLanguage(activeCard):"de";
        String tag=faceLanguage.toUpperCase(Locale.ROOT)+" · "+NativeLocale.name(faceLanguage).toUpperCase(Locale.forLanguageTag(faceLanguage));
        TextView language=label(tag,10,sub,true);language.setIncludeFontPadding(false);top.addView(language,new LinearLayout.LayoutParams(0,-2,1));
        String cefr=cardLevel(activeCard);
        boolean estimatedLevel="estimated".equals(activeCard.optString("cefr_source"));
        TextView levelChip=label(cefr.isEmpty()?"CEFR ?":(estimatedLevel?"≈":"")+cefr,11,ink,true);levelChip.setIncludeFontPadding(false);levelChip.setPadding(dp(6),dp(3),dp(6),dp(3));levelChip.setBackground(shape(revealed?0x18000000:0x25ffffff,0,6));levelChip.setContentDescription(cefr.isEmpty()?ui("Seviye bilinmiyor","Niveau unbekannt","Level unknown"):(estimatedLevel?"≈":"")+cefr);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-2,-2);cp.rightMargin=dp(8);top.addView(levelChip,cp);
        TextView number=label((sessionIndex()+1)+" / "+sessionCount(),10,sub,false);number.setIncludeFontPadding(false);top.addView(number);add(v,top,0);
        LinearLayout center=column();center.setGravity(Gravity.CENTER);v.addView(center,new LinearLayout.LayoutParams(-1,0,1));
        TextView word=label(meaningSide?locale.meaning(activeCard):val(activeCard,"word"),32,ink,true);word.setGravity(Gravity.CENTER);word.setIncludeFontPadding(false);word.setMaxLines(4);
        word.setTextLocale(Locale.forLanguageTag(faceLanguage));
        word.setTextDirection(("ar".equals(faceLanguage)||"fa".equals(faceLanguage))?View.TEXT_DIRECTION_RTL:View.TEXT_DIRECTION_LTR);
        int maxFont=32;
        float available=dp(Math.max(100,getResources().getConfiguration().screenWidthDp-94));
        for(String token:word.getText().toString().split("\\s+")){float measured=word.getPaint().measureText(token);if(measured>available)maxFont=Math.min(maxFont,Math.max(14,(int)(32*available/measured)));}
        word.setTextSize(maxFont);
        if(android.os.Build.VERSION.SDK_INT>=26&&maxFont>14)word.setAutoSizeTextTypeUniformWithConfiguration(14,maxFont,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        String hint=visualHints?hintKey(activeCard):"";
        if(!hint.isEmpty()&&cardHeight>=205){ImageView icon=new ImageView(this);icon.setImageDrawable(new PremiumIcon(hint,sub,dp(28)));icon.setScaleType(ImageView.ScaleType.CENTER);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);center.addView(icon,new LinearLayout.LayoutParams(dp(32),dp(32)));}
        center.addView(word,new LinearLayout.LayoutParams(-1,dp(Math.max(50,Math.min(90,cardHeight-100-(!hint.isEmpty()&&cardHeight>=205?22:0))))));
        String subtitle=revealed?(meaningSide?val(activeCard,"word"):locale.meaning(activeCard)):(meaningSide?"":wordType(activeCard));
        if(!subtitle.isEmpty()){TextView original=label(subtitle,13,sub,false);original.setGravity(Gravity.CENTER);original.setIncludeFontPadding(false);add(center,original,2);}
        TextView tip=label("↻ "+tr(revealed?"Ön yüze dön":"Çevirmek için dokun"),11,sub,false);tip.setGravity(Gravity.CENTER);tip.setIncludeFontPadding(false);add(v,tip,13);
        v.setContentDescription(tr("Kart")+" "+(sessionIndex()+1)+" / "+sessionCount()+", "+levelChip.getContentDescription()+", "+word.getText()+", "+tr(revealed?"Cevabı gizle":"Cevabı göster"));
    }
    void renderRatings(){
        if(ratingsArea==null||activeCard==null)return;LinearLayout p=ratingsArea;p.removeAllViews();p.setVisibility(View.VISIBLE);
        TextView h=label(tr("Ne kadar iyi hatırladın?"),11,MUTED,false);h.setGravity(Gravity.CENTER);add(p,h,9);
        LinearLayout r=row();boolean rated=val(activeCard,"id").equals(ratedId);
        grade(r,"again","Tekrar",ReviewScheduler.Rating.AGAIN,0xffe6ad9c,activeCard,rated);
        grade(r,"hard","Zor",ReviewScheduler.Rating.HARD,0xffe4c47d,activeCard,rated);
        grade(r,"check","İyi",ReviewScheduler.Rating.GOOD,0xff83d6b3,activeCard,rated);
        grade(r,"spark","Kolay",ReviewScheduler.Rating.EASY,0xffb1c4ed,activeCard,rated);add(p,r,7);
        if(rated&&feedbackRating!=null){
            boolean good=feedbackRating==ReviewScheduler.Rating.GOOD||feedbackRating==ReviewScheduler.Rating.EASY;
            String message=feedbackRating==ReviewScheduler.Rating.AGAIN?"Bir daha deneyelim.":feedbackRating==ReviewScheduler.Rating.HARD?"İlerliyorsun!":feedbackRating==ReviewScheduler.Rating.GOOD?"İyi hatırladın!":"Harika hatırladın!";
            TextView feedback=label((good?"✓  ":"↻  ")+tr(message),13,light?(good?0xff24684d:0xff805600):(good?MINT:0xffe6ad9c),true);feedback.setGravity(Gravity.CENTER);add(p,feedback,7);
            if(animate()){feedback.setAlpha(.5f);feedback.animate().alpha(1).setDuration(280).start();}
            if(undoState!=null)add(p,action(ui("Değerlendirmeyi geri al","Bewertung rückgängig","Undo rating"),false,this::undoRating),5);
        }
    }
    void grade(LinearLayout r,String key,String name,ReviewScheduler.Rating value,int color,JSONObject card,boolean rated){
        boolean chosen=rated&&feedbackRating==value;int ink=chosen||light?INK:color;
        TextView b=label(tr(name),11,ink,true);b.setGravity(Gravity.CENTER);b.setIncludeFontPadding(false);b.setMaxLines(2);b.setPadding(dp(2),dp(5),dp(2),dp(5));b.setBackground(shape(chosen||light?color:PANEL,color,12));
        android.graphics.drawable.Drawable icon=new PremiumIcon(key,ink,dp(20));icon.setBounds(0,0,dp(20),dp(20));b.setCompoundDrawables(null,icon,null,null);b.setCompoundDrawablePadding(dp(4));
        b.setContentDescription(tr(name));b.setClickable(!rated);b.setFocusable(true);b.setEnabled(!rated);if(!rated)b.setOnClickListener(v->rate(card,value));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(56),1);if(r.getChildCount()>0)lp.leftMargin=dp(6);r.addView(b,lp);
    }
    TextView iconAction(String key,String text,int color,Runnable click){
        TextView v=label(text,13,color,true);v.setGravity(Gravity.CENTER_VERTICAL);v.setMinHeight(dp(48));v.setPadding(dp(9),dp(5),dp(9),dp(5));
        android.graphics.drawable.Drawable icon=new PremiumIcon(key,color,dp(20));icon.setBounds(0,0,dp(20),dp(20));v.setCompoundDrawablesRelative(icon,null,null,null);v.setCompoundDrawablePadding(dp(7));
        v.setContentDescription(text);v.setClickable(true);v.setFocusable(true);v.setOnClickListener(w->click.run());v.setBackground(shape(PANEL,EDGE,12));return v;
    }
    void audioHeading(LinearLayout p,String heading,String german,int top){
        LinearLayout r=row();TextView h=label(heading,12,GOLD,true);r.addView(h,new LinearLayout.LayoutParams(0,-2,1));
        if(!german.trim().isEmpty()){ImageButton audio=iconButton("speaker",tr("Almanca seslendir")+" · "+heading,()->speak(german),true);audio.setBackground(shape(BG,0,24));r.addView(audio,new LinearLayout.LayoutParams(dp(48),dp(48)));}
        add(p,r,top);
    }
    void audioDetail(LinearLayout p,String heading,String display,String german){if(display.trim().isEmpty())return;audioHeading(p,heading,german,9);add(p,label(display,15,WHITE,false),0);}
    void audioExample(LinearLayout p,String heading,String text,int top){audioHeading(p,heading,originalSentence(text),top);exampleLine(p,text);}
    void studyActions(LinearLayout p,JSONObject card){LinearLayout r=row();
        TextView deep=iconAction("book",tr("Derin öğren"),WHITE,()->openDeep(card)),quiz=iconAction("quiz",tr("Mini quiz"),GOLD,()->openQuiz(Collections.singletonList(card),true));
        LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,-2,1),b=new LinearLayout.LayoutParams(0,-2,1);b.leftMargin=dp(8);r.addView(deep,a);r.addView(quiz,b);add(p,r,9);}
    void renderAnswerDetails(){
        if(answerDetails==null||activeCard==null)return;LinearLayout p=answerDetails;p.removeAllViews();
        if(!revealed){TextView hint=label(reverseCards?ui("Önce Almanca kelimeyi hatırlamayı dene.","Versuche zuerst, das deutsche Wort zu erinnern.","Try to recall the German word first."):tr("Önce anlamı hatırlamayı dene."),12,MUTED,false);hint.setGravity(Gravity.CENTER);add(p,hint,12);studyActions(p,activeCard);return;}
        JSONObject card=activeCard;divider(p,6);
        if(!locale.translated(card))add(p,label(isPersonal(card)?ui("Bu kişisel kartın anlamı başka bir dilde kayıtlı.","Die Bedeutung ist in einer anderen Sprache gespeichert.","This personal word has a meaning saved in another language."):tr("Bu kartın çevirisi hazırlanıyor. Almanca açıklamayı kullanabilirsin."),12,MUTED,false),8);
        ArrayList<String> lines=new ArrayList<>();for(String line:locale.example(card).split("\\n+"))if(!line.trim().isEmpty())lines.add(line.trim());
        // The reference uses the second existing example; keep both available, without changing source text.
        int primary=lines.size()>1?1:0;
        if(!lines.isEmpty())audioExample(p,tr("Örnek cümle").toUpperCase(Locale.forLanguageTag(locale.language)),lines.get(primary),5);
        divider(p,14);
        if(!locale.language.equals("de"))audioDetail(p,tr("Almanca açıklama"),val(card,"explanation"),val(card,"explanation"));
        audioDetail(p,tr("Eş / yakın anlamlılar"),locale.synonyms(card),germanOnly(val(card,"syn")));audioDetail(p,tr("Kolokasyon"),val(card,"coll"),germanOnly(val(card,"coll")));
        for(int i=0;i<lines.size();i++)if(i!=primary)audioExample(p,tr("Örnek"),lines.get(i),9);
        studyActions(p,card);
    }
    void exampleLine(LinearLayout p,String text){
        int split=text.indexOf(" = ");add(p,label(split<0?text:text.substring(0,split),14,WHITE,false),5);
        if(split>=0){TextView t=label(text.substring(split+3),12,MUTED,false);t.setTypeface(Typeface.DEFAULT,Typeface.ITALIC);add(p,t,3);}
    }
    void showAnswer(boolean show){
        if(revealed==show||flipping||activeFace==null)return;SwipeCardSurface v=activeFace;
        if(!animate()){revealed=show;renderFace();renderRatings();renderAnswerDetails();return;}
        flipping=true;v.animate().rotationY(show?90f:-90f).setDuration(235).withEndAction(()->{
            if(activeFace!=v||!v.isAttachedToWindow())return;
            revealed=show;renderFace();renderRatings();renderAnswerDetails();v.setRotationY(show?-90f:90f);
            v.animate().rotationY(0).setDuration(235).withEndAction(()->{if(activeFace==v)flipping=false;}).start();
        }).start();
    }
    void cardSwipe(CardGesture.Direction direction){if(flipping)return;switch(direction){case LEFT:move(1);break;case RIGHT:move(-1);break;case UP:showAnswer(true);break;case DOWN:showAnswer(false);break;default:break;}}
    void addChoice(LinearLayout row,Button button,boolean gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(8);row.addView(button,lp);}
    void detail(LinearLayout p,String heading,String value){if(value.trim().isEmpty())return;add(p,label(heading,13,GOLD,true),16);add(p,label(value,17,WHITE,false),4);}
    void move(int delta){
        if(flipping||page!=1||cards.isEmpty())return;
        if(!sessionIds.isEmpty()&&delta>0&&sessionIndex()==sessionIds.size()-1){dialog().setTitle(ui("Oturum tamamlandı","Sitzung beendet","Session complete")).setNegativeButton(tr("Geri"),null).setPositiveButton(tr("Bitti"),(d,w)->endSession()).show();return;}
        if(!sessionIds.isEmpty()&&delta<0&&sessionIndex()==0)return;
        if(sessionCount()<2)return;
        final SwipeCardSurface outgoing=activeFace;
        if(!animate()||outgoing==null||!outgoing.isAttachedToWindow()){advanceCard(delta);return;}
        flipping=true;
        final int direction=delta>0?1:-1;
        final float distance=Math.min(dp(82),outgoing.getWidth()*.30f);
        outgoing.animate().translationX(-direction*distance).alpha(0f).scaleX(.92f).scaleY(.92f)
            .setInterpolator(new android.view.animation.AccelerateInterpolator()).setDuration(105)
            .withEndAction(()->{
                if(activeFace!=outgoing||page!=1||!outgoing.isAttachedToWindow())return;
                advanceCard(delta);
                final SwipeCardSurface incoming=activeFace;
                if(incoming==null)return;
                flipping=true;
                incoming.setTranslationX(direction*distance);incoming.setAlpha(.60f);incoming.setScaleX(.96f);incoming.setScaleY(.96f);
                incoming.animate().translationX(0).alpha(1f).scaleX(1f).scaleY(1f)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).setDuration(125)
                    .withEndAction(()->{if(activeFace==incoming)flipping=false;}).start();
            }).start();
    }
    void advanceCard(int delta){clearFeedback();if(sessionIds.isEmpty())cursor=Math.floorMod(cursor+delta,cards.size());else restoreCard(sessionIds.get(Math.max(0,Math.min(sessionIds.size()-1,sessionIndex()+delta))));revealed=false;save();render();}
    void save(){prefs.edit().putInt("cursor",cursor).putString("cursor_id",cards.isEmpty()?"":val(cards.get(cursor),"id")).apply();}
    // Prefer installed, high-quality German voices; never require network speech.
    void configureGermanVoice(){
        ttsReady=false;
        try {
            if(tts.setLanguage(Locale.GERMANY)<TextToSpeech.LANG_AVAILABLE &&
               tts.setLanguage(Locale.GERMAN)<TextToSpeech.LANG_AVAILABLE)return;
            android.speech.tts.Voice best=null;
            Set<android.speech.tts.Voice> available=tts.getVoices();
            if(available!=null)for(android.speech.tts.Voice voice:available){
                if(!usableGermanVoice(voice))continue;
                if(voice.getName().equals(preferredGermanVoice)){best=voice;break;}
                if(best==null||compareGermanVoice(voice,best)>0)best=voice;
            }
            if(best==null||tts.setVoice(best)!=TextToSpeech.SUCCESS)return;
            android.speech.tts.Voice selected=tts.getVoice();
            if(!usableGermanVoice(selected))return;
            tts.setSpeechRate(germanSpeechRate);
            ttsReady=true;
        }catch(RuntimeException e){android.util.Log.w("DeutschNivoNative","German voice configuration unavailable");}
    }
    void voiceSettings(){
        openStudy(ui("Almanca ses ayarları","Deutsche Stimme","German voice settings"),p->{
            ArrayList<android.speech.tts.Voice> voices=new ArrayList<>();
            if(tts!=null)try{
                Set<android.speech.tts.Voice> all=tts.getVoices();
                if(all!=null)for(android.speech.tts.Voice voice:all)if(usableGermanVoice(voice))voices.add(voice);
            }catch(RuntimeException ignored){voices.clear();}
            voices.sort((a,b)->compareGermanVoice(b,a));
            ArrayList<String> names=new ArrayList<>();names.add(ui("Otomatik: en iyi cihaz sesi","Automatisch: beste Gerätestimme","Automatic: best device voice"));int selected=0;
            for(int i=0;i<voices.size();i++){android.speech.tts.Voice voice=voices.get(i);names.add(voice.getName()+" · "+voice.getLocale().toLanguageTag()+" · "+voice.getQuality());if(voice.getName().equals(preferredGermanVoice))selected=i+1;}
            add(p,action(names.get(selected),false,()->dialog().setTitle(ui("Ses seç","Stimme wählen","Select voice")).setItems(names.toArray(new String[0]),(d,i)->{preferredGermanVoice=i==0?"":voices.get(i-1).getName();prefs.edit().putString("german_voice_v1",preferredGermanVoice).apply();if(tts!=null)configureGermanVoice();voiceSettings();}).show()),8);
            String[] rates={"0.75×","0.92×","1.00×","1.15×"};float[] values={.75f,.92f,1f,1.15f};
            add(p,action(ui("Konuşma hızı","Sprechtempo","Speech speed")+" · "+germanSpeechRate,false,()->dialog().setTitle(ui("Konuşma hızı","Sprechtempo","Speech speed")).setItems(rates,(d,i)->{germanSpeechRate=values[i];prefs.edit().putFloat("german_rate_v1",germanSpeechRate).apply();if(ttsReady&&tts!=null)tts.setSpeechRate(germanSpeechRate);voiceSettings();}).show()),8);
            add(p,action(ui("Örnek sesi dinle","Stimmprobe anhören","Listen to sample"),true,()->speak("Guten Tag! Gemeinsam lernen wir jeden Tag ein bisschen Deutsch.")),8);
            add(p,label(ui("Ses kalitesi cihazda yüklü Almanca seslere bağlıdır.","Die Qualität hängt von den installierten deutschen Stimmen ab.","Voice quality depends on installed German voices."),12,MUTED,false),10);
        });
    }
    static boolean usableGermanVoice(android.speech.tts.Voice voice){
        return voice!=null&&!voice.isNetworkConnectionRequired()&&voice.getLocale()!=null&&
                "de".equals(voice.getLocale().getLanguage())&&(voice.getFeatures()==null||
                !voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED));
    }
    static int compareGermanVoice(android.speech.tts.Voice a,android.speech.tts.Voice b){
        int q=Integer.compare(a.getQuality(),b.getQuality());if(q!=0)return q;
        int country=Boolean.compare("DE".equals(a.getLocale().getCountry()),"DE".equals(b.getLocale().getCountry()));if(country!=0)return country;
        int latency=Integer.compare(b.getLatency(),a.getLatency());if(latency!=0)return latency;
        return b.getName().compareTo(a.getName());
    }
    void speak(String word){
        if(!ttsReady||tts==null){Toast.makeText(this,tr("Almanca ses desteği bulunamadı."),Toast.LENGTH_SHORT).show();return;}
        if(word==null||word.trim().isEmpty())return;
        if(tts.speak(word,TextToSpeech.QUEUE_FLUSH,null,"deutsch-nivo-word")==TextToSpeech.ERROR)
            Toast.makeText(this,tr("Almanca ses desteği bulunamadı."),Toast.LENGTH_SHORT).show();
    }
    void vocabulary(){
        String heading=gradeFilter!=null?gradeTitle(gradeFilter):legacyFilter?tr("Eski değerlendirmeler"):tr("Kelime bankası");
        add(content,label(heading,25,WHITE,true),10);
        add(content,action(ui("Yeni kelime ekle","Wort hinzufügen","Add word"),true,()->editPersonal(null)),8);
        LinearLayout tools=row();addChoice(tools,action(ui("Toplu ekle","Importieren","Bulk add"),false,this::bulkPersonal),false);addChoice(tools,action(ui("CSV dışa aktar","CSV exportieren","Export CSV"),false,this::exportPersonal),true);add(content,tools,8);
        add(content,action(ui("Koleksiyonlarım","Meine Sammlungen","My collections"),false,this::manageCollections),8);
        String[] sources={ui("Tüm kelimeler","Alle Wörter","All words"),ui("Ortak kelimeler","Gemeinsame Wörter","Shared words"),ui("Kelimelerim","Meine Wörter","My words"),ui("Favoriler","Favoriten","Favorites")};
        add(content,action(sources[sourceFilter],false,()->dialog().setTitle(ui("Kelime bankası","Wortschatz","Vocabulary")).setSingleChoiceItems(sources,sourceFilter,(d,i)->{sourceFilter=i;d.dismiss();render();}).setNegativeButton(tr("İptal"),null).show()),8);
        if(gradeFilter!=null||legacyFilter)add(content,action(tr("İlerleme"),false,()->go(3)),8);
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint(tr("Kelime ara"));input.setHintTextColor(MUTED);input.setTextColor(WHITE);input.setBackground(shape(PANEL,EDGE,12));input.setPadding(dp(14),dp(10),dp(14),dp(10));input.setText(search);add(content,input,12);
        LinearLayout list=column();add(content,list,6);filter(list);
        input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();wordLimit=80;filter(list);}public void afterTextChanged(Editable s){}});
    }
    String gradeTitle(ReviewScheduler.Rating grade){for(int i=0;i<gradeValues.length;i++)if(gradeValues[i]==grade)return tr(gradeNames[i]);return "";}
    boolean matchesGrade(JSONObject c){String id=val(c,"id");return legacyFilter?reviews.containsKey(id)&&!lastGrades.containsKey(id):gradeFilter==null||lastGrades.get(id)==gradeFilter;}
    void filter(LinearLayout list){list.removeAllViews();String q=search.toLowerCase(Locale.ROOT).trim();int matches=0;
        for(int i=0;i<cards.size();i++){JSONObject x=cards.get(i);if(!validSource(x,sourceFilter)||!matchesGrade(x)||!(val(x,"word")+" "+locale.meaning(x)).toLowerCase(Locale.ROOT).contains(q))continue;matches++;if(matches>wordLimit)continue;
            final int pos=i;LinearLayout item=row();item.setPadding(dp(14),dp(11),dp(14),dp(11));item.setBackground(shape(PANEL,EDGE,14));item.setMinimumHeight(dp(60));
            TextView de=label(val(x,"word"),15,WHITE,true);de.setTextLocale(Locale.GERMAN);de.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            TextView meaning=label(locale.meaning(x),14,light?0xff3d5982:0xffa9c9ff,false);meaning.setTypeface(Typeface.DEFAULT,Typeface.ITALIC);meaning.setPadding(dp(10),0,0,0);
            item.addView(de,new LinearLayout.LayoutParams(0,-2,1));item.addView(meaning,new LinearLayout.LayoutParams(0,-2,1));item.setClickable(true);item.setFocusable(true);item.setContentDescription(val(x,"word")+" · "+locale.meaning(x));item.setOnClickListener(w->{sessionIds.clear();sessionTitle="";cursor=pos;save();go(1);});item.setOnLongClickListener(w->{openDeep(x);return true;});add(list,item,7);}
        if(matches>wordLimit)add(list,action(tr("Daha fazla göster"),false,()->{wordLimit+=80;filter(list);}),10);
        add(list,label(matches+" "+tr("sonuç"),13,MUTED,false),12);
    }
    void openGradeFilter(ReviewScheduler.Rating g,boolean legacy){gradeFilter=g;legacyFilter=legacy;search="";wordLimit=80;page=2;revealed=false;clearFeedback();render();}
    void progress(){
        LinearLayout p=panel();title(p,tr("Yerel ilerleme"));add(p,label(countLearned()+" / "+cards.size(),32,GOLD,true),8);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(Math.max(1,cards.size()));bar.setProgress(countLearned());bar.setProgressTintList(ColorStateList.valueOf(GOLD));add(p,bar,8);add(p,label(counts(),14,WHITE,true),8);
        LinearLayout m=panel();practiceSummary(m);
        LinearLayout ratings=panel();title(ratings,tr("Son değerlendirmeler"));
        for(int i=0;i<4;i++){final ReviewScheduler.Rating g=gradeValues[i];TextView b=label(tr(gradeNames[i])+"   ·   "+gradeCount(g)+"  ›",17,light?INK:gradeColors[i],true);b.setGravity(Gravity.CENTER_VERTICAL);b.setMinHeight(dp(48));b.setPadding(dp(12),dp(8),dp(12),dp(8));b.setBackground(shape(light?gradeColors[i]:BG,gradeColors[i],12));b.setContentDescription(tr(gradeNames[i]));b.setClickable(true);b.setFocusable(true);b.setOnClickListener(v->startGradeCards(g));add(ratings,b,8);}
        if(unknownGradeCount()>0)add(ratings,action(tr("Eski değerlendirmeler")+" · "+unknownGradeCount(),false,()->openGradeFilter(null,true)),10);
        achievementPanel();
        if(accountSession==null)add(content,label(tr("Bu cihazdaki önizleme ilerlemesi. Canlı kullanıcı hesabına aktarılmaz."),13,MUTED,false),14);
        if(accountSession==null)add(content,action(tr("Önizleme ilerlemesini sıfırla"),false,()->dialog().setTitle(tr("Yerel önizlemeyi sıfırla?")).setMessage(tr("Canlı hesabınız etkilenmez.")).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Sıfırla"),(d,w)->{learned.clear();reviews.clear();lastGrades.clear();achievements.clear();practiceDays.clear();todayCards.clear();practiceDate="";clearFeedback();prefs.edit().remove("aurora_day").remove("aurora_days").remove("aurora_today_cards").remove("learning_achievements").apply();cursor=0;saveReviews();save();render();}).show()),16);
    }
    void closeStudy(){if(tts!=null)tts.stop();if(studyDialog!=null){AlertDialog d=studyDialog;studyDialog=null;d.dismiss();}}
    void openStudy(String heading,java.util.function.Consumer<LinearLayout> fill){
        closeStudy();LinearLayout body=column();body.setPadding(dp(18),dp(12),dp(18),dp(18));body.setBackgroundColor(BG);
        ScrollView sc=new ScrollView(this);sc.addView(body);fill.accept(body);
        AlertDialog d=dialog().setTitle(heading).setView(sc).setNegativeButton(tr("Geri"),null).create();studyDialog=d;
        d.setOnDismissListener(x->{if(studyDialog==d){studyDialog=null;if(tts!=null)tts.stop();}});d.show();
    }
    void reportWord(JSONObject card){
        String id=isPersonal(card)?"":val(card,"id");String text=ui("Kelime: ","Wort: ","Word: ")+val(card,"word")+(id.isEmpty()?"":"\nCard ID: "+id)+"\n\n"+ui("Hata açıklaması:","Fehlerbeschreibung:","Describe the error:");
        String address="mailto:bilgepanter@gmail.com?subject="+android.net.Uri.encode("DeutschNivo vocabulary feedback")+"&body="+android.net.Uri.encode(text);
        try{startActivity(new android.content.Intent(android.content.Intent.ACTION_SENDTO,android.net.Uri.parse(address)));}catch(android.content.ActivityNotFoundException e){Toast.makeText(this,ui("E-posta uygulaması bulunamadı","Keine E-Mail-App verfügbar","No email app available"),Toast.LENGTH_LONG).show();}
    }
    void openDeep(JSONObject card){
        openStudy(tr("Derin öğren"),p->{
            audioHeading(p,wordType(card).isEmpty()?tr("Kart"):wordType(card),val(card,"word"),0);
            add(p,label(val(card,"word"),25,WHITE,true),0);add(p,label(locale.meaning(card),19,light?0xff3d5982:0xffa9c9ff,false),5);
            audioDetail(p,tr("Almanca açıklama"),val(card,"explanation"),val(card,"explanation"));
            audioDetail(p,tr("Eş / yakın anlamlılar"),locale.synonyms(card),germanOnly(val(card,"syn")));
            audioDetail(p,tr("Kolokasyon"),val(card,"coll"),germanOnly(val(card,"coll")));
            detail(p,ui("Çoğul","Plural","Plural"),val(card,"plural"));detail(p,ui("Kelime türü","Wortart","Part of speech"),val(card,"pos"));detail(p,"Präsens",val(card,"present"));detail(p,"Präteritum",val(card,"preterite"));detail(p,"Perfekt",val(card,"perfect"));detail(p,ui("Edat / Kasus","Präposition / Kasus","Preposition / case"),val(card,"valency"));
            for(String line:exampleLines(card))audioExample(p,tr("Örnek cümle"),line,9);
            divider(p,14);add(p,label(tr("Kendi cümleni kur"),14,GOLD,true),12);
            EditText own=new EditText(this);own.setTextColor(WHITE);own.setHintTextColor(MUTED);own.setHint(tr("Kendi cümleni kur"));own.setTextSize(15);own.setMinLines(2);own.setMaxLines(5);own.setBackground(shape(PANEL,EDGE,12));own.setPadding(dp(12),dp(9),dp(12),dp(9));String id=val(card,"id");own.setText(prefs.getString("own_sentence_"+id,""));add(p,own,8);
            add(p,iconAction("check",tr("Kaydet"),WHITE,()->{prefs.edit().putString("own_sentence_"+id,own.getText().toString().trim()).apply();Toast.makeText(this,tr("Kaydedildi"),Toast.LENGTH_SHORT).show();}),8);
            add(p,label(tr("Cümle otomatik olarak değerlendirilmez."),12,MUTED,false),5);
            TextView mark=iconAction("bookmark",tr(deepSaved.contains(id)?"Çalışma listemden çıkar":"Çalışma listeme ekle"),GOLD,()->{if(!deepSaved.add(id))deepSaved.remove(id);prefs.edit().putStringSet("deep_saved",new HashSet<>(deepSaved)).apply();openDeep(card);});add(p,mark,12);
            add(p,iconAction("spark",favoriteIds.contains(id)?ui("Favoriden çıkar","Favorit entfernen","Remove favorite"):ui("Favoriye ekle","Als Favorit markieren","Add favorite"),GOLD,()->{toggleFavorite(card);openDeep(card);}),8);
            add(p,action(ui("Koleksiyonlara ekle","Zu Sammlungen hinzufügen","Add to collections"),false,()->editMembership(card)),8);
            add(p,action(ui("Kelime hatası bildir","Wortfehler melden","Report word error"),false,()->reportWord(card)),8);
            if(isPersonal(card)){add(p,action(ui("Kelimeyi düzenle","Wort bearbeiten","Edit word"),false,()->{closeStudy();editPersonal(card);}),8);add(p,action(ui("Kelimeyi sil","Wort löschen","Delete word"),false,()->confirmDeletePersonal(card)),8);}
            add(p,iconAction("quiz",tr("Mini quiz"),WHITE,()->openQuiz(Collections.singletonList(card),true)),8);
        });
    }
    EditText personalField(LinearLayout body,String title,String value,boolean single){
        add(body,label(title,13,MUTED,true),10);EditText e=new EditText(this);e.setTextColor(WHITE);e.setHintTextColor(MUTED);e.setSingleLine(single);e.setText(value);e.setTextSize(15);e.setBackground(shape(PANEL,EDGE,10));e.setPadding(dp(10),dp(8),dp(10),dp(8));e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(single?250:2000)});add(body,e,5);return e;
    }
    void editPersonal(JSONObject original){
        LinearLayout body=column();body.setPadding(dp(18),dp(12),dp(18),dp(12));body.setBackgroundColor(BG);
        ScrollView sc=new ScrollView(this);sc.addView(body);
        String[] keys={"word","meaning","explanation","syn","coll","example","pos","plural","present","preterite","perfect","valency"};
        String[] titles={ui("Almanca kelime","Deutsches Wort","German word"),ui("Anlam","Bedeutung","Meaning"),tr("Almanca açıklama"),tr("Eş / yakın anlamlılar"),tr("Kolokasyon"),tr("Örnek cümle"),ui("Kelime türü","Wortart","Part of speech"),ui("Çoğul","Plural","Plural"),"Präsens","Präteritum","Perfekt",ui("Edat / Kasus","Präposition / Kasus","Preposition / case")};
        EditText[] fields=new EditText[keys.length];for(int i=0;i<keys.length;i++)fields[i]=personalField(body,titles[i],original==null?"":val(original,keys[i]),i<2);
        add(body,label(ui("CEFR seviyesi","GER-Niveau","CEFR level"),13,MUTED,true),10);
        Spinner levels=new Spinner(this);String[] choices={"?","A1","A2","B1","B2","C1","C2"};levels.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,choices));int n=original==null?0:Arrays.asList(choices).indexOf(cardLevel(original));levels.setSelection(Math.max(0,n));add(body,levels,6);
        add(body,label(ui("Hatırlatıcı sembol","Merkbild","Memory symbol"),13,MUTED,true),10);
        Spinner symbols=new Spinner(this);String[] symbolLabels={ui("Sembol yok","Kein Symbol","No symbol"),"△ · "+ui("Dağ / engel","Berg / Hürde","Mountain / obstacle"),"↗ · "+ui("Karar","Entscheidung","Decision"),"♧ · "+ui("Gelişim","Wachstum","Growth"),"⚖ · "+ui("Denge","Waage","Balance"),"∞ · "+ui("Bağlantı","Verbindung","Connection"),"◷ · "+ui("Zaman","Zeit","Time"),"◇ · "+ui("Koruma","Schutz","Protection"),"▤ · "+ui("Kitap","Buch","Book"),"⌂ · "+ui("Ev","Haus","Home"),"✓ · "+ui("Kontrol","Kontrolle","Check")};symbols.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,symbolLabels));symbols.setSelection(original==null?0:Math.max(0,Arrays.asList(hintKeys).indexOf(hintKey(original))));add(body,symbols,6);
        String initialLanguage=original==null?locale.language:original.optString("meaning_language",locale.language);
        Spinner meaningLanguage=selection(body,ui("Anlam dili","Sprache der Bedeutung","Meaning language"),NativeLocale.NAMES,Arrays.asList(NativeLocale.CODES).indexOf(initialLanguage));
        if(LocalSuggestions.installed())add(body,action("Gemini Nano",false,()->LocalSuggestions.offer(this,fields,keys,meaningLanguage)),8);
        add(body,action(ui("Ortak katalogdan doldur","Aus dem gemeinsamen Wortschatz ausfüllen","Fill from shared vocabulary"),false,()->{
            JSONObject match=exactSharedWord(fields[0].getText().toString());
            if(match==null){Toast.makeText(this,ui("Tek bir kesin eşleşme bulunamadı.","Kein eindeutiger Treffer gefunden.","No unique exact match found."),Toast.LENGTH_LONG).show();return;}
            String sourceLanguage=NativeLocale.CODES[meaningLanguage.getSelectedItemPosition()];
            if(fields[1].getText().toString().trim().isEmpty()){
                if(sourceLanguage.equals("tr"))fields[1].setText(val(match,"meaning"));
                else if(sourceLanguage.equals("de"))fields[1].setText(val(match,"explanation"));
                else if(sourceLanguage.equals(locale.language)&&locale.translated(match))fields[1].setText(locale.meaning(match));
            }
            for(int i=2;i<keys.length;i++){if(fields[i].getText().toString().trim().isEmpty()){String value=val(match,keys[i]);if(keys[i].equals("example")&&!sourceLanguage.equals("tr")){StringBuilder german=new StringBuilder();for(String line:value.split("\\n")){String sentence=originalSentence(line);if(!sentence.isEmpty()){if(german.length()>0)german.append("\n");german.append(sentence);}}value=german.toString();}fields[i].setText(value);}}
            // Leave automatic levels in estimate mode; a user may explicitly choose a level.
            int hi=Arrays.asList(hintKeys).indexOf(hintKey(match));if(hi>0&&symbols.getSelectedItemPosition()==0)symbols.setSelection(hi);
            Toast.makeText(this,ui("Katalog bilgileri eklendi. Kaydetmeden önce kontrol et.","Wortschatzdaten ergänzt. Vor dem Speichern prüfen.","Catalog fields filled. Review before saving."),Toast.LENGTH_LONG).show();
        }),8);
        AlertDialog d=dialog().setTitle(original==null?ui("Yeni kelime","Neues Wort","New word"):ui("Kelimeyi düzenle","Wort bearbeiten","Edit word")).setView(sc).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Kaydet"),null).create();d.setOnShowListener(v->d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn->{
            String word=fields[0].getText().toString().trim(),meaning=fields[1].getText().toString().trim();
            if(word.isEmpty()){fields[0].setError(ui("Zorunlu","Erforderlich","Required"));return;}if(meaning.isEmpty()){fields[1].setError(ui("Zorunlu","Erforderlich","Required"));return;}
            String id=original==null?"local:"+UUID.randomUUID():val(original,"id");
            String normalized=word.toLowerCase(Locale.GERMAN).replaceAll("\\s+"," ");
            for(JSONObject old:personalCards)if(!id.equals(val(old,"id"))&&normalized.equals(val(old,"word").trim().toLowerCase(Locale.GERMAN).replaceAll("\\s+"," "))){fields[0].setError(ui("Kelime zaten kayıtlı","Wort bereits gespeichert","Word already saved"));return;}
            try{
                JSONObject row=new JSONObject();row.put("id",id);row.put("meaning_language",NativeLocale.CODES[meaningLanguage.getSelectedItemPosition()]);row.put("category","personal");String chosenLevel=choices[levels.getSelectedItemPosition()];boolean automatic=chosenLevel.equals("?");if(automatic)chosenLevel=CefrEstimate.level(word,"personal");row.put("cefr_level",chosenLevel);row.put("cefr_source",automatic||original!=null&&"estimated".equals(original.optString("cefr_source"))&&chosenLevel.equals(cardLevel(original))?"estimated":"user");row.put("hint_symbol",hintKeys[symbols.getSelectedItemPosition()]);
                for(int i=0;i<keys.length;i++)row.put(keys[i],fields[i].getText().toString().trim());
                ArrayList<JSONObject> next=new ArrayList<>(personalCards);next.removeIf(old->id.equals(val(old,"id")));next.add(row);
                if(!persistPersonal(next)){Toast.makeText(this,ui("Kaydedilemedi","Speichern fehlgeschlagen","Save failed"),Toast.LENGTH_LONG).show();return;}
                d.dismiss();restoreAll(id);page=2;gradeFilter=null;legacyFilter=false;sourceFilter=2;search="";render();
            }catch(JSONException e){Toast.makeText(this,ui("Kaydedilemedi","Speichern fehlgeschlagen","Save failed"),Toast.LENGTH_LONG).show();}
        }));d.show();
    }
    void confirmDeletePersonal(JSONObject card){
        if(!isPersonal(card))return;String id=val(card,"id");
        dialog().setTitle(ui("Kelimeyi sil?","Wort löschen?","Delete word?")).setMessage(val(card,"word")).setNegativeButton(tr("İptal"),null).setPositiveButton(ui("Sil","Löschen","Delete"),(d,w)->{
            ArrayList<JSONObject> next=new ArrayList<>(personalCards);next.removeIf(old->id.equals(val(old,"id")));if(!persistPersonal(next)){Toast.makeText(this,ui("Silinemedi","Löschen fehlgeschlagen","Delete failed"),Toast.LENGTH_LONG).show();return;}
            closeStudy();restoreAll("");page=2;sourceFilter=2;gradeFilter=null;legacyFilter=false;search="";render();
        }).show();
    }
    static final class QuizQuestion {
        final String prompt,answer,audio,kind,id; final ArrayList<String> options;
        QuizQuestion(String p,String a,String au,String k,String id,ArrayList<String> o){prompt=p;answer=a;audio=au;kind=k;this.id=id;options=o;}
    }
    final Random quizRandom=new Random();
    String quizValue(JSONObject c,int type){switch(type){case 0:return locale.meaning(c).trim();case 3:return val(c,"coll").trim();case 5:return val(c,"word").trim().replaceFirst("^(der|die|das) ","");default:return val(c,"word").trim();}}
    QuizQuestion question(JSONObject card,int type){
        String id=val(card,"id"),word=val(card,"word"),meaning=locale.meaning(card),answer=quizValue(card,type),prompt="",audio="",kind="";
        if(type==0){prompt=word;kind="Doğru anlamı seç";}
        else if(type==1){prompt=meaning;kind="Doğru Almanca ifadeyi seç";}
        else if(type==2){if(!ttsReady)return null;audio=word;kind="Dinle ve seç";}
        else if(type==3){prompt=word;kind="Uygun kelime birlikteliğini seç";}
        else if(type==4){prompt=val(card,"explanation");kind="Doğru Almanca ifadeyi seç";}
        else if(type==5){
            String stem=word.replaceFirst("^(der|die|das) ","");if(stem.length()<3||stem.contains("/")||stem.contains(" "))return null;
            for(String line:exampleLines(card)){String de=originalSentence(line);java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?iu)(?<![\\p{L}])"+java.util.regex.Pattern.quote(stem)+"(?![\\p{L}])").matcher(de);if(m.find()){prompt=de.substring(0,m.start())+"_____"+de.substring(m.end());answer=m.group();break;}}
            if(prompt.isEmpty())return null;kind="Boşluğu doldur";
        }
        if(answer.isEmpty()||(prompt.isEmpty()&&audio.isEmpty()))return null;
        ArrayList<JSONObject> pool=new ArrayList<>(cards);Collections.shuffle(pool,quizRandom);LinkedHashSet<String> choices=new LinkedHashSet<>();choices.add(answer);
        for(JSONObject c:pool){if(val(c,"id").equals(id)||val(c,"word").equalsIgnoreCase(word)||locale.meaning(c).equalsIgnoreCase(meaning))continue;String value=quizValue(c,type);if(value.isEmpty()||value.equalsIgnoreCase(answer))continue;
            if(type==5&&(value.contains(" ")||value.contains("/")||word.matches("^(der|die|das) .*")!=val(c,"word").matches("^(der|die|das) .*")))continue;
            if(type==3&&(value.toLowerCase(Locale.ROOT).contains(word.replaceFirst("^(der|die|das) ","").toLowerCase(Locale.ROOT))||answer.toLowerCase(Locale.ROOT).contains(value.toLowerCase(Locale.ROOT))))continue;
            boolean duplicate=false;for(String x:choices)if(x.equalsIgnoreCase(value))duplicate=true;if(duplicate)continue;choices.add(value);if(choices.size()==4)break;}
        if(choices.size()<4)return null;ArrayList<String> opts=new ArrayList<>(choices);Collections.shuffle(opts,quizRandom);return new QuizQuestion(prompt,answer,audio,kind,id,opts);
    }
    void openQuiz(List<JSONObject> source,boolean single){
        if(source.isEmpty()){Toast.makeText(this,tr("Bu grupta henüz kart yok."),Toast.LENGTH_SHORT).show();return;}
        ArrayList<QuizQuestion> qs=new ArrayList<>();ArrayList<JSONObject> pool=new ArrayList<>(source);
        if(single){for(int type:new int[]{0,1,2,5,3}){QuizQuestion q=question(pool.get(0),type);if(q!=null)qs.add(q);}if(qs.size()<3){QuizQuestion q=question(pool.get(0),4);if(q!=null)qs.add(q);}}
        else{Collections.shuffle(pool,quizRandom);int n=0;for(JSONObject card:pool){int type=n%3;QuizQuestion q=question(card,type);if(q==null)q=question(card,0);if(q!=null){qs.add(q);n++;}if(qs.size()==10)break;}}
        if(qs.isEmpty()){Toast.makeText(this,tr("Bu grupta henüz kart yok."),Toast.LENGTH_SHORT).show();return;}showQuestion(qs,0,0);
    }
    void showQuestion(ArrayList<QuizQuestion> qs,int index,int score){
        if(index==qs.size()){openStudy(tr("Quiz sonucu"),p->{add(p,label(score+" / "+qs.size(),36,GOLD,true),5);add(p,label(tr("Doğru cevap"),15,MUTED,false),5);add(p,iconAction("check",tr("Bitti"),WHITE,()->{closeStudy();if(page==4)render();}),12);});return;}
        QuizQuestion q=qs.get(index);openStudy(tr("Mini quiz"),p->{
            add(p,label((index+1)+" / "+qs.size()+" · "+tr(q.kind),13,GOLD,true),0);
            if(!q.prompt.isEmpty())add(p,label(q.prompt,22,WHITE,true),12);
            if(!q.audio.isEmpty())add(p,iconAction("speaker",tr("Almanca seslendir"),WHITE,()->speak(q.audio)),12);
            LinearLayout options=column();add(p,options,10);LinearLayout result=column();add(p,result,6);boolean[] locked={false};
            ArrayList<TextView> buttons=new ArrayList<>();for(String option:q.options){TextView b=iconAction("circle",option,WHITE,()->{});b.setTypeface(Typeface.DEFAULT,Typeface.NORMAL);b.setTextSize(15);b.setOnClickListener(v->{
                if(locked[0])return;locked[0]=true;boolean right=option.equals(q.answer);quizAnswered++;if(right){quizCorrect++;quizMissed.remove(q.id);}else quizMissed.add(q.id);
                prefs.edit().putInt("quiz_answered",quizAnswered).putInt("quiz_correct",quizCorrect).putStringSet("quiz_missed",new HashSet<>(quizMissed)).apply();
                for(int j=0;j<buttons.size();j++){TextView x=buttons.get(j);boolean correct=q.options.get(j).equals(q.answer);x.setEnabled(false);x.setBackground(shape(correct?0xff83d6b3:x==b?0xffe6ad9c:PANEL,EDGE,12));if(correct||x==b)x.setTextColor(INK);}
                add(result,label(tr(right?"Doğru!":"Doğru cevap")+" · "+q.answer,15,right?(light?0xff24684d:MINT):GOLD,true),8);
                add(result,iconAction("right",tr("Devam et"),WHITE,()->showQuestion(qs,index+1,score+(right?1:0))),10);
            });buttons.add(b);add(options,b,7);}
        });
    }
    List<JSONObject> quizPool(int mode){
        ArrayList<JSONObject> list=new ArrayList<>();for(JSONObject c:cards){String id=val(c,"id");ReviewScheduler.Rating g=lastGrades.get(id);
            if(mode==0||mode==1&&(g==ReviewScheduler.Rating.AGAIN||g==ReviewScheduler.Rating.HARD)||mode==2&&todayCards.contains(id)||mode==3&&g==ReviewScheduler.Rating.EASY||mode==4&&quizMissed.contains(id)||mode==5&&deepSaved.contains(id)||mode==6&&val(c,"category").equals("TestDaF & bağlaçlar")||mode==7&&val(c,"category").equals("Grafik & istatistik"))list.add(c);}
        return list;
    }
    void coachAction(LinearLayout p,String icon,String text,int mode){List<JSONObject> pool=quizPool(mode);TextView b=iconAction(icon,tr(text)+" · "+pool.size(),WHITE,()->{if(mode==1||mode==2||mode==3||mode==5)startSession(pool,tr(text));else openQuiz(pool,false);});add(p,b,8);}
    void deepCenter(){List<JSONObject> pool=quizPool(5);openStudy(tr("Derin öğren"),p->{add(p,label(tr("Çalışma listem")+" · "+pool.size(),18,WHITE,true),0);if(pool.isEmpty())add(p,label(tr("Bu grupta henüz kart yok."),14,MUTED,false),12);for(JSONObject c:pool)add(p,iconAction("book",val(c,"word"),WHITE,()->openDeep(c)),6);});}
    void coach(){
        syncDay();LinearLayout p=panel();title(p,tr("Quiz merkezi"));add(p,label(quizCorrect+" / "+quizAnswered+" · "+tr("Doğru cevap"),24,GOLD,true),8);
        coachAction(p,"quiz","Karışık quiz",0);coachAction(p,"hard","Zorlandığım kelimeler",1);coachAction(p,"calendar","Bugünkü çalışma",2);coachAction(p,"spark","Kolay kelimeler",3);coachAction(p,"again","Yanlış cevaplar",4);coachAction(p,"bookmark","Çalışma listem",5);coachAction(p,"book","Akademik kelimeler ve ifadeler",6);coachAction(p,"chart","Grafik & istatistik",7);
        LinearLayout d=panel();title(d,tr("Derin öğren"));add(d,iconAction("bookmark",tr("Çalışma listem")+" · "+deepSaved.size(),GOLD,this::deepCenter),10);add(d,iconAction("book",tr("Kart çalışmasına geç"),WHITE,()->go(1)),8);
        add(content,label(tr("AI koç, sınav modülleri ve kullanıcı hesapları bu yerel önizlemede henüz bağlantılı değil."),12,MUTED,false),14);
    }

}
