package ma.evomind.seed;

import java.util.*;
import java.util.regex.*;

public class Brain {
  static String key(String s) {
    return java.text.Normalizer.normalize(
            s.toLowerCase(Locale.ROOT).replaceAll("[أإآ]", "ا"), java.text.Normalizer.Form.NFD)
        .replaceAll("[\\p{M}ـ]", "")
        .replaceAll("[^\\p{L}\\p{N}]+", " ")
        .trim();
  }

  static String canonical(String k) {
    if (k.matches(
        "what s my name|who am i|quel est mon nom|comment je m appelle|comment je m appelle"
            + " deja|شنو سميتي|ما اسمي|اش سميتي")) return "what is my name";
    if (k.matches(
        "where am i living|ou est ce que j habite|ou j habite|ou est ce que je vis|فين ساكن|اين"
            + " اسكن")) return "where do i live";
    if (k.matches("what s my project|quel est mon projet|شنو مشروعي|ما هو مشروعي"))
      return "what is my project";
    return k;
  }

  static String[] fact(String s) {
    if (s.endsWith("?") || s.endsWith("؟")) return null;
    String[][] patterns = {
      {"my name is|je m['’ ]appelle|سميتي|اسمي", "what is my name"},
      {"i live in|j['’ ]habite [aà]|ساكن ف|اسكن في", "where do i live"},
      {"my project is|mon projet est|مشروعي هو", "what is my project"},
      {"(.+?) lives in|(.+?) habite [aà]|(.+?) ساكن ف", "home "},
      {"(.+?) is in|(.+?) se trouve (?:au|en|dans)|(.+?) كاينة ف", "region "}
    };
    for (String[] pair : patterns) {
      Matcher m =
          Pattern.compile(
                  "^(?:" + pair[0] + ") +(.+)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
              .matcher(s.replaceFirst("[.!]+$", ""));
      if (m.matches()) {
        String k = pair[1];
        for (int j = 1; j < m.groupCount(); j++) if (m.group(j) != null) k += key(m.group(j));
        return new String[] {k, m.group(m.groupCount())};
      }
    }
    return null;
  }

  static String answer(String query, Map<String, ?> facts) {
    String k = canonical(key(query));
    if (facts.containsKey(k)) return (String) facts.get(k);
    if (k.matches(
        "who am i really|my profile|mon profil|شنو كتعرف عليا|what do you know about me")) {
      StringJoiner j = new StringJoiner("\n");
      for (String f : new String[] {"what is my name", "where do i live", "what is my project"})
        if (facts.containsKey(f)) j.add(f + " → " + facts.get(f));
      return j.length() > 0 ? j.toString() : null;
    }
    Matcher m =
        Pattern.compile("^(?:where does (.+) live|ou habite (.+)|فين ساكن (.+))$").matcher(k);
    if (m.matches()) {
      String name = m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3);
      String city = (String) facts.get("home " + name);
      if (city == null) return null;
      Object region = facts.get("region " + key(city));
      return region == null ? city : city + " → " + region;
    }
    return null;
  }
}
