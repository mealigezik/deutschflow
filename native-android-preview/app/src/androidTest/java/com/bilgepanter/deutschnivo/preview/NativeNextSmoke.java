package com.bilgepanter.deutschnivo.preview;

import android.app.Instrumentation;
import android.speech.tts.Voice;
import java.util.Locale;
import java.util.Collections;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

/** Device regression smoke test, only ever allowed on the isolated .dev application. */
public final class NativeNextSmoke extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    static void require(boolean value,String label){if(!value)throw new AssertionError(label);}
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            Context context=getTargetContext();
            require(context.getPackageName().endsWith(".dev"),"Refusing non-dev target");
            require(SessionVault.clear(context),"Clear isolated session");
            NativeCloudClient.Session fake=new NativeCloudClient.Session("synthetic-access","11111111-1111-4111-8111-111111111111");
            fake.setRefresh("synthetic-refresh",123456L);
            require(SessionVault.save(context,fake),"Encrypted session round trip save");
            NativeCloudClient.Session loaded=SessionVault.load(context);
            require(loaded!=null&&loaded.uid.equals(fake.uid)&&loaded.refreshToken.equals("synthetic-refresh"),"Encrypted session round trip");
            require(!context.getSharedPreferences(SessionVault.PREF,0).getAll().toString().contains("synthetic-refresh"),"No plaintext token");
            require(SessionVault.clear(context)&&SessionVault.load(context)==null,"Local signout clears envelope");
            // The test deliberately put a synthetic credential in the vault. On some
            // Android 35 launches the app may have restored it before the test cleared it.
            // Reset the isolated .dev in-memory fixture too; never touch a real account.
            runOnMainSync(()->{
                synchronized(CloudAccount.class){
                    CloudAccount.current=null;CloudAccount.restored=false;CloudAccount.verifier=null;
                    CloudAccount.restore(context);
                }
            });
            require(CloudAccount.current==null,"Cleared in-memory guest fixture");
            SharedPreferences p=context.getSharedPreferences("native_preview_progress",Context.MODE_PRIVATE);
            require(p.edit().clear().putBoolean("onboarding_v1_done",true).putString("app_language","tr").putBoolean("aurora_motion",false).putLong("catalog_last_success",System.currentTimeMillis()).commit(),"Seed isolated test data");
            Intent intent=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
            MainActivity a=(MainActivity)startActivitySync(intent);waitForIdleSync();
            AtomicReference<Throwable> failure=new AtomicReference<>();
            runOnMainSync(()->{
                try{
                    require(a.accountSession==null,"Isolated guest profile");
                    // Complete the real onboarding path if Android delivers a fresh/restored setup activity.
                    if(a.setupStep>=0)a.finishProfile();
                    require(a.setupStep<0&&!a.isFinishing()&&!a.isDestroyed(),"Study activity ready after onboarding");
                    Voice local=new Voice("test-de",Locale.GERMANY,Voice.QUALITY_HIGH,Voice.LATENCY_LOW,false,Collections.emptySet());
                    Voice other=new Voice("test-at",new Locale("de","AT"),Voice.QUALITY_HIGH,Voice.LATENCY_LOW,false,Collections.emptySet());
                    require(MainActivity.usableGermanVoice(local)&&MainActivity.compareGermanVoice(local,other)>0,"de-DE tie break");
                    require(!MainActivity.usableGermanVoice(new Voice("network",Locale.GERMANY,500,100,true,Collections.emptySet())),"No network TTS");
                    require(!MainActivity.usableGermanVoice(new Voice("missing",Locale.GERMANY,500,100,false,
                            Collections.singleton(android.speech.tts.TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))),"Missing TTS");
                    require(a.catalogOrder.size()==859,"Complete offline-first catalog");
                    JSONObject personal=new JSONObject().put("id","local:smoke-test").put("word","die Prüfaufgabe").put("meaning","deneme görevi").put("meaning_language","tr").put("category","personal").put("cefr_level","B2").put("cefr_source","estimated").put("hint_symbol","book");
                    ArrayList<JSONObject> next=new ArrayList<>(a.personalCards);next.add(personal);
                    require(a.persistPersonal(next),"Personal card stored");
                    a.restoreAll("local:smoke-test");
                    require(a.cards.size()==a.catalogOrder.size()+1,"Personal/shared isolation");
                    require(a.cardLevel(personal).equals("B2"),"Personal CEFR");
                    require(a.hintKey(personal).equals("book"),"Personal visual hint");
                    require(a.validSource(personal,2)&&!a.validSource(personal,1),"Personal source filter");
                    a.toggleFavorite(personal);require(a.validSource(personal,3),"Favorite filter");
                    require(!a.reviews.containsKey("local:smoke-test"),"Fresh isolated review");
                    a.startSession(Collections.singletonList(personal),"Undo regression");
                    require(a.activeCard!=null&&"local:smoke-test".equals(a.activeCard.optString("id")),"Personal card active; page="+a.page+", setup="+a.setupStep+", cursor="+a.cursor+", session="+a.sessionCount()+", shown="+(a.activeCard==null?"null":a.activeCard.optString("id")));
                    require(a.saveReviews(),"Persist initial review state");
                    String beforeUndo=StudySync.canonical(StudySync.capture(a.prefs));
                    JSONObject unrelated=a.catalogOrder.get(0);
                    a.rate(unrelated,ReviewScheduler.Rating.GOOD);
                    require(!a.reviews.containsKey(unrelated.optString("id")),"Reject stale card rating");
                    a.rate(personal,ReviewScheduler.Rating.HARD);
                    require(a.lastGrades.get("local:smoke-test")==ReviewScheduler.Rating.HARD,"Rating persisted");
                    a.undoRating();require(!a.reviews.containsKey("local:smoke-test"),"Undo new review");
                    require(beforeUndo.equals(StudySync.canonical(StudySync.capture(a.prefs))),"Undo restores exact persisted progress");
                    a.rate(personal,ReviewScheduler.Rating.HARD);
                    a.go(3);a.startGradeCards(ReviewScheduler.Rating.HARD);
                    require(a.page==1&&a.sessionCount()==1&&a.sessionIds.contains("local:smoke-test"),"Hard cards only");
                    a.go(3);require(a.sessionIds.isEmpty(),"Session ends");
                    for(ReviewScheduler.Rating grade:new ReviewScheduler.Rating[]{
                            ReviewScheduler.Rating.AGAIN,ReviewScheduler.Rating.GOOD,
                            ReviewScheduler.Rating.EASY,ReviewScheduler.Rating.HARD}){
                        a.restoreAll("local:smoke-test");a.go(1);a.clearFeedback();a.rate(personal,grade);
                        require(a.lastGrades.get("local:smoke-test")==grade,"Updated grade "+grade);
                        a.openGradeFilter(grade,false);
                        require(a.matchesGrade(personal),"Vocabulary grade filter "+grade);
                        a.startGradeCards(grade);
                        require(a.page==1&&a.sessionCount()==1&&a.sessionIds.contains("local:smoke-test"),"Only selected grade "+grade);
                        a.go(3);
                    }
                    a.startGradeCards(ReviewScheduler.Rating.AGAIN);
                    require(a.sessionIds.isEmpty()&&a.page==3,"Empty grade does not start a session");
                    a.locale.set("ar");a.render();require(a.locale.rtl(),"Arabic RTL");
                    require(!a.ui("Yeni kelime ekle","Wort hinzufügen","Add word").equals("Add word"),"Arabic new control");
                    require(NativeLocale.CODES.length==16,"Language count");
                    require(a.catalogOrder.stream().anyMatch(c->"A1".equals(a.cardLevel(c))),"Offline facts");
                    a.restoreAll("local:smoke-test");
                    for(String code:NativeLocale.CODES){
                        a.locale.set(code);
                        require(a.locale.cloudStrings.getJSONObject(code).length()==11,"Cloud and reminder translations");
                        int supplementCount=0;
                        for(JSONObject card:a.catalogOrder){
                            int id=card.optInt("id",0);if(id<822||id>861)continue;
                            require(a.locale.translated(card)&&code.equals(a.locale.meaningLanguage(card))&&!a.locale.meaning(card).trim().isEmpty(),"Exact-source translation "+code+" "+id);
                            String german=a.locale.germanExample(card);
                            require(!german.isEmpty()&&!german.equals(card.optString("example")),"German TTS example "+id);
                            if(id==822&&code.equals("en"))require(a.locale.meaning(card).startsWith("blunt-cut"),"Override incorrect legacy translation");
                            String example=a.locale.example(card);
                            require(example.startsWith(german),"German example retained "+code+" "+id);
                            require((code.equals("en")||code.equals("tr")||(id==822&&!code.equals("de")))?example.contains(" = "):example.equals(german),"No Turkish leak into other languages "+code+" "+id);
                            if(!code.equals("tr")&&!code.equals("de")){
                                JSONObject stale=new JSONObject(card.toString()).put("meaning","changed source");
                                require(!a.locale.translated(stale),"Reject stale translation "+code+" "+id);
                            }
                            supplementCount++;
                        }
                        require(supplementCount==40,"All 39 new cards and corrected card checked "+code);
                        if(code.equals("en")){
                            require(a.locale.englishCorrections.length()==23,"Legacy correction count");
                            int englishChecked=0;
                            for(JSONObject card:a.catalogOrder){
                                JSONObject expected=a.locale.englishCorrections.optJSONObject(card.optString("id"));
                                if(expected==null)continue;
                                require(a.locale.meaning(card).equals(expected.getString("meaning")),"Legacy meaning override "+card.optString("id"));
                                require(a.locale.example(card).equals(expected.getString("example")),"Legacy example override "+card.optString("id"));
                                englishChecked++;
                            }
                            require(englishChecked==23,"All English legacy corrections checked");
                        }
                        boolean rtl=code.equals("fa")||code.equals("ar");
                        a.go(1);
                        require(a.root.getLayoutDirection()==(rtl?1:0),"Layout "+code);
                        for(boolean reverse:new boolean[]{false,true}){
                            a.reverseCards=reverse;
                            for(boolean back:new boolean[]{false,true}){
                                a.revealed=back;a.renderFace();
                                require(a.activeFace.getContentDescription().toString().contains("≈B2"),"Accessible estimated level "+code);
                            }
                        }
                    }
                    a.toggleTheme();a.toggleTheme();
                    require(a.quizPool(1).contains(personal),"Personal quiz");
                    require(a.normalizePersonal("  FÜR   mich ").equals("für mich"),"Unicode duplicates");
                    for(String unsafe:new String[]{"=1","+1","-1","@x","　＝1","﻿=1"})
                        require(MainActivity.csvCell(unsafe).charAt(1)==39,"CSV formula guard");
                    require(MainActivity.csvCell("größer").charAt(1)=='g',"CSV Unicode");
                    java.util.LinkedHashMap<String,java.util.HashSet<String>> groups=a.copyCollections();
                    groups.put("test",new java.util.HashSet<>(java.util.Collections.singleton("local:smoke-test")));
                    require(a.saveCollections(groups),"Save collection");
                    require(a.prefs.edit().putString("own_sentence_local:smoke-test","Ein Test.").commit(),"Save sentence");
                    a.startSession(Collections.singletonList(personal),"Undo existing review");
                    a.clearFeedback();
                    String previousReview=StudySync.canonical(StudySync.capture(a.prefs));
                    ReviewScheduler.State old=a.reviews.get("local:smoke-test");
                    a.rate(personal,ReviewScheduler.Rating.EASY);
                    a.undoRating();
                    require(a.reviews.get("local:smoke-test")==old&&a.lastGrades.get("local:smoke-test")==ReviewScheduler.Rating.HARD,"Undo prior FSRS");
                    require(previousReview.equals(StudySync.canonical(StudySync.capture(a.prefs))),"Undo prior review persisted exactly");
                    JSONObject suggestion=new JSONObject().put("meaning","tren").put("explanation","Ein Verkehrsmittel")
                            .put("syn","Bahn").put("coll","Zug fahren").put("example","Der Zug kommt.").put("id","ignored");
                    require(!LocalSuggestions.parse(suggestion.toString()).has("id"),"Safe suggestion fields");
                    try{
                        LocalSuggestions.parse(suggestion.put("example","https://invalid.example").toString());
                        throw new AssertionError("Invalid suggestion accepted");
                    }catch(org.json.JSONException expected){}
                    suggestion.put("example","Der Zug kommt.").put("meaning","قطار");
                    require("قطار".equals(LocalSuggestions.parse(suggestion.toString()).getString("meaning")),"RTL AI suggestion");
                    for(String invalid:new String[]{"", "x\u202Ey", "x\n y"}){
                        try{LocalSuggestions.parse(suggestion.put("meaning",invalid).toString());throw new AssertionError("Invalid suggestion accepted");}
                        catch(org.json.JSONException expected){}
                    }
                    JSONObject legacy=new JSONObject().put("card_id",23).put("last_at",1000L).put("due_at",5000L)
                            .put("attempts",3).put("correct",2).put("last_rating","good");
                    JSONObject prior=new JSONObject();
                    java.util.Set<String> known=new java.util.HashSet<>();
                    LegacyProgress.merge(legacy,prior,known);
                    LegacyProgress.merge(legacy.put("attempts",99),prior,known);
                    require(prior.getJSONObject("23").getInt("reviews")==3&&known.contains("23"),"Keep previous schedule");
                    JSONObject left=new JSONObject().put("own_sentence_1","eins");
                    JSONObject right=new JSONObject().put("own_sentence_2","zwei");
                    require(StudyMerge.merge(new JSONObject(),left,right).length()==2,"Independent edits");
                    try{
                        StudyMerge.merge(new JSONObject(),left,right.put("own_sentence_1","anders"));
                        throw new AssertionError("Overlapping edits accepted");
                    }catch(NativeCloudClient.Conflict expected){}
                    JSONObject data=StudySync.capture(a.prefs);
                    require(!data.has("app_language")&&!data.has("catalog_last_success"),"Device fields stay local");
                    SharedPreferences second=context.getSharedPreferences("second_device_test",Context.MODE_PRIVATE);
                    require(StudySync.install(second,data,1),"Second store");
                    String same=StudySync.canonical(StudySync.capture(second));
                    require(same.equals(StudySync.canonical(data)),"Cross-store round trip");
                    require(second.edit().putString("own_sentence_during_sync","Neuer Satz.").commit(),"Edit during upload");
                    require(StudySync.acknowledgeUpload(second,data,2),"Acknowledge upload without overwriting edit");
                    require("Neuer Satz.".equals(second.getString("own_sentence_during_sync",""))&&same.equals(second.getString(StudySync.BASE,""))&&second.getLong(StudySync.REV,0)==2,"Preserve concurrent local edit and advance baseline");
                    require(!StudySync.acknowledgeUpload(second,data,1),"Reject older baseline");
                    require(StudySync.install(second,data,2),"Restore isolated fixture");
                    require(StudySync.decide("{}",same,"{}")==StudySync.Action.PUSH,"First push");
                    require(StudySync.decide("{}","{}",same)==StudySync.Action.PULL,"First pull");
                    require(StudySync.decide("{}",same,same)==StudySync.Action.ACK,"Retry after lost ACK");
                    require(StudySync.decide(same,"{}","other")==StudySync.Action.CONFLICT,"Concurrent delete");
                    try{
                        StudySync.install(second,new JSONObject().put("app_language","xx"),2);
                        throw new AssertionError("Invalid import accepted");
                    }catch(org.json.JSONException expected){
                        require(same.equals(StudySync.canonical(StudySync.capture(second))),"Invalid import left store intact");
                    }
                    a.locale.set("tr");a.render();
                    require(a.prefs.getString("personal_cards_v1","").contains("local:smoke-test"),"Local record persisted");
                    a.finish();
                }catch(Throwable e){failure.set(e);}
            });
            if(failure.get()!=null)throw new AssertionError("Device smoke failed",failure.get());
            result.putString("stream","\nNATIVE_NEXT_SMOKE_PASS\n");
            finish(android.app.Activity.RESULT_OK,result);
        }catch(Throwable e){result.putString("stream","\nNATIVE_NEXT_SMOKE_FAIL: "+e+" "+e.getCause()+"\n");finish(android.app.Activity.RESULT_CANCELED,result);}
    }
}
