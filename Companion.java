package ma.evomind.seed;

import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.DateFormat;

final class Companion {
  final Main a;
  final Journal db;
  final EvoView evo;
  final TextView status;
  final SharedPreferences prefs;
  Journal.Item due,reflection;
  boolean busy;
  final String[] types={"ملاحظة","هدف","تذكير"};
  Companion(Main a,LinearLayout root){
    this.a=a;db=Journal.get(a);prefs=a.getSharedPreferences("ai",0);
    LinearLayout bar=a.row();bar.setPadding(a.dp(8),0,a.dp(8),0);
    evo=new EvoView(a);bar.addView(evo,a.dp(62),a.dp(62));
    status=a.text("",14,a.white);status.setMaxLines(3);status.setEllipsize(android.text.TextUtils.TruncateAt.END);
    a.stretch(bar,status);bar.addView(a.button("دفتري",v->menu()));
    evo.setOnClickListener(v->{evo.happy();menu();});
    status.setOnClickListener(v->{if(due!=null)detail(due);
      else if(reflection!=null)detail(reflection);else menu();});
    root.addView(bar);
  }
  void work(Runnable job){
    Journal.io.execute(()->{
      try{job.run();}
      catch(RuntimeException e){ui(()->Toast.makeText(a,"تعذر فتح الدفتر أو ضبط التنبيه",1).show());}
    });
  }
  void ui(Runnable r){a.runOnUiThread(()->{if(!a.isDestroyed()&&!a.isFinishing())r.run();});}
  String time(long stamp){return DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(stamp));}
  void mood(boolean thinking){
    if(busy!=thinking){busy=thinking;evo.think(busy);}
    String name=a.mem.getString("what is my name","");
    status.setText(busy?"كنفكر…":due!=null?(due.kind==1?"فين وصلتي فـ ":"جا وقت ")+due.body+"؟":
      reflection!=null?"واش هاد المعلومة ما زالت صحيحة؟ "+reflection.body:
      "سلام"+(name.isEmpty()?"":" "+Focus.cut(name,24))+"، أنا إيفو. شنو باغي نتابعو مع بعض؟");
  }
  final Runnable tick=()->refresh();
  void stop(){status.removeCallbacks(tick);}
  void refresh(){
    work(()->{
      long now=System.currentTimeMillis(),next=0;Journal.Item first=null;
      List<Journal.Item> notes=new ArrayList<>();
      for(Journal.Item i:db.list()){
        if(i.done)continue;
        if(i.kind==0){notes.add(i);continue;}
        if(i.due==0)continue;
        if(i.due<=now){first=i;break;}
        if(next==0)next=i.due;
      }
      final Journal.Item current=first;final long wake=next;
      ui(()->{
        stop();due=prefs.getBoolean("initiative",true)?current:null;
        reflection=null;
        if(prefs.getBoolean("initiative",true)&&due==null&&!notes.isEmpty()&&prefs.getBoolean("review",false)){
          int day=Calendar.getInstance().get(Calendar.DAY_OF_YEAR);
          if(prefs.getInt("reviewed",-1)!=day)reflection=notes.get(day%notes.size());
        }
        mood(busy);
        if(wake>0&&a.hasWindowFocus())status.postDelayed(tick,Math.max(500,wake-System.currentTimeMillis()+100));
      });
      CheckIn.schedule(a.getApplicationContext());
    });
  }
  void menu(){
    new AlertDialog.Builder(a).setTitle("إيفو  ·  دفتري")
      .setItems(new String[]{"＋  ملاحظة","＋  هدف نتابعوه","＋  تذكير","كلشي فدفتري","بحث فدفتري",
        "المبادرة داخل التطبيق  ·  "+(prefs.getBoolean("initiative",true)?"مفعّلة":"متوقفة"),
        "مراجعة ملاحظة كل نهار  ·  "+(prefs.getBoolean("review",false)?"مفعّلة":"متوقفة"),
        "إشعارات الهاتف  ·  "+(CheckIn.enabled(a)&&CheckIn.available(a)?"مفعّلة":"متوقفة")},(d,i)->{
          if(i<3)edit(null,i,a.input.getText().toString());
          else if(i==3)list("");
          else if(i==4){
            EditText field=a.field("كلمة من الملاحظة");
            new AlertDialog.Builder(a).setTitle("بحث").setView(field).setPositiveButton("قلب",(z,v)->list(field.getText().toString().trim())).show();
          }else if(i==5){prefs.edit().putBoolean("initiative",!prefs.getBoolean("initiative",true)).apply();refresh();}
          else if(i==6){prefs.edit().putBoolean("review",!prefs.getBoolean("review",false)).apply();refresh();}
          else notifications();
        }).setNegativeButton("إغلاق",null).show();
  }
  void notifications(){
    if(CheckIn.enabled(a)&&CheckIn.available(a)){toggle(false);return;}
    if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0){
      a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},91);return;
    }
    toggle(true);
  }
  void toggle(boolean on){
    boolean ok=on&&CheckIn.available(a);
    prefs.edit().putBoolean("checkins",ok).apply();refresh();
    Toast.makeText(a,ok?"فعّلت التنبيهات التقريبية":on?"فعّل إشعارات EvoMind من إعدادات الهاتف":"توقفت الإشعارات",1).show();
  }
  boolean handle(String s){
    String k=Brain.key(s);
    if(k.matches("دفتري|شنو عندي اليوم|شنو باقي ليا|my tasks|mes taches")){list("");return true;}
    String[] cmd=IntentRules.command(s);
    if(cmd==null)return false;
    edit(null,Integer.parseInt(cmd[0]),cmd[1]);return true;
  }
  void list(String query){
    work(()->{
      List<Journal.Item> rows=query.isEmpty()?db.list():db.search(query);
      String[] names=new String[rows.size()];
      for(int n=0;n<rows.size();n++){
        Journal.Item i=rows.get(n);
        names[n]=(i.done?"✓ ":"")+types[i.kind]+" · "+i.body+(i.due>0?"\n"+time(i.due):"");
      }
      ui(()->{
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(query.isEmpty()?"دفتري":"نتائج البحث · النشيطة");
        if(rows.isEmpty())b.setMessage("ما كاين حتى عنصر هنا.");
        else b.setItems(names,(d,p)->detail(rows.get(p)));
        b.setNegativeButton("رجوع",(d,p)->menu()).show();
      });
    });
  }
  void detail(Journal.Item i){
    String[] actions=i.kind==0?new String[]{"تعديل","حذف","ما زالت صحيحة ✓"}:i.done?new String[]{"تعديل","حذف"}:new String[]{"تعديل","حذف","ساليت ✓","نعاودو غدا"};
    new AlertDialog.Builder(a).setTitle(i.body).setItems(actions,(d,n)->{
      if(n==0)edit(i,i.kind,i.body);
      if(n==1)new AlertDialog.Builder(a).setMessage("نحذفها من الدفتر؟ الرسائل الظاهرة كتبقى حتى تسد المحادثة.")
        .setNegativeButton("إلغاء",null).setPositiveButton("حذف",(z,x)->change(()->db.remove(i.id),"تحذفات من الدفتر")).show();
      if(n==2&&i.kind==0){
        prefs.edit().putInt("reviewed",Calendar.getInstance().get(Calendar.DAY_OF_YEAR)).apply();
        evo.happy();refresh();return;
      }
      if(n==2)change(()->db.finish(i.id),"برافو عليك! سالينا هادي ✓");
      if(n==3)save(i.id,i.kind,i.body,IntentRules.tomorrow(System.currentTimeMillis()));
    }).setNegativeButton("رجوع",(d,n)->list("")).show();
  }
  void change(Runnable op,String result){
    work(()->{op.run();ui(()->{
      a.gemma.clearHistory();evo.happy();a.bubble(result,false);refresh();
    });});
  }
  void save(long id,int kind,String body,long when){
    change(()->db.save(id,kind,body,when),when==0?"حفظتها فدفتري":"المتابعة · "+time(when)+
      (CheckIn.enabled(a)&&CheckIn.available(a)?"\nالإشعار تقريبي":"\nداخل التطبيق. تقدر تفعّل الإشعارات من دفتري."));
  }
  void edit(Journal.Item old,int kind,String value){
    EditText field=a.field(types[kind]);field.setText(value);field.setSingleLine(false);field.setMaxLines(4);
    Calendar c=Calendar.getInstance();c.setTimeInMillis(old!=null&&old.due>System.currentTimeMillis()?old.due:IntentRules.tomorrow(System.currentTimeMillis()));
    long id=old==null?0:old.id;
    AlertDialog box=new AlertDialog.Builder(a).setTitle(types[kind]).setMessage(kind==0?"كتبقى فالهاتف وكنستعملها فالأجوبة المرتبطة بها.":"اختار التاريخ والساعة بنفسك فالمراحل الجاية.")
      .setView(field).setNegativeButton("إلغاء",null).setPositiveButton(kind==0?"حفظ":"اختيار الموعد",null).show();
    box.getButton(-1).setOnClickListener(v->{
      String body=field.getText().toString().trim().replaceAll("\\s+"," ");
      if(body.isEmpty()){field.setError("كتب شي حاجة");return;}
      if(kind==0){box.dismiss();save(id,kind,body,0);return;}
      DatePickerDialog day=new DatePickerDialog(a,(p,y,m,d)->{
        c.set(y,m,d);
        new TimePickerDialog(a,(t,h,min)->{
          c.set(y,m,d,h,min,0);c.set(Calendar.MILLISECOND,0);
          if(c.getTimeInMillis()<=System.currentTimeMillis()){field.setError("اختار موعد فالمستقبل");return;}
          box.dismiss();save(id,kind,body,c.getTimeInMillis());
        },c.get(Calendar.HOUR_OF_DAY),c.get(Calendar.MINUTE),true).show();
      },c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DATE));
      day.getDatePicker().setMinDate(System.currentTimeMillis());day.show();
    });
  }
}
