package ma.evomind.seed;

import java.util.*;

public class Check {
  public static void main(String[] args) {
    Map<String, String> d = new HashMap<>();
    for (String s :
        new String[] {
          "Je m’appelle Sami",
          "Lina habite à Rabat",
          "Rabat se trouve au Maroc",
          "ساكن ف مراكش",
          "My project is Seed"
        }) {
      String[] pair = Brain.fact(s);
      d.put(pair[0], pair[1]);
    }
    String[][] checks = {
      {"شنو سميتي؟", "Sami"},
      {"Quel est mon nom ?", "Sami"},
      {"Où habite Lina ?", "Rabat → Maroc"},
      {"فين ساكن Lina", "Rabat → Maroc"},
      {"Where do I live?", "مراكش"},
      {"شنو مشروعي", "Seed"},
      {"where does Ali live?", null}
    };
    for (String[] c : checks)
      if (!Objects.equals(Brain.answer(c[0], d), c[1])) throw new AssertionError(c[0]);
    if (!Brain.canonical(Brain.key("comment je m appelle")).equals("what is my name"))
      throw new AssertionError();
    d.put("home lina", "Fès");
    if (!"Fès".equals(Brain.answer("where does Lina live?", d))) throw new AssertionError();
    System.out.println("9 checks passed");
  }
}
