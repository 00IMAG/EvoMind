package ma.evomind.seed;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.widget.*;
import java.net.*;
import java.util.*;
import org.json.*;

class Updates {
  static final String repo = "00IMAG/EvoMind";

  static void check(Activity a, TextView button, boolean manual) {
    SharedPreferences prefs = a.getSharedPreferences("updates", 0);
    if (!manual && System.currentTimeMillis() - prefs.getLong("last", 0) < 3600000) return;
    if (!button.isEnabled()) return;
    button.setEnabled(false);
    if (manual) button.setText("…");
    new Thread(
            () -> {
              String msg = "Connexion à GitHub impossible.";
              String url = null;
              HttpURLConnection c = null;
              try {
                c =
                    (HttpURLConnection)
                        new URL("https://api.github.com/repos/" + repo + "/releases/latest")
                            .openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "EvoMind-Android");
                c.setInstanceFollowRedirects(false);
                if (c.getResponseCode() == 404)
                  msg = "Aucune version publique disponible sur GitHub.";
                else if (c.getResponseCode() == 200) {
                  try (Scanner s = new Scanner(c.getInputStream(), "UTF-8").useDelimiter("\\A")) {
                    JSONObject release = new JSONObject(s.next());
                    String tag = release.getString("tag_name");
                    if (!tag.matches("build-[0-9]+")) throw new Exception();
                    int build = Integer.parseInt(tag.substring(6));
                    int current =
                        a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionCode;
                    msg = "EvoMind est à jour.";
                    if (build > current) {
                      msg = "APK absent de la version publiée.";
                      JSONArray files = release.getJSONArray("assets");
                      for (int i = 0; i < files.length(); i++)
                        if ("EvoMind.apk".equals(files.getJSONObject(i).getString("name")))
                          url =
                              "https://github.com/"
                                  + repo
                                  + "/releases/download/"
                                  + tag
                                  + "/EvoMind.apk";
                    }
                    prefs.edit().putLong("last", System.currentTimeMillis()).apply();
                  }
                }
              } catch (Exception ignored) {
              } finally {
                if (c != null) c.disconnect();
              }
              final String link = url, message = msg;
              a.runOnUiThread(
                  () -> {
                    if (a.isDestroyed() || a.isFinishing()) return;
                    button.setEnabled(true);
                    button.setText(link == null ? "Update" : "Update ↓");
                    if (link != null)
                      new AlertDialog.Builder(a)
                          .setTitle("Nouvelle version")
                          .setMessage(
                              "Télécharger depuis GitHub puis confirmer l’installation dans Android"
                                  + " ?")
                          .setNegativeButton("Plus tard", null)
                          .setPositiveButton(
                              "Télécharger",
                              (d, w) -> {
                                try {
                                  a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
                                } catch (Exception e) {
                                  Toast.makeText(a, "Navigateur indisponible", 1).show();
                                }
                              })
                          .show();
                    else if (manual) Toast.makeText(a, message, 1).show();
                  });
            })
        .start();
  }
}
