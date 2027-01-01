package ma.evomind.seed;

import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import java.util.*;
import java.util.concurrent.*;

final class Journal extends SQLiteOpenHelper {
  static final ExecutorService io=Executors.newSingleThreadExecutor();
  private static Journal instance;
  static synchronized Journal get(Context c){
    if(instance==null)instance=new Journal(c.getApplicationContext());
    return instance;
  }
  private Journal(Context c){super(c,"companion.db",null,1);}
  public void onCreate(SQLiteDatabase db){
    db.execSQL("CREATE TABLE entry(id INTEGER PRIMARY KEY AUTOINCREMENT, kind INTEGER, body TEXT, due INTEGER, done INTEGER DEFAULT 0, notified INTEGER DEFAULT 0)");
    db.execSQL("CREATE INDEX schedule ON entry(done,due)");
    db.execSQL("CREATE VIRTUAL TABLE lookup USING fts4(words,tokenize=unicode61)");
  }
  public void onUpgrade(SQLiteDatabase db,int from,int to){throw new IllegalStateException("Unsupported journal version");}
  static final class Item {
    final long id,due; final int kind; final String body; final boolean done;
    Item(Cursor c){id=c.getLong(0);kind=c.getInt(1);body=c.getString(2);due=c.getLong(3);done=c.getInt(4)!=0;}
  }
  private List<Item> read(String where,String... args){
    List<Item> items=new ArrayList<>();
    try(Cursor c=getReadableDatabase().rawQuery("SELECT id,kind,body,due,done FROM entry "+where,args)){
      while(c.moveToNext())items.add(new Item(c));
    }
    return items;
  }
  List<Item> list(){return read("ORDER BY done, CASE WHEN due=0 THEN 1 ELSE 0 END,due,id DESC");}
  List<Item> search(String q){
    String expr=IntentRules.expression(q);
    if(expr.isEmpty())return Collections.emptyList();
    List<Item> hits=read("WHERE done=0 AND id IN (SELECT docid FROM lookup WHERE words MATCH ?) ORDER BY id DESC LIMIT 60",expr);
    Set<String> tokens=IntentRules.terms(q);
    Map<Long,Integer> scores=new HashMap<>();
    for(Item i:hits){
      Set<String> words=new HashSet<>(Arrays.asList(Brain.key(i.body).split(" ")));
      words.retainAll(tokens); scores.put(i.id,words.size());
    }
    hits.sort((a,b)->Integer.compare(scores.get(b.id),scores.get(a.id)));
    return hits;
  }
  String context(String query){
    StringBuilder b=new StringBuilder();
    List<Item> hits=search(query);
    for(int i=0;i<Math.min(3,hits.size());i++){
      Item item=hits.get(i);
      b.append(item.kind==0?"Note: ":item.kind==1?"Goal: ":"Reminder: ")
        .append(Focus.cut(item.body,140)).append('\n');
    }
    return b.toString();
  }
  void save(long id,int kind,String text,long due){
    SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
    try{
      ContentValues v=new ContentValues();v.put("kind",kind);v.put("body",text);v.put("due",due);v.put("done",0);v.put("notified",0);
      if(id==0)id=db.insertOrThrow("entry",null,v);
      else if(db.update("entry",v,"id=?",new String[]{""+id})==0)return;
      db.execSQL("INSERT OR REPLACE INTO lookup(docid,words) VALUES(?,?)",new Object[]{id,Brain.key(text)});
      db.setTransactionSuccessful();
    }finally{db.endTransaction();}
  }
  void remove(long id){
    SQLiteDatabase db=getWritableDatabase();db.beginTransaction();
    try{
      db.execSQL("DELETE FROM lookup WHERE docid=?",new Object[]{id});
      db.execSQL("DELETE FROM entry WHERE id=?",new Object[]{id});
      db.setTransactionSuccessful();
    }finally{db.endTransaction();}
  }
  void finish(long id){getWritableDatabase().execSQL("UPDATE entry SET done=1 WHERE id=?",new Object[]{id});}
  long next(){
    return DatabaseUtils.longForQuery(getReadableDatabase(),"SELECT coalesce(min(due),0) FROM entry WHERE done=0 AND notified=0 AND due>0",null);
  }
  void sent(long now){getWritableDatabase().execSQL("UPDATE entry SET notified=1 WHERE done=0 AND due>0 AND due<=?",new Object[]{now});}
}
