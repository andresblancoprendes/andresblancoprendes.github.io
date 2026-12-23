package es.obradoiro.ligauwidget;
import java.util.*;
final class Competition {
 static String label(boolean second,String group,int rank){
  if(second){if("A".equals(group)){if(rank<=2)return "Semifinal";if(rank<=4)return "Cuartos";if(rank<=6)return "Play-in";return "Fuera";}return rank<=2?"Play-in":"Fuera";}
  if("A".equals(group)){if(rank<=4)return "Sigue en A";if(rank<=6)return "Play-out";return "Baja a B";}return rank==1?"Sube a A":rank<=3?"Play-out":"Sigue en B";
 }
 static String color(boolean second,String group,int rank){
  String label=label(second,group,rank);
  switch(label){case "Semifinal":case "Sigue en A":case "Sube a A":return "#66D9A0";case "Cuartos":return "#73BCE3";case "Play-in":case "Play-out":return "#F6CF67";case "Baja a B":return "#FF7186";default:return "#A8BED4";}
 }
 static boolean showRound(String filter,String group,String h,String a,String[] favorites){
  if(filter.equals("both"))return true;
  if(filter.equals("favorites"))return Arrays.asList(favorites).contains(Teams.code(h))||Arrays.asList(favorites).contains(Teams.code(a))||Arrays.asList(favorites).contains(Teams.LEAGUE);
  if(filter.equals("A")||filter.equals("B"))return group.isEmpty()||filter.equals(group);
  return true;
 }
 static Map<String,String> groupsAfter(List<Data.Fixture> all){
  Map<String,String> first=new HashMap<>();for(Teams.Team t:Teams.ALL)first.put(t.code,t.group);
  List<Data.Fixture> done=new ArrayList<>();for(Data.Fixture f:all)if(f.rn<=14&&f.end)done.add(f);
  List<Data.Entry> ranked=Data.rank(done,first);Map<String,String> result=new HashMap<>(first);int a=0,b=0;
  for(Data.Entry e:ranked){if(e.group.equals("A")&&++a==7)result.put(e.c,"B");if(e.group.equals("B")&&++b==1)result.put(e.c,"A");}
  for(Data.Fixture f:all)if(f.rn==15&&f.end){result.put(f.h,f.hs>f.as?"A":"B");result.put(f.a,f.as>f.hs?"A":"B");}
  for(Data.Fixture f:all)if(f.rn>=16&&f.rn<=29&&(f.group.equals("A")||f.group.equals("B"))){result.put(f.h,f.group);result.put(f.a,f.group);}
  return result;
 }
}
