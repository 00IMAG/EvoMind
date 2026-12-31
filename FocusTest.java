package ma.evomind.seed;
import java.util.*;
public class FocusTest{
 public static void main(String[]args){
 Map<String,String>d=new HashMap<>(); d.put("what is my project","Seed");
 String l="Previous assistant: Rabat";
 String q="Explain how a computer calculates a square root";
 String p=Focus.prompt(q,d,l,true);
 if(!p.endsWith(q)||p.contains(l)||p.contains("Seed"))throw new AssertionError();
 String full=Focus.prompt(q,d,l,false);
 if(!full.contains("Seed")||!full.contains(l))throw new AssertionError();
 for(String f:new String[]{"كمل","Continue","Et après ?","Can you say a little more about Rabat?"})
 if(!Focus.prompt(f,d,l,true).contains(l))throw new AssertionError(f);
 if(!Focus.prompt("ساعدني في تطوير مشروعي الجديد على الهاتف",d,l,true).contains("Seed"))throw new AssertionError();
 System.out.println("7 focus checks passed");}}
