package com.bilgepanter.deutschnivo.preview;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import java.text.SimpleDateFormat;
import java.util.*;

/** Opt-in, local, inexact reminder. No network or exact-alarm permission. */
public final class StudyReminderReceiver extends BroadcastReceiver {
    static final String ENABLED="reminder_enabled_v1",HOUR="reminder_hour_v1",MINUTE="reminder_minute_v1";
    private static final String ACTION="com.bilgepanter.deutschnivo.STUDY_REMINDER",CHANNEL="study_reminders";
    static SharedPreferences prefs(Context context){CloudAccount.restore(context);return context.getSharedPreferences(CloudAccount.file(CloudAccount.current),Context.MODE_PRIVATE);}
    static PendingIntent alarmIntent(Context context){return PendingIntent.getBroadcast(context,2401,new Intent(context,StudyReminderReceiver.class).setAction(ACTION),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);}
    static boolean permitted(Context context){
        NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
        return manager!=null&&manager.areNotificationsEnabled()&&(Build.VERSION.SDK_INT<33||context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED);
    }
    static void schedule(Context context){
        AlarmManager alarms=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        if(alarms==null)return;PendingIntent intent=alarmIntent(context);alarms.cancel(intent);
        SharedPreferences p=prefs(context);if(!p.getBoolean(ENABLED,false)||!permitted(context))return;
        Calendar next=Calendar.getInstance();next.set(Calendar.HOUR_OF_DAY,Math.max(0,Math.min(23,p.getInt(HOUR,19))));next.set(Calendar.MINUTE,Math.max(0,Math.min(59,p.getInt(MINUTE,0))));next.set(Calendar.SECOND,0);next.set(Calendar.MILLISECOND,0);
        if(next.getTimeInMillis()<=System.currentTimeMillis())next.add(Calendar.DAY_OF_YEAR,1);
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next.getTimeInMillis(),intent);
    }
    @Override public void onReceive(Context context,Intent intent){
        SharedPreferences p=prefs(context);
        if(ACTION.equals(intent.getAction())&&p.getBoolean(ENABLED,false)&&permitted(context)){
            String day=new SimpleDateFormat("yyyy-MM-dd",Locale.ROOT).format(new Date());
            boolean done=day.equals(p.getString("aurora_day",""))&&p.getStringSet("aurora_today_cards",Collections.emptySet()).size()>=p.getInt("daily_goal_v1",20);
            if(!done){
                NativeLocale locale=new NativeLocale(context);
                locale.set(p.getString("app_language","en"));
                String body=locale.cloud("reminder");
                NotificationManager manager=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
                if(manager!=null){
                    if(Build.VERSION.SDK_INT>=26)manager.createNotificationChannel(new NotificationChannel(CHANNEL,locale.extra("Günlük hatırlatma","Tägliche Erinnerung","Daily reminder"),NotificationManager.IMPORTANCE_DEFAULT));
                    PendingIntent open=PendingIntent.getActivity(context,2402,new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
                    Notification.Builder builder=Build.VERSION.SDK_INT>=26?new Notification.Builder(context,CHANNEL):new Notification.Builder(context);
                    try{manager.notify(2403,builder.setSmallIcon(R.drawable.header_symbol).setContentTitle("DeutschNivo").setContentText(body).setContentIntent(open).setAutoCancel(true).build());}catch(SecurityException ignored){}
                }
            }
        }
        schedule(context);
    }
}
