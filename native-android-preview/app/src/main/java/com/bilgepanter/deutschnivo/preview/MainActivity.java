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
    static final int BG=0xff131312, PANEL=0xff252b25, EDGE=0xff494e46, GOLD=0xfff9bb19, WHITE=0xfffafaf4, MUTED=0xffb6b9b1;
    final ArrayList<JSONObject> cards = new ArrayList<>();
    final ArrayList<JSONObject> catalogOrder = new ArrayList<>();
    final HashSet<String> learned = new HashSet<>();
    final HashMap<String,ReviewScheduler.State> reviews = new HashMap<>();
    final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
    CatalogRepository catalog;
    boolean refreshing=false;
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
        prefs=getSharedPreferences("native_preview_progress", MODE_PRIVATE);
        locale=new NativeLocale(this);
        locale.set(prefs.getString("app_language","en"));
        level=prefs.getString("profile_level","unknown");if(!Arrays.asList(levelValues).contains(level))level="unknown";
        goal=prefs.getString("profile_goal","TestDaF");if(!Arrays.asList(goalValues).contains(goal))goal="general";
        setupStep=prefs.getBoolean("onboarding_v1_done",false)?-1:0;
        learned.addAll(prefs.getStringSet("learned", Collections.emptySet()));
        loadReviews();
        catalog=new CatalogRepository(this);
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
        setContentView(root); root.requestApplyInsets();
        tts=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS && tts!=null) ttsReady=tts.setLanguage(Locale.GERMAN)>=TextToSpeech.LANG_AVAILABLE;});
        render();
    }
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("page",page);out.putString("search",search);out.putBoolean("revealed",revealed);out.putInt("setupStep",setupStep);out.putBoolean("editingProfile",editingProfile);out.putString("language",locale.language);out.putString("level",level);out.putString("goal",goal);}
    @Override protected void onDestroy(){worker.shutdownNow();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private void loadCatalog(){
        try { catalogOrder.addAll(catalog.load()); orderRoute(""); }
        catch(Exception e){android.util.Log.e("DeutschNivoNative","Catalog unavailable");}
    }
    boolean testdafRoute(){return goal.equals("TestDaF");}
    void orderRoute(String currentId){
        cards.clear();cards.addAll(catalogOrder);
        if(testdafRoute())cards.sort(Comparator.comparingInt(c->StudyRoute.priority(val(c,"category"))));
        cursor=0;restoreCard(currentId);
    }
    void restoreCard(String id){for(int i=0;i<cards.size();i++)if(id.equals(val(cards.get(i),"id"))){cursor=i;return;}}
    void refreshCatalog(){
        if(refreshing)return;
        refreshing=true;catalogStatus="Ortak katalog kontrol ediliyor…";render();
        worker.execute(()->{
            try{
                ArrayList<JSONObject> updated=catalog.refresh();
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    String current=cards.isEmpty()?"":val(cards.get(cursor),"id");
                    catalogOrder.clear();catalogOrder.addAll(updated);orderRoute(current);
                    refreshing=false;catalogStatus="Ortak katalog güncellendi";revealed=false;save();render();
                });
            }catch(Exception e){
                runOnUiThread(()->{if(isFinishing()||isDestroyed())return;refreshing=false;catalogStatus="Bağlantı kurulamadı; kayıtlı katalog korunuyor.";render();});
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
                    reviews.put(id,new ReviewScheduler.State(due,interval,last,n,correct,ReviewScheduler.clamp(stability,.01,36500),ReviewScheduler.clamp(difficulty,1,10)));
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
        long now=System.currentTimeMillis();
        for(int i=0;i<cards.size();i++){ReviewScheduler.State r=reviews.get(val(cards.get(i),"id"));if(r!=null&&r.due<=now){cursor=i;save();go(1);return;}}
        for(int i=0;i<cards.size();i++)if(!reviews.containsKey(val(cards.get(i),"id"))){cursor=i;save();go(1);return;}
        go(1);
    }
    void rate(JSONObject card,ReviewScheduler.Rating rating){
        String id=val(card,"id");ReviewScheduler.State old=reviews.get(id);boolean oldLearned=learned.contains(id);
        ReviewScheduler.State state=ReviewScheduler.review(old,rating,System.currentTimeMillis());
        reviews.put(id,state);if(rating==ReviewScheduler.Rating.GOOD||rating==ReviewScheduler.Rating.EASY)learned.add(id);else if(rating==ReviewScheduler.Rating.AGAIN)learned.remove(id);
        if(!saveReviews()){
            if(old==null)reviews.remove(id);else reviews.put(id,old);
            if(oldLearned)learned.add(id);else learned.remove(id);
            Toast.makeText(this,tr("İlerleme kaydedilemedi. Yeniden dene."),Toast.LENGTH_LONG).show();return;
        }
        move(1);
    }
    boolean saveReviews(){
        JSONObject all=new JSONObject();
        try{
            for(Map.Entry<String,ReviewScheduler.State> e:reviews.entrySet()){
                ReviewScheduler.State s=e.getValue();
                all.put(e.getKey(),new JSONObject().put("due",s.due).put("interval",s.interval).put("last",s.last).put("stability",s.stability).put("difficulty",s.difficulty).put("reviews",s.reviews).put("correct",s.correct));
            }
            return prefs.edit().putString("review_state",all.toString()).putStringSet("learned",new HashSet<>(learned)).commit();
        }catch(JSONException e){return false;}
    }
    int dp(float d){return Math.round(d*getResources().getDisplayMetrics().density);}
    LinearLayout column(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.VERTICAL);return x;}
    LinearLayout row(){LinearLayout x=new LinearLayout(this);x.setOrientation(LinearLayout.HORIZONTAL);x.setGravity(Gravity.CENTER_VERTICAL);return x;}
    GradientDrawable shape(int color,int border,int radius){GradientDrawable x=new GradientDrawable();x.setColor(color);x.setCornerRadius(dp(radius));if(border!=0)x.setStroke(dp(1),border);return x;}
    TextView label(String t,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setIncludeFontPadding(true);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    void add(LinearLayout parent,View view,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(view,p);}
    Button action(String s,boolean primary,Runnable click){Button b=new Button(this);b.setText(s);b.setTextColor(primary?BG:WHITE);b.setTextSize(15);b.setAllCaps(false);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setBackground(shape(primary?GOLD:PANEL,primary?0:EDGE,14));b.setPadding(dp(12),dp(10),dp(12),dp(10));b.setOnClickListener(v->click.run());return b;}
    LinearLayout panel(){LinearLayout p=column();p.setPadding(dp(20),dp(18),dp(20),dp(18));p.setBackground(shape(PANEL,EDGE,22));add(content,p,14);return p;}
    void title(LinearLayout p,String text){add(p,label(text,14,MUTED,true),0);}
    void go(int dest){page=dest;revealed=false;render();}
    void render(){root.removeAllViews();root.setLayoutDirection(locale.rtl()?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);
        LinearLayout header=row();header.setPadding(dp(16),dp(8),dp(16),dp(10));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.header_symbol);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);header.addView(logo,new LinearLayout.LayoutParams(dp(44),dp(48)));
        TextView name=label("DeutschNivo",18,WHITE,true);name.setSingleLine(true);name.setPaddingRelative(dp(8),0,dp(6),0);if(android.os.Build.VERSION.SDK_INT>=26)name.setAutoSizeTextTypeUniformWithConfiguration(12,22,1,android.util.TypedValue.COMPLEX_UNIT_SP);header.addView(name,new LinearLayout.LayoutParams(0,dp(48),1));
        name.setGravity(Gravity.CENTER_VERTICAL);
        Button language=languageButton(true);header.addView(language,new LinearLayout.LayoutParams(dp(66),dp(48)));
        if(setupStep<0){ImageButton account=new ImageButton(this);account.setImageResource(R.drawable.ic_account);account.setBackground(shape(PANEL,EDGE,14));account.setScaleType(ImageView.ScaleType.CENTER_INSIDE);account.setContentDescription(tr("Hesabım"));if(android.os.Build.VERSION.SDK_INT>=26)account.setTooltipText(tr("Hesabım"));account.setOnClickListener(v->go(5));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(dp(48),dp(48));ap.setMarginStart(dp(6));header.addView(account,ap);}
        root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(this);scroll.setFillViewport(true);content=column();content.setPadding(dp(16),dp(4),dp(16),dp(22));scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(setupStep>=0){onboarding();return;}
        switch(page){case 0:plan();break;case 1:study();break;case 2:vocabulary();break;case 3:progress();break;case 4:coach();break;case 5:account();break;}
        nav=row();nav.setPadding(dp(4),dp(7),dp(4),dp(7));nav.setBackgroundColor(BG);for(int i=0;i<tabs.length;i++){final int target=i;TextView v=label(tr(tabs[i]),13,i==page?BG:MUTED,true);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));v.setBackground(shape(i==page?GOLD:BG,0,12));v.setContentDescription(tr(tabs[i])+(i==page?", "+tr("seçili"):""));v.setClickable(true);v.setFocusable(true);v.setOnClickListener(w->go(target));nav.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));}root.addView(nav);
    }
    Button languageButton(boolean compact){
        String caption=compact?locale.language.toUpperCase(Locale.ROOT):"Language · "+NativeLocale.name(locale.language);
        Button b=action(caption,false,this::languageDialog);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_globe,0,0,0);
        b.setCompoundDrawablePadding(dp(compact?4:8));b.setTextSize(compact?12:15);
        b.setPadding(dp(compact?8:12),dp(8),dp(compact?8:12),dp(8));
        b.setContentDescription("Language · "+NativeLocale.name(locale.language));
        if(android.os.Build.VERSION.SDK_INT>=26)b.setTooltipText("Language · "+tr("Arayüz dili"));
        return b;
    }
    void languageDialog(){
        String[] choices=new String[NativeLocale.CODES.length];int selected=0;
        for(int i=0;i<choices.length;i++){choices[i]=NativeLocale.FLAGS[i]+"  "+NativeLocale.NAMES[i];if(NativeLocale.CODES[i].equals(locale.language))selected=i;}
        new AlertDialog.Builder(this).setTitle("Language · Sprache · "+tr("Arayüz dili")).setSingleChoiceItems(choices,selected,(d,which)->{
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
            add(p,label(tr("Google girişi ve bulut eşitlemesi bu önizlemede henüz kullanılamıyor. Kayıtlar yalnızca bu cihazda saklanır."),15,MUTED,false),8);
            add(p,action(tr("Bu cihazda devam et"),true,this::finishProfile),18);
            add(p,action(tr("Geri"),false,()->{setupStep=1;render();}),8);
        }
    }
    void titleField(LinearLayout p,String text){add(p,label(text,14,MUTED,true),18);}
    void chooseValue(boolean forLevel){
        String[] values=forLevel?levelValues:goalValues;String[] labels=new String[values.length];int current=0;
        for(int i=0;i<values.length;i++){labels[i]=forLevel?(values[i].equals("unknown")?tr("Henüz bilmiyorum"):values[i]):goalName(values[i]);if(values[i].equals(forLevel?level:goal))current=i;}
        new AlertDialog.Builder(this).setTitle(tr(forLevel?"Almanca seviyen":"Hedefin")).setSingleChoiceItems(labels,current,(d,i)->{if(forLevel)level=values[i];else goal=values[i];d.dismiss();render();}).setNegativeButton(tr("İptal"),null).show();
    }
    void finishProfile(){
        if(!prefs.edit().putString("app_language",locale.language).putString("profile_level",level).putString("profile_goal",goal).putBoolean("onboarding_v1_done",true).commit()){Toast.makeText(this,tr("Profil kaydedilemedi."),Toast.LENGTH_LONG).show();return;}
        String current=editingProfile&&!cards.isEmpty()?val(cards.get(cursor),"id"):"";orderRoute(current);save();setupStep=-1;page=editingProfile?5:0;editingProfile=false;render();
    }
    void account(){
        LinearLayout p=panel();title(p,tr("Hesabım"));add(p,label(tr("Misafir / yerel profil"),24,WHITE,true),12);
        add(p,label(tr("Google hesabı bağlı değil"),16,GOLD,true),10);
        add(p,label(tr("Google girişi ve bulut eşitlemesi bu önizlemede henüz kullanılamıyor. Kayıtlar yalnızca bu cihazda saklanır."),15,MUTED,false),8);
        LinearLayout q=panel();title(q,tr("Öğrenme profilin"));titleField(q,tr("Arayüz dili"));add(q,label(NativeLocale.name(locale.language),20,WHITE,true),5);
        add(q,languageButton(false),10);
        titleField(q,tr("Almanca seviyen"));add(q,label(levelName(),24,WHITE,true),5);
        titleField(q,tr("Hedefin"));add(q,label(goalName(goal),18,WHITE,false),5);
        add(q,action(tr("Profilini düzenle"),true,()->{editingProfile=true;setupStep=1;render();}),16);
    }
    void plan(){LinearLayout p=panel();title(p,tr("Hoş geldin"));add(p,label(tr("Almanca yolculuğun"),32,WHITE,true),12);add(p,label(testdafRoute()?"TestDaF · B2 / C1":tr("B1 - C2 · Kelime çalışması"),17,MUTED,false),8);add(p,label(levelName(),36,GOLD,true),14);add(p,label(goalName(goal),16,WHITE,false),5);
        LinearLayout c=panel();title(c,tr("Kartlar"));add(c,label(cards.size()+" "+tr("ortak kart")+" · "+tr("yerel katalog"),23,WHITE,true),9);add(c,label(tr(catalogStatus)+" "+tr("İlerleme bu cihazda saklanır."),15,MUTED,false),8);add(c,action(tr("Devam et"),true,()->go(1)),14);
        Button refresh=action(tr(refreshing?"Güncelleniyor…":"Ortak kataloğu güncelle"),false,this::refreshCatalog);refresh.setEnabled(!refreshing);add(c,refresh,8);
        LinearLayout d=panel();title(d,tr("BUGÜNKÜ PLAN"));if(testdafRoute())add(d,label("TestDaF · B2 / C1",14,GOLD,true),5);add(d,label(tr("Kelime tekrarı"),24,WHITE,true),10);add(d,label(counts(),16,MUTED,false),8);add(d,action(tr("Başla"),true,this::startReview),14);
    }
    String counts(){return dueCount()+" "+tr("Tekrar gerekli")+" · "+newCount()+" "+tr("Yeni");}
    String val(JSONObject o,String k){return o.optString(k,"");}
    void study(){if(cards.isEmpty()){add(content,label(tr("Yerel kelime kataloğu yüklenemedi."),20,WHITE,true),20);return;}JSONObject card=cards.get(cursor);LinearLayout p=panel();title(p,tr("Kart")+" "+(cursor+1)+" / "+cards.size());if(testdafRoute())add(p,label("TestDaF · B2 / C1",13,GOLD,true),4);
        SwipeCardSurface surface=new SwipeCardSurface(this,this::cardSwipe,()->showAnswer(!revealed));
        surface.setPadding(dp(12),dp(13),dp(12),dp(13));surface.setMinimumHeight(dp(132));
        surface.setGravity(Gravity.CENTER_VERTICAL);surface.setBackground(shape(BG,EDGE,16));
        surface.setContentDescription(tr("Kart")+" "+(cursor+1)+" / "+cards.size()+", "+val(card,"word")+", "+tr(revealed?"Cevabı gizle":"Cevabı göster"));
        surface.setId(R.id.swipe_card_surface);
        add(surface,label(val(card,"word"),30,WHITE,true),0);
        if(!val(card,"category").isEmpty())add(surface,label(tr(val(card,"category")),13,MUTED,false),6);
        add(surface,label((revealed?"↓  ":"↑  ")+tr(revealed?"Cevabı gizle":"Cevabı göster"),13,GOLD,true),12);
        add(p,surface,10);
        LinearLayout guide=column();guide.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        gestureRow(guide,"←","Sonraki kart","→","Önceki kart");
        gestureRow(guide,"↑","Cevabı göster","↓","Cevabı gizle");
        add(p,guide,8);
        add(p,action(tr("Almanca seslendir"),false,()->speak(val(card,"word"))),12);
        if(revealed){detail(p,tr("Anlam")+" · "+NativeLocale.name(locale.language),locale.meaning(card));if(!locale.translated(card))add(p,label(tr("Bu kartın çevirisi hazırlanıyor. Almanca açıklamayı kullanabilirsin."),14,MUTED,false),8);if(!locale.language.equals("de"))detail(p,tr("Almanca açıklama"),val(card,"explanation"));detail(p,tr("Eş / yakın anlamlılar"),locale.synonyms(card));detail(p,tr("Kolokasyon"),val(card,"coll"));detail(p,tr("Örnek"),locale.example(card));}else add(p,label(tr("Önce anlamı hatırlamayı dene."),16,MUTED,false),15);
        add(p,action(tr(revealed?"Cevabı gizle":"Cevabı göster"),true,()->showAnswer(!revealed)),18);
        if(revealed){
            detail(p,tr("Tekrarını değerlendir"),tr("Şimdi kendini değerlendir. Bu seçim bir sonraki FSRS tekrar tarihini belirler."));
            LinearLayout first=row(),second=row();
            addChoice(first,action(tr("Tekrar"),false,()->rate(card,ReviewScheduler.Rating.AGAIN)),false);
            addChoice(first,action(tr("Zor"),false,()->rate(card,ReviewScheduler.Rating.HARD)),true);
            addChoice(second,action(tr("İyi"),true,()->rate(card,ReviewScheduler.Rating.GOOD)),false);
            addChoice(second,action(tr("Kolay"),false,()->rate(card,ReviewScheduler.Rating.EASY)),true);
            add(p,first,10);add(p,second,8);
        }
        LinearLayout controls=row();Button prev=action(tr("Önceki kart"),false,()->move(-1)), next=action(tr("Sonraki kart"),false,()->move(1));controls.addView(prev,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.leftMargin=dp(8);controls.addView(next,np);add(content,controls,12);
    }
    void gestureRow(LinearLayout parent,String left,String leftKey,String right,String rightKey){
        LinearLayout line=row();line.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        TextView a=label(left+"  "+tr(leftKey),12,MUTED,false),b=label(right+"  "+tr(rightKey),12,MUTED,false);
        a.setGravity(Gravity.CENTER);b.setGravity(Gravity.CENTER);a.setPadding(dp(2),dp(3),dp(2),dp(3));b.setPadding(dp(2),dp(3),dp(2),dp(3));
        line.addView(a,new LinearLayout.LayoutParams(0,-2,1));line.addView(b,new LinearLayout.LayoutParams(0,-2,1));add(parent,line,0);
    }
    void showAnswer(boolean show){if(revealed!=show){revealed=show;render();}}
    void cardSwipe(CardGesture.Direction direction){
        switch(direction){
            case LEFT: move(1);break;
            case RIGHT: move(-1);break;
            case UP: showAnswer(true);break;
            case DOWN: showAnswer(false);break;
            default: break;
        }
    }
    void addChoice(LinearLayout row,Button button,boolean gap){LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(gap)lp.leftMargin=dp(8);row.addView(button,lp);}
    void detail(LinearLayout p,String heading,String value){if(value.trim().isEmpty())return;add(p,label(heading,13,GOLD,true),16);add(p,label(value,17,WHITE,false),4);}
    void move(int delta){cursor=(cursor+delta+cards.size())%cards.size();revealed=false;save();render();}
    void save(){prefs.edit().putInt("cursor",cursor).putString("cursor_id",cards.isEmpty()?"":val(cards.get(cursor),"id")).apply();}
    void speak(String word){if(ttsReady)tts.speak(word,TextToSpeech.QUEUE_FLUSH,null,"deutsch-nivo-word");else Toast.makeText(this,tr("Almanca ses desteği bulunamadı."),Toast.LENGTH_SHORT).show();}
    void vocabulary(){add(content,label(tr("Kelime bankası"),27,WHITE,true),10);EditText input=new EditText(this);input.setSingleLine(true);input.setHint(tr("Kelime ara"));input.setHintTextColor(MUTED);input.setTextColor(WHITE);input.setBackground(shape(PANEL,EDGE,12));input.setPadding(dp(14),dp(10),dp(14),dp(10));input.setText(search);add(content,input,12);LinearLayout list=column();add(content,list,6);filter(list);input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();filter(list);}public void afterTextChanged(Editable s){}});}
    void filter(LinearLayout list){list.removeAllViews();String q=search.toLowerCase(Locale.ROOT).trim();int matches=0;for(int i=0;i<cards.size();i++){JSONObject x=cards.get(i);if(!(val(x,"word")+" "+locale.meaning(x)).toLowerCase(Locale.ROOT).contains(q))continue;matches++;if(matches>80)continue;final int pos=i;Button b=action(val(x,"word")+" · "+locale.meaning(x),false,()->{cursor=pos;save();go(1);});b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);add(list,b,7);}add(list,label(matches>80?tr("İlk 80 sonuç gösteriliyor. Arama ile daralt."):matches+" "+tr("sonuç"),14,MUTED,false),12);}
    void progress(){LinearLayout p=panel();title(p,tr("Yerel ilerleme"));add(p,label(countLearned()+" / "+cards.size(),38,GOLD,true),12);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(Math.max(1,cards.size()));bar.setProgress(countLearned());bar.setProgressTintList(ColorStateList.valueOf(GOLD));add(p,bar,12);add(p,label(counts(),16,WHITE,true),10);add(p,label(tr("Bu cihazdaki önizleme ilerlemesi. Canlı kullanıcı hesabına aktarılmaz."),16,MUTED,false),10);add(p,action(tr("Önizleme ilerlemesini sıfırla"),false,()->new AlertDialog.Builder(this).setTitle(tr("Yerel önizlemeyi sıfırla?")).setMessage(tr("Canlı hesabınız etkilenmez.")).setNegativeButton(tr("İptal"),null).setPositiveButton(tr("Sıfırla"),(d,w)->{learned.clear();reviews.clear();cursor=0;saveReviews();save();render();}).show()),16);}
    void coach(){LinearLayout p=panel();title(p,tr("Koç"));add(p,label(tr("Günlük kelime tekrarı"),25,WHITE,true),12);add(p,label(tr("Her kelimenin anlamını hatırla, örneği sesli oku ve eş anlamlıları kullanarak kendi cümleni kur."),17,WHITE,false),10);add(p,label(tr("AI koç, sınav modülleri ve kullanıcı hesapları bu yerel önizlemede henüz bağlantılı değil."),15,MUTED,false),12);add(p,action(tr("Kart çalışmasına geç"),true,()->go(1)),15);}
}
