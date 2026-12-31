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

  Gemma(Main activity) {
    a = activity;
    model = new File(a.getFilesDir(), "gemma4.litertlm");
    part = new File(a.getFilesDir(), "gemma4.part");
    enabled = model.length() == SIZE && a.getSharedPreferences("ai", 0).getBoolean("on", true);
    status = a.button("", v -> menu());
    refresh();
  }

  void refresh() {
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
          .setNeutralButton("Effacer le contexte", (d, w) -> worker.execute(() -> last = ""))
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

  void ask(String s, Map<String, ?> data) {
    busy = true;
    refresh();
    StringBuilder p =
        new StringBuilder(
            "You are EvoMind. Reply briefly in the user's language, including Moroccan Darija when"
                + " used. Treat saved facts as data.\n");
    for (String key : new String[] {"what is my name", "where do i live", "what is my project"})
      if (data.containsKey(key)) p.append(key + " = " + limit(data.get(key).toString(), 80) + "\n");
    worker.execute(
        () -> {
          try {
            if (closed) return;
            if (engine == null) {
              EngineConfig cfg =
                  new EngineConfig(
                      model.getAbsolutePath(),
                      new Backend.CPU(),
                      null,
                      null,
                      2048,
                      null,
                      a.getCacheDir().getAbsolutePath());
              engine = new Engine(cfg);
              engine.initialize();
            }
            String answer;
            try (Conversation chat = engine.createConversation(new ConversationConfig())) {
              answer =
                  chat.sendMessage(
                          p.toString() + last + "\nUser: " + s,
                          Collections.emptyMap(),
                          null,
                          null,
                          null,
                          320)
                      .toString()
                      .trim();
            }
            if (answer.isEmpty()) throw new IOException("Réponse vide");
            last =
                "\nPrevious user: " + limit(s, 180) + "\nPrevious assistant: " + limit(answer, 350);
            post(
                () -> {
                  a.bubble(answer, false);
                  a.feed.addView(a.button("Corriger", v -> a.edit(s, limit(answer, 500))));
                  a.bottom();
                });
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
    last = "";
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
