package ma.evomind.seed;

import android.app.*;
import android.content.*;
import android.os.*;

public final class CheckIn extends BroadcastReceiver {
  static final String CHANNEL="companion";
  static boolean enabled(Context c){
    return c.getSharedPreferences("ai",0).getBoolean("checkins",false);
  }
  static NotificationManager manager(Context c){
    NotificationManager n=c.getSystemService(NotificationManager.class);
    n.createNotificationChannel(new NotificationChannel(CHANNEL,"Evo · تذكيرات",NotificationManager.IMPORTANCE_DEFAULT));
    return n;
  }
  static boolean available(Context c){
    NotificationManager n=manager(c);
    return n.areNotificationsEnabled() && n.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE;
  }
  static void schedule(Context c){
    AlarmManager alarms=c.getSystemService(AlarmManager.class);
    PendingIntent p=PendingIntent.getBroadcast(c,8,new Intent(c,CheckIn.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    alarms.cancel(p);
    NotificationManager nm=manager(c);
    if(!enabled(c)||!available(c)){nm.cancel(8);return;}
    Journal db=Journal.get(c);
    long next=db.next(),now=System.currentTimeMillis();
    if(next>0&&next<=now){
      PendingIntent open=PendingIntent.getActivity(c,8,new Intent(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
      Notification note=new Notification.Builder(c,CHANNEL)
        .setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("EvoMind")
        .setContentText("جا وقت المتابعة. نراجعوها مع بعض؟").setContentIntent(open)
        .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true).build();
      nm.notify(8,note); db.sent(now);next=db.next();
    }
    if(next>0)alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,p);
  }
  public void onReceive(Context context,Intent intent){
    PendingResult result=goAsync();
    Journal.io.execute(()->{try{schedule(context);}finally{result.finish();}});
  }
}
