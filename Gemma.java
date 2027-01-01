package ma.evomind.seed;

import android.app.AlertDialog;
import android.widget.TextView;
import com.google.ai.edge.litertlm.*;
import java.io.*;
import java.math.BigInteger;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;

class Gemma {
  static final String URL_MODEL =
      "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/c6a1202a829ddd234650c1adaebfa7215c935c8b/gemma-4-E2B-it.litertlm";
  static final long SIZE = 2481831936L;
  static final String HASH = "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415";
  static final ExecutorService worker = Executors.newSingleThreadExecutor();
  final Main a;
  final TextView status;
  final File model, part;
  volatile boolean paused, closed;
  boolean busy, downloading, enabled;
  Engine engine;
  String last = "";
  final ArrayDeque<String> turns=new ArrayDeque<>();
  void clearHistory(){worker.execute(()->{last="";turns.clear();});}

  Gemma(Main activity) {
    a = activity;
    model = new File(a.getFilesDir(), "gemma4.litertlm");
    part = new File(a.getFilesDir(), "gemma4.part");
    enabled = model.length() == SIZE && a.getSharedPreferences("ai", 0).getBoolean("on", true);
    status = a.button("", v -> menu());
    refresh();
  }

  void refresh() {
    a.companion.mood(busy);
    status.setKeepScreenOn(busy || downloading);
    status.setText(
        downloading
            ? "Téléchargement…  ·  Pause"
            : busy
                ? "Gemma 4  ·  Réflexion en cours…"
                : model.length() == SIZE
                    ? (enabled ? "●  Gemma 4 E2B   ·   CPU local" : "Activer Gemma 4")
                    : (part.length() > 0
                        ? "Reprendre Gemma 4  ·  " + (part.length() * 100 / SIZE) + " %"
                        : "Installer Gemma 4   ·   2,48 Go"));
  }

  void menu() {
    if (downloading) {
      paused = true;
      status.setText("Pause en cours…");
      return;
    }
    if (busy) return;
    if (model.length() == SIZE) {
      new AlertDialog.Builder(a)
          .setTitle("Gemma 4 E2B")
          .setMessage("Modèle local sur processeur. Les leçons restent dans Mémo.")
          .setPositiveButton(
              enabled ? "Désactiver" : "Activer",
              (d, w) -> {
                enabled = !enabled;
                a.getSharedPreferences("ai", 0).edit().putBoolean("on", enabled).apply();
                if (!enabled) worker.execute(this::release);
                refresh();
              })
          .setNegativeButton("Fermer", null)
          .setNeutralButton("Effacer le contexte", (d, w) -> clearHistory())
          .show();
      return;
    }
    new AlertDialog.Builder(a)
        .setTitle("Installer Gemma 4 E2B")
        .setMessage(
            "Téléchargement depuis Hugging Face. Prévois 3,5 Go disponibles et une connexion Wi-Fi."
                + " Garde EvoMind ouvert. Appuie sur la progression pour mettre en pause.")
        .setPositiveButton("Télécharger", (d, w) -> start())
        .setNegativeButton("Annuler", null)
        .show();
  }

  void post(Runnable r) {
    a.runOnUiThread(
        () -> {
          if (!closed && !a.isDestroyed()) r.run();
        });
  }

  void start() {
    downloading = true;
    paused = false;
    refresh();
    worker.execute(
        () -> {
          try {
            if (part.getUsableSpace() < SIZE - part.length() + 700000000L
                && a.getFilesDir().getUsableSpace() < SIZE - part.length() + 700000000L)
              throw new IOException("Espace insuffisant");
            if (part.length() < SIZE) download();
            if (paused) return;
            post(() -> status.setText("Vérification du fichier…"));
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(part)) {
              byte[] b = new byte[262144];
              int n;
              while ((n = in.read(b)) != -1) {
                if (paused) return;
                sha.update(b, 0, n);
              }
            }
            if (part.length() != SIZE
                || !HASH.equals(
                    String.format(Locale.ROOT, "%064x", new BigInteger(1, sha.digest())))) {
              part.delete();
              throw new IOException("Fichier incorrect. Relance le téléchargement.");
            }
            if (!part.renameTo(model)) throw new IOException("Échec de l’installation");
            post(
                () -> {
                  enabled = true;
                  a.getSharedPreferences("ai", 0).edit().putBoolean("on", true).apply();
                  a.bubble("Gemma 4 installé. Envoie un message pour lancer le modèle.", false);
                });
          } catch (Exception e) {
            post(() -> a.bubble("Téléchargement interrompu. " + e.getMessage(), false));
          } finally {
            post(
                () -> {
                  downloading = false;
                  refresh();
                });
          }
        });
  }

  void download() throws Exception {
    long offset = part.length();
    HttpURLConnection c = (HttpURLConnection) new URL(URL_MODEL).openConnection();
    try {
      c.setConnectTimeout(20000);
      c.setReadTimeout(45000);
      c.setRequestProperty("Accept-Encoding", "identity");
      if (offset > 0) c.setRequestProperty("Range", "bytes=" + offset + "-");
      int code = c.getResponseCode();
      if (code == 200) offset = 0;
      else if (code != 206
          || !String.valueOf(c.getHeaderField("Content-Range")).startsWith("bytes " + offset + "-"))
        throw new IOException("HTTP " + code);
      try (InputStream in = c.getInputStream();
          FileOutputStream out = new FileOutputStream(part, offset > 0)) {
        byte[] b = new byte[131072];
        long stamp = 0;
        while (!paused && offset < SIZE) {
          int n = in.read(b);
          if (n < 0) throw new EOFException("Reprends le téléchargement.");
          if (n + offset > SIZE) throw new IOException("Taille inattendue");
          out.write(b, 0, n);
          offset += n;
          if (System.currentTimeMillis() - stamp > 500) {
            stamp = System.currentTimeMillis();
            String info = offset / 1000000 + " / 2482 Mo   ·   Pause";
            post(() -> status.setText(info));
          }
        }
      }
    } finally {
      c.disconnect();
    }
  }

  static String limit(String s, int n) {
    return s.length() > n ? s.substring(0, n) : s;
  }

  boolean focus;
  int pairs;
  TextView normal,optimized;
  android.widget.LinearLayout controls(){
    focus=a.getSharedPreferences("ai",0).getBoolean("focus",false);
    android.widget.LinearLayout row=a.row();
    normal=a.button("Normal",v->select(false));
    optimized=a.button("Focus",v->select(true));
    a.stretch(row,normal);a.stretch(row,optimized);
    a.stretch(row,a.button("A/B",v->compare()));
    a.stretch(row,a.button("Labo",v->lab()));
    select(focus);return row;
  }
  void select(boolean mode){
    if(busy)return;
    focus=mode;a.getSharedPreferences("ai",0).edit().putBoolean("focus",mode).apply();
    for(TextView t:new TextView[]{normal,optimized}){
      boolean on=(t==optimized)==mode;
      t.setBackground(a.shape(on?a.mint:a.panel,16));t.setTextColor(on?a.ink:a.mint);
    }
  }
  void lab(){
    if(busy||downloading||a.matching)return;
    android.webkit.WebView w=new android.webkit.WebView(a);
    w.getSettings().setJavaScriptEnabled(true);w.getSettings().setAllowFileAccess(false);w.getSettings().setAllowContentAccess(false);w.getSettings().setBlockNetworkLoads(true);
    w.setWebViewClient(new android.webkit.WebViewClient(){public boolean shouldOverrideUrlLoading(android.webkit.WebView v,android.webkit.WebResourceRequest r){return true;}});
    android.app.Dialog d=new android.app.Dialog(a,android.R.style.Theme_Material_Light_NoActionBar);
    android.widget.LinearLayout box=new android.widget.LinearLayout(a);box.setOrientation(1);
    box.setPadding(0,a.dp(32),0,a.dp(28));box.addView(a.button("←   Retour à EvoMind",v->d.dismiss()));
    box.addView(w,new android.widget.LinearLayout.LayoutParams(-1,0,1));d.setContentView(box);
    d.setOnDismissListener(v->{box.removeView(w);w.destroy();});d.show();
    w.loadUrl("file:///android_asset/lab.html");
  }
  void compare(){
    if(busy||downloading||a.matching)return;
    if(!enabled){menu();return;}
    android.widget.EditText q=a.field("Même question pour les deux modes");
    q.setText(a.input.getText().toString());
    new AlertDialog.Builder(a).setTitle("Normal et Focus").setMessage("Deux réponses successives avec le même historique. Focus filtre uniquement le contexte. Le premier lancement peut inclure le chargement du modèle.").setView(q).setNegativeButton("Annuler",null).setPositiveButton("Comparer",(d,w)->{
      String s=q.getText().toString().trim();
      if(!s.isEmpty()&&!busy){a.bubble("A/B · "+s,true);generate(s,a.mem.getAll(),true,null);}
    }).show();
  }
  String resources(){
    String temp="—",ram="—";
    try{
      android.content.Intent i=a.registerReceiver(null,new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
      if(i!=null&&i.hasExtra(android.os.BatteryManager.EXTRA_TEMPERATURE))temp=String.format(Locale.FRANCE,"%.1f °C",i.getIntExtra(android.os.BatteryManager.EXTRA_TEMPERATURE,0)/10.0);
    }catch(RuntimeException ignored){}
    try{ram=(android.os.Debug.getPss()/1024)+" Mio";}catch(RuntimeException ignored){}
    return "Mémoire PSS "+ram+" · Batterie "+temp;
  }
  void ask(String s, Map<String, ?> data,String notes){generate(s,data,false,notes);}
  void generate(String s, Map<String,?> data,boolean compare,String notes){
    busy=true;refresh();final boolean first=compare?(pairs++%2!=0):focus;
    worker.execute(()->{
      try{
        if(closed)return;
        long loadStart=android.os.SystemClock.elapsedRealtime();
        boolean cold=engine==null;
        if(cold){
          try{ExperimentalFlags.INSTANCE.setEnableBenchmark(true);}catch(LinkageError ignored){}
          EngineConfig cfg=new EngineConfig(model.getAbsolutePath(),new Backend.CPU(),null,null,2048,null,a.getCacheDir().getAbsolutePath());
          engine=new Engine(cfg);engine.initialize();
        }
        long init=android.os.SystemClock.elapsedRealtime()-loadStart;
        String previous=last;
        String selected=notes==null?a.companion.db.context(s):notes;
        String full=Focus.withNotes(s,data,previous,false,selected);
        for(int pass=0;pass<(compare?2:1)&&!closed;pass++){
          boolean use=pass==0?first:!first;
          long start=android.os.SystemClock.elapsedRealtime();
          String prompt=use?Focus.withNotes(s,data,previous,true,selected):full;
          String answer;String rate="Débit indisponible"; long elapsed;
          try(Conversation chat=engine.createConversation(new ConversationConfig())){
            answer=chat.sendMessage(prompt,Collections.emptyMap(),null,null,null,320).toString().trim();
            elapsed=android.os.SystemClock.elapsedRealtime()-start;
            try{
              BenchmarkInfo info=chat.getBenchmarkInfo();
              double speed=info.getLastDecodeTokensPerSecond();
              if(speed>0&&Double.isFinite(speed))rate=String.format(Locale.FRANCE,"%.1f tokens/s",speed);
              if(info.getLastDecodeTokenCount()>0)rate+=" · "+info.getLastDecodeTokenCount()+" tokens générés";
            }catch(Exception|LinkageError ignored){}
          }
          if(answer.isEmpty())throw new IOException("Réponse vide");
          String name=use?"Focus":"Normal";
          String report=name+" · "+elapsed+" ms · "+rate+"\n"+resources()+"\nEntrée "+prompt.length()+" / "+full.length()+" caractères"+(cold&&pass==0?" · Chargement séparé "+init+" ms":"");
          if(!compare){turns.addLast("\nPrevious user: "+Focus.cut(s,180)+"\nPrevious assistant: "+Focus.cut(answer,350));
            while(turns.size()>3)turns.removeFirst();
            last=String.join("",turns);
          }
          post(()->{a.companion.evo.happy();a.bubble((compare?name+"\n":"")+answer,false);a.feed.addView(a.text(report,13,a.grey));a.feed.addView(a.button("Corriger",v->a.edit(s,Focus.cut(answer,500))));a.bottom();});
        }
          } catch (Exception | LinkageError | OutOfMemoryError e) {
            release();
            post(
                () ->
                    a.bubble(
                        "Gemma 4 • "
                            + e.getClass().getSimpleName()
                            + " "
                            + limit(String.valueOf(e.getMessage()), 180)
                            + "\nFerme les autres applications et réessaie.",
                        false));
          } finally {
            post(
                () -> {
                  busy = false;
                  refresh();
                });
          }
        });
  }

  void release() {
    last = "";turns.clear();
    if (engine != null) {
      try {
        engine.close();
      } catch (Exception | LinkageError ignored) {
      }
      engine = null;
    }
  }

  void close() {
    closed = true;
    paused = true;
    worker.execute(this::release);
  }
}
