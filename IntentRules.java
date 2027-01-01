package ma.evomind.seed;

import java.util.*;
import java.util.regex.*;

final class IntentRules {
  static final int NOTE = 0, GOAL = 1, REMINDER = 2;
  static final String[] PREFIX = {
    "تذكر(?: بلي)?|تفكر(?: بلي)?|حفظ عندك|remember(?: that)?|retiens(?: que)?|note",
    "هدفي(?: هو)?|هدف|my goal(?: is)?|goal|mon objectif|objectif",
    "ذكرني|فكرني|remind me|rappelle[- ]moi"
  };
  static String[] command(String s) {
    for (int i=0;i<PREFIX.length;i++) {
      Matcher m=Pattern.compile("^(?:"+PREFIX[i]+")(?:\\s*[:：]\\s*|\\s+)(.+)$",
          Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE).matcher(s.trim());
      if (m.matches()) return new String[]{String.valueOf(i),m.group(1).trim()};
    }
    return null;
  }
  static Set<String> terms(String s) {
    Set<String> result=new LinkedHashSet<>();
    for(String w:Brain.key(s).split(" ")) {
      if(w.length()<2 || w.matches("شنو|اش|واش|فين|كيف|كيفاش|على|عند|اللي|ديال|ديالي|بغيت|انا|عندي|لي|ما|في|عن|هو|هي|مع|كتعرف|the|my|me|is|what|how|do|and|to|are|of|you|can|for|about|that|le|la|les|mon|ma|de|des|est|un|une|que|pour|sur|je|tu|mes|en|du")) continue;
      result.add(w);
      if(w.startsWith("ال")&&w.length()>4)result.add(w.substring(2));
      else if(w.matches("[ء-ي]{3,}"))result.add("ال"+w);
      if(result.size()==16)break;
    }
    return result;
  }
  static String expression(String query) {
    StringJoiner join=new StringJoiner(" OR ");
    for(String token:terms(query))join.add("\""+token+"\"");
    return join.toString();
  }
  static long tomorrow(long now) {
    Calendar c=Calendar.getInstance();
    c.setTimeInMillis(now);c.add(Calendar.DATE,1);return c.getTimeInMillis();
  }
}
