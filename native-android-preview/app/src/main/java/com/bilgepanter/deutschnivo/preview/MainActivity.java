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

/** Offline-only, native Android views. No browser, web renderer, network, or account access. */
public final class MainActivity extends Activity {
    static final int BG=0xff131312, PANEL=0xff252b25, EDGE=0xff494e46, GOLD=0xfff9bb19, WHITE=0xfffafaf4, MUTED=0xffb6b9b1;
    final ArrayList<JSONObject> cards = new ArrayList<>();
    final HashSet<String> learned = new HashSet<>();
    SharedPreferences prefs;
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
        learned.addAll(prefs.getStringSet("learned", Collections.emptySet()));
        loadCatalog();
        cursor=cards.isEmpty()?0:Math.min(Math.max(0,prefs.getInt("cursor",0)),cards.size()-1);
        if(state!=null){page=Math.max(0,Math.min(4,state.getInt("page",0)));search=state.getString("search","");revealed=state.getBoolean("revealed",false);}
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
    @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putInt("page",page);out.putString("search",search);out.putBoolean("revealed",revealed);}
    @Override protected void onDestroy(){if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
    private void loadCatalog(){
        ArrayList<JSONObject> loaded=new ArrayList<>(); HashSet<String> ids=new HashSet<>();
        try { for(int i=1;i<=6;i++){
            try(InputStream in=getAssets().open("vocabulary-"+i+".json"); ByteArrayOutputStream bytes=new ByteArrayOutputStream()){
                byte[] b=new byte[8192]; int n; while((n=in.read(b))!=-1) bytes.write(b,0,n);
                JSONArray rows=new JSONArray(new String(bytes.toByteArray(),StandardCharsets.UTF_8));
                for(int j=0;j<rows.length();j++){JSONObject row=rows.getJSONObject(j); String id=row.getString("id"); if(!row.getString("word").trim().isEmpty() && ids.add(id)) loaded.add(row);}
            }
        } cards.addAll(loaded); } catch(Exception e){android.util.Log.e("DeutschNivoNative", "Local catalog unavailable",e);}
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
    void render(){root.removeAllViews();
        LinearLayout header=row();header.setPadding(dp(16),dp(8),dp(16),dp(10));
        ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.app_icon);logo.setScaleType(ImageView.ScaleType.FIT_CENTER);logo.setContentDescription("DeutschNivo logosu");header.addView(logo,new LinearLayout.LayoutParams(dp(50),dp(50)));
        LinearLayout name=column();name.setPadding(dp(12),0,0,0);add(name,label("DeutschNivo",22,WHITE,true),0);add(name,label("Bilge Panter · Yerel Android önizleme",12,MUTED,false),0);header.addView(name,new LinearLayout.LayoutParams(0,-2,1));root.addView(header,new LinearLayout.LayoutParams(-1,-2));
        scroll=new ScrollView(this);scroll.setFillViewport(true);content=column();content.setPadding(dp(16),dp(4),dp(16),dp(22));scroll.addView(content);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        switch(page){case 0:plan();break;case 1:study();break;case 2:vocabulary();break;case 3:progress();break;case 4:coach();break;}
        nav=row();nav.setPadding(dp(4),dp(7),dp(4),dp(7));nav.setBackgroundColor(BG);for(int i=0;i<tabs.length;i++){final int target=i;TextView v=label(tabs[i],13,i==page?BG:MUTED,true);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));v.setBackground(shape(i==page?GOLD:BG,0,12));v.setContentDescription(tabs[i]+(i==page?", seçili":""));v.setClickable(true);v.setFocusable(true);v.setOnClickListener(w->go(target));nav.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));}root.addView(nav);
    }
    void plan(){LinearLayout p=panel();title(p,"BILGE PANTER / DEUTSCHNIVO");add(p,label("Almanca yolculuğun",32,WHITE,true),12);add(p,label("B1 - C2 · Kelime çalışması",17,MUTED,false),8);add(p,label("B2",42,GOLD,true),14);
        LinearLayout c=panel();title(c,"KARTLAR");add(c,label(cards.size()+" ortak kart · yerel katalog",23,WHITE,true),9);add(c,label("İnternetsiz önizleme. Hesap eşitlemesi henüz bağlı değil.",15,MUTED,false),8);add(c,action("Devam et",true,()->go(1)),14);
        LinearLayout d=panel();title(d,"BUGÜNKÜ PLAN");add(d,label("Kelime tekrarı",24,WHITE,true),10);add(d,label(learned.size()+" öğrenildi · "+Math.max(0,cards.size()-learned.size())+" kalan",16,MUTED,false),8);add(d,action("Başla",true,()->go(1)),14);
    }
    String val(JSONObject o,String k){return o.optString(k,"");}
    void study(){if(cards.isEmpty()){add(content,label("Yerel kelime kataloğu yüklenemedi.",20,WHITE,true),20);return;}JSONObject card=cards.get(cursor);LinearLayout p=panel();title(p,"KART "+(cursor+1)+" / "+cards.size());add(p,label(val(card,"word"),32,WHITE,true),20);if(!val(card,"category").isEmpty())add(p,label(val(card,"category"),14,MUTED,false),6);add(p,action("Almanca seslendir",false,()->speak(val(card,"word"))),12);
        if(revealed){detail(p,"Türkçe",val(card,"meaning"));detail(p,"Almanca açıklama",val(card,"explanation"));detail(p,"Eş anlamlı",val(card,"syn"));detail(p,"Kolokasyon",val(card,"coll"));detail(p,"Örnek",val(card,"example"));}else add(p,label("Önce anlamı hatırlamayı dene.",16,MUTED,false),15);
        add(p,action(revealed?"Cevabı gizle":"Cevabı göster",true,()->{revealed=!revealed;render();}),18);
        if(revealed)add(p,action("Öğrendim · sonraki kart",true,()->{learned.add(val(card,"id"));save();move(1);}),10);
        LinearLayout controls=row();Button prev=action("Önceki",false,()->move(-1)), next=action("Tekrar / Sonraki",false,()->move(1));controls.addView(prev,new LinearLayout.LayoutParams(0,-2,1));LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(0,-2,1);np.leftMargin=dp(8);controls.addView(next,np);add(content,controls,12);
    }
    void detail(LinearLayout p,String heading,String value){if(value.trim().isEmpty())return;add(p,label(heading,13,GOLD,true),16);add(p,label(value,17,WHITE,false),4);}
    void move(int delta){cursor=(cursor+delta+cards.size())%cards.size();revealed=false;save();render();}
    void save(){prefs.edit().putStringSet("learned",new HashSet<>(learned)).putInt("cursor",cursor).apply();}
    void speak(String word){if(ttsReady)tts.speak(word,TextToSpeech.QUEUE_FLUSH,null,"deutsch-nivo-word");else Toast.makeText(this,"Almanca ses paketi hazır değil.",Toast.LENGTH_SHORT).show();}
    void vocabulary(){add(content,label("Kelime bankası",27,WHITE,true),10);EditText input=new EditText(this);input.setSingleLine(true);input.setHint("Almanca veya Türkçe ara");input.setHintTextColor(MUTED);input.setTextColor(WHITE);input.setBackground(shape(PANEL,EDGE,12));input.setPadding(dp(14),dp(10),dp(14),dp(10));input.setText(search);add(content,input,12);LinearLayout list=column();add(content,list,6);filter(list);input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int d){}public void onTextChanged(CharSequence s,int a,int b,int c){search=s.toString();filter(list);}public void afterTextChanged(Editable s){}});}
    void filter(LinearLayout list){list.removeAllViews();String q=search.toLowerCase(Locale.ROOT).trim();int matches=0;for(int i=0;i<cards.size();i++){JSONObject x=cards.get(i);if(!(val(x,"word")+" "+val(x,"meaning")).toLowerCase(Locale.ROOT).contains(q))continue;matches++;if(matches>80)continue;final int pos=i;Button b=action(val(x,"word")+" · "+val(x,"meaning"),false,()->{cursor=pos;save();go(1);});b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);add(list,b,7);}add(list,label(matches>80?"İlk 80 sonuç gösteriliyor. Arama ile daralt.":matches+" sonuç",14,MUTED,false),12);}
    void progress(){LinearLayout p=panel();title(p,"YEREL İLERLEME");add(p,label(learned.size()+" / "+cards.size(),38,GOLD,true),12);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setMax(Math.max(1,cards.size()));bar.setProgress(learned.size());bar.setProgressTintList(ColorStateList.valueOf(GOLD));add(p,bar,12);add(p,label("Bu cihazdaki önizleme ilerlemesi. Canlı kullanıcı hesabına aktarılmaz.",16,MUTED,false),10);add(p,action("Önizleme ilerlemesini sıfırla",false,()->new AlertDialog.Builder(this).setTitle("Yerel önizlemeyi sıfırla?").setMessage("Canlı hesabınız etkilenmez.").setNegativeButton("İptal",null).setPositiveButton("Sıfırla",(d,w)->{learned.clear();cursor=0;save();render();}).show()),16);}
    void coach(){LinearLayout p=panel();title(p,"KOÇ");add(p,label("Günlük kelime tekrarı",25,WHITE,true),12);add(p,label("Her kelimenin anlamını hatırla, örneği sesli oku ve eş anlamlıları kullanarak kendi cümleni kur.",17,WHITE,false),10);add(p,label("AI koç, sınav modülleri ve kullanıcı hesapları bu yerel önizlemede henüz bağlantılı değil.",15,MUTED,false),12);add(p,action("Kart çalışmasına geç",true,()->go(1)),15);}
}
