package ma.evomind.seed;

import java.util.*;
public class CompanionTest {
  static int checks;
  static void check(boolean ok){if(!ok)throw new AssertionError("Companion check "+(checks+1));checks++;}
  public static void main(String[] args){
    for(String s:new String[]{"تذكر بلي القهوة بلا سكر","Remember that I like coffee","retiens que je lis"})check(IntentRules.command(s)[0].equals("0"));
    check(IntentRules.command("هدفي هو نكمل المشروع")[1].equals("نكمل المشروع"));
    check(IntentRules.command("ذكرني نعيط لماما")[0].equals("2"));
    check(IntentRules.command("rappelle-moi de lire")[0].equals("2"));
    check(IntentRules.command("Remind me to walk")[1].equals("to walk"));
    check(IntentRules.command("can you remember this?")==null);
    check(IntentRules.command("remember")==null);
    check(IntentRules.expression("قهوة").contains("القهوة"));
    check(IntentRules.expression("شنو هو").isEmpty());
    check(!IntentRules.expression("test* / : -").contains("*"));
    for(boolean mode:new boolean[]{true,false}){
      String s=Focus.withNotes("coffee?",Collections.emptyMap(),"",mode,"Note: coffee without sugar");
      check(s.endsWith("User: coffee?")&&s.contains("coffee without sugar"));
    }
    check(IntentRules.tomorrow(System.currentTimeMillis())>System.currentTimeMillis());
    System.out.println(checks+" companion checks passed");
  }
}
