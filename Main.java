package ma.evomind.seed;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

public class Main extends Activity {
  static {
    try {
      System.loadLibrary("seed");
    } catch (LinkageError e) {
    }
  }

  static native int predict(ByteBuffer b);

  final int ink = 0xffffffff,
      mint = 0xff244db1,
      panel = 0xffe5edff,
      white = 0xff152749,
      grey = 0xff445875;
  SharedPreferences mem;
  LinearLayout feed;
  ScrollView scroll;
  EditText input;
  TextView count;
  volatile boolean ready = true;
  Gemma gemma;
  Companion companion;
  boolean matching;
  protected void onResume(){
    super.onResume();
    if(companion!=null)companion.refresh();
  }
  public void onWindowFocusChanged(boolean focused){
    super.onWindowFocusChanged(focused);
    if(companion!=null){if(focused)companion.refresh();else companion.stop();}
  }
  public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
    super.onRequestPermissionsResult(code,permissions,results);
    if(code==91)companion.toggle(results.length>0&&results[0]==0);
  }

  protected void onDestroy() {
    if(companion!=null)companion.stop();
    if (gemma != null) gemma.close();
    super.onDestroy();
  }

  int dp(int n) {
    return Math.round(n * getResources().getDisplayMetrics().density);
  }

  GradientDrawable shape(int color, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(radius));
    return g;
  }

  TextView text(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setPadding(dp(12), dp(9), dp(12), dp(9));
    return t;
  }

  TextView button(String s, View.OnClickListener click) {
    TextView t = text(s, 15, mint);
    t.setGravity(17);
    t.setMinHeight(dp(48));
    t.setBackground(shape(panel, 18));
    t.setOnClickListener(click);
    return t;
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  void stretch(LinearLayout l, View v) {
    l.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
  }

  EditText field(String hint) {
    EditText e = new EditText(this);
    e.setHint(hint);
    e.setHintTextColor(grey);
    e.setTextColor(white);
    e.setTextSize(16);
    e.setBackground(shape(panel, 18));
    e.setPadding(dp(14), dp(12), dp(14), dp(12));
    e.setFilters(new InputFilter[] {new InputFilter.LengthFilter(500)});
    e.setSingleLine(true);
    return e;
  }

  public void onCreate(Bundle b) {
    super.onCreate(b);
    mem = getSharedPreferences("examples", 0);
    for (String old : mem.getAll().keySet()) {
      String normalized = key(old);
      if (!old.equals(normalized) && !normalized.isEmpty() && !mem.contains(normalized))
        mem.edit().putString(normalized, mem.getString(old, "")).remove(old).apply();
    }
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(1);
    if (Build.VERSION.SDK_INT >= 29) root.setForceDarkAllowed(false);
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    getWindow().setStatusBarColor(ink);
    getWindow().setNavigationBarColor(ink);
    root.setBackgroundColor(0xfff8faff);
    if (Build.VERSION.SDK_INT >= 35) {
      getWindow().setDecorFitsSystemWindows(false);
      root.setOnApplyWindowInsetsListener(
          (v, i) -> {
            Insets z =
                i.getInsets(
                    WindowInsets.Type.systemBars()
                        | WindowInsets.Type.ime()
                        | WindowInsets.Type.displayCutout());
            v.setPadding(z.left, z.top, z.right, z.bottom);
            return i;
          });
    }
    LinearLayout header = row();
    header.setPadding(dp(12), dp(12), dp(12), dp(12));
    ImageView logo = new ImageView(this);
    logo.setImageResource(getApplicationInfo().icon);
    header.addView(logo, dp(32), dp(32));
    TextView title = text("EvoMind", 18, white);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    stretch(header, title);
    count = button("", v -> memory());
    refresh();
    header.addView(count);
    TextView update = button("Update", v -> Updates.check(this, (TextView) v, true));
    header.addView(update);
    Updates.check(this, update, false);
    root.addView(header);
    companion=new Companion(this,root);
    gemma = new Gemma(this);
    root.addView(gemma.status);root.addView(gemma.controls());
    scroll = new ScrollView(this);
    feed = new LinearLayout(this);
    feed.setOrientation(1);
    feed.setPadding(dp(14), dp(8), dp(14), dp(14));
    scroll.addView(feed);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout bar = row();
    bar.setPadding(dp(10), dp(8), dp(10), dp(12));
    input = field("Ton message…");
    stretch(bar, input);
    input.addTextChangedListener(new TextWatcher(){
      public void beforeTextChanged(CharSequence s,int start,int count,int after){}
      public void onTextChanged(CharSequence s,int start,int before,int count){if(count>0)companion.evo.listen();}
      public void afterTextChanged(Editable e){}
    });
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    input.setSingleLine(true);
    input.setImeOptions(EditorInfo.IME_ACTION_SEND | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    input.setOnEditorActionListener(
        (v, id, e) -> {
          if (e != null
              && e.getKeyCode() != KeyEvent.KEYCODE_ENTER
              && e.getKeyCode() != KeyEvent.KEYCODE_NUMPAD_ENTER) return false;
          if (e == null || e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) send();
          return true;
        });
    Button send = new Button(this);
    send.setAllCaps(false);
    send.setText("Envoyer");
    send.setMinHeight(dp(50));
    send.setOnClickListener(v -> send());
    bar.addView(new View(this), dp(8), 1);
    send.setTextColor(ink);
    send.setBackground(shape(mint, 18));
    bar.addView(send);
    root.addView(bar);
    setContentView(root);
    feed.addView(text("EVO    /    مساعدك المحلي", 12, mint));
    bubble(
 "جرب تكتب «تذكر بلي كنبغي القهوة بلا سكر»، «هدفي نقرا كل نهار» أو «ذكرني نعيط لماما». غنسولك قبل الحفظ.",
        false);
    feed.addView(button("Ajouter une leçon", v -> edit("", "")));
    scroll.addOnLayoutChangeListener(
        (v, l, t, r, bt, ol, ot, or, ob) -> {
          if (bt < ob) bottom();
        });
  }

  void refresh() {
    count.setText("Mémo · " + mem.getAll().size());
    if(companion!=null){companion.evo.happy();companion.mood(false);gemma.clearHistory();}
  }

  void bottom() {
    scroll.post(() -> scroll.scrollTo(0, feed.getHeight()));
  }

  void bubble(String s, boolean me) {
    TextView t = text(s, 17, me ? ink : white);
    t.setTextIsSelectable(true);
    t.setBackground(shape(me ? mint : panel, 18));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
    p.gravity = me ? Gravity.END : Gravity.START;
    p.setMargins(dp(me ? 38 : 0), dp(10), dp(me ? 0 : 38), dp(5));
    feed.addView(t, p);
    bottom();
  }

  String key(String q) {
    return Brain.canonical(Brain.key(q));
  }

  boolean learn(String q, String a) {
    String k = mem.contains(q) ? q : key(q);
    if (k.isEmpty() || a.trim().isEmpty() || (!mem.contains(k) && mem.getAll().size() >= 2000)) {
      Toast.makeText(this, "Enter a question and answer. Limit 2000 lessons.", 1).show();
      return false;
    }
    mem.edit().putString(k, a.trim()).apply();
    refresh();

    input.setHint("Ton message…");
    bubble("Saved  •  " + q + "\n" + a, false);
    return true;
  }

  void edit(String q, String a) {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(1);
    box.setPadding(dp(16), dp(12), dp(16), 0);
    EditText question = field("Question"), answer = field("Réponse");
    question.setText(q);
    answer.setText(a);
    box.addView(question);
    box.addView(answer);
    if (!q.isEmpty()) question.setEnabled(false);
    AlertDialog.Builder d =
        new AlertDialog.Builder(this)
            .setTitle("Apprendre")
            .setView(box)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Enregistrer", null);
    if (mem.contains(q) || mem.contains(key(q)))
      d.setNeutralButton(
          "Oublier",
          (x, y) -> {
            mem.edit().remove(mem.contains(q) ? q : key(q)).apply();
            refresh();
            bubble("Forgot  •  " + q, false);
          });
    AlertDialog dialog = d.show();
    dialog
        .getButton(-1)
        .setOnClickListener(
            v -> {
              if (learn(question.getText().toString(), answer.getText().toString()))
                dialog.dismiss();
            });
  }

  void memory() {
    String[] keys = mem.getAll().keySet().toArray(new String[0]);
    Arrays.sort(keys);
    AlertDialog.Builder d =
        new AlertDialog.Builder(this)
            .setTitle("Mémo · " + keys.length)
            .setPositiveButton("Add", (x, y) -> edit("", ""))
            .setNegativeButton("Close", null);
    if (keys.length == 0) d.setMessage("Your lessons will appear here.");
    else d.setItems(keys, (x, i) -> edit(keys[i], mem.getString(keys[i], "")));
    d.show();
  }

  void send() {
    if (gemma.busy || matching) {
      input.setError("Attends la réponse en cours");
      return;
    }
    String s = input.getText().toString().trim();
    if (s.isEmpty()) {
      input.setError("Écris un message");
      input.requestFocus();
      return;
    }
    input.setText("");
    input.requestFocus();
    bubble(s, true);
    try {
      if(!companion.handle(s))respond(s);
    } catch (RuntimeException | LinkageError ex) {
      input.setText(s);
      input.setSelection(s.length());
      bubble("Erreur locale • " + ex.getClass().getSimpleName(), false);
    }
  }

  void respond(String s) {
    String k = key(s);
    if (k.isEmpty()) {
      bubble("👋", false);
      return;
    }
    String[] fact = Brain.fact(s);
    if (fact != null) {
      learn(fact[0], fact[1]);
      return;
    }
    Map<String, ?> data = mem.getAll();
    String answer = Brain.answer(s, data);
    if (answer != null) {
      bubble(answer, false);
      feed.addView(button("Corriger", v -> edit(s, answer)));
      bottom();
      return;
    }
    matching=true;
    companion.mood(true);
    Journal.io.execute(()->{
      String match=null, context="";
      try{
        context=companion.db.context(s);
      }catch(RuntimeException error){
        gemma.post(()->bubble("تعذر البحث فدفتري",false));
      }
      try{match=nearest(k,data);}catch(RuntimeException|LinkageError ignored){}
      final String hit=match,notes=context;
      gemma.post(()->{
        matching=false;companion.mood(false);
        if(hit!=null && data.get(hit).equals(mem.getString(hit,null))){
          feed.addView(button("واش قصدك: "+hit+"؟",v->{String current=mem.getString(hit,null);if(current!=null)bubble(current,false);v.setVisibility(View.GONE);}));
          bottom();
        }
        if(gemma.enabled){gemma.ask(s,mem.getAll(),notes);return;}
        if(!notes.isEmpty()){bubble("من دفتري · نتائج قريبة\n"+notes,false);return;}
        fallback(s,k);
      });
    });
  }
  String nearest(String k,Map<String,?> data){
    ArrayList<String> keys = new ArrayList<>(data.keySet());
    keys.removeIf(p -> p.startsWith("home ") || p.startsWith("region "));
    StringBuilder rows = new StringBuilder(k);
    Map<Object, Integer> labels = new HashMap<>();
    for (String p : keys) {
      Object a = data.get(p);
      if (!labels.containsKey(a)) labels.put(a, labels.size());
      rows.append('\n').append(p).append('\t').append(labels.get(a));
    }
    byte[] bytes = rows.toString().getBytes(StandardCharsets.UTF_8);
    ByteBuffer buf = ByteBuffer.allocateDirect(bytes.length);
    buf.put(bytes);
    int i = -1;
    if (!keys.isEmpty() && ready) {
      try {
        i = predict(buf);
      } catch (LinkageError ex) {
        ready = false;
        gemma.post(()->bubble("Mode exact uniquement",false));
      }
    }
    return i<0||i>=keys.size()?null:keys.get(i);
  }
  void fallback(String s,String k){
    String a=null;
    if (a == null
        && Arrays.asList("hi", "hello", "hey", "bonjour", "salut", "سلام", "السلام عليكم", "مرحبا")
            .contains(k))
      a =
          k.matches(".*[ء-ي].*")
              ? "وعليكم السلام! شنو غادي نتعلمو اليوم؟"
              : k.startsWith("b") || k.equals("salut")
                  ? "Salut ! Que veux-tu m’apprendre ?"
                  : "Hi! What shall we learn today?";
    if (a == null) {
      bubble(
          k.matches(".*[ء-ي].*")
              ? "ما عرفتش. تقدر تعلّمني أو تسولني سؤال آخر."
              : "Je ne connais pas encore la réponse. Tu peux continuer à discuter.",
          false);
      feed.addView(button("M’apprendre la réponse", v -> edit(s, "")));
      bottom();
      return;
    }
    bubble(a, false);

    final String reply = a;
    feed.addView(button("Corriger", v -> edit(s, reply)));
    bottom();
  }
}
