package es.obradoiro.ligauwidget;
import java.util.*;
final class RoundResults {
 static String[] merge(String[] prior,Map<String,String> official,String[] finals){
  Map<String,String> out=new LinkedHashMap<>();
  for(String row:prior){String[] p=RecentFinals.split(row);if(p.length>=5)out.put(p[0],row);}
  for(Map.Entry<String,String> e:official.entrySet())out.put(e.getKey(),e.getKey()+"|"+e.getValue());
  for(String row:finals){String[] p=RecentFinals.split(row);if(p.length<11||p[10].isEmpty())continue;String[] s=p[2].split("–");if(s.length==2&&s[0].matches("[0-9]+")&&s[1].matches("[0-9]+"))out.put(p[10],p[10]+"|"+Data.code(p[0])+"|"+Data.code(p[1])+"|"+s[0]+"|"+s[1]);}
  return out.values().toArray(new String[0]);
 }
 static final class View{
  final String round;final boolean ongoing;final String[] results,next;
  View(String r,boolean a,String[] f,String[] n){round=r;ongoing=a;results=f;next=n;}
 }
 static int number(String r){try{return Integer.parseInt(r.replaceFirst("^J",""));}catch(Exception e){return -1;}}
 static View view(String[] calendar,String[] scores,String[] live,long now){
  Map<String,RoundCalendar.Fixture> m=RoundCalendar.parse(calendar);
  RoundCalendar.Selection next=RoundCalendar.select(calendar,live,now);
  Map<String,String> byId=new HashMap<>();for(String r:scores){String[] x=RecentFinals.split(r);if(x.length==5&&x[3].matches("[0-9]+")&&x[4].matches("[0-9]+")&&!x[3].equals(x[4]))byId.put(x[0],r);}
  Set<String> started=new HashSet<>();String last="";int lastNumber=-1;
  for(RoundCalendar.Fixture f:m.values()){
   boolean finished=f.finalised()||byId.containsKey(f.id);
   if(finished||f.active()){
    long t=f.time();if(t==Long.MAX_VALUE||t<=now){started.add(f.round);int n=number(f.round);if(finished&&n>lastNumber){lastNumber=n;last=f.round;}}
   }
  }
  for(String r:live){String[] x=RecentFinals.split(r);if(x.length>10&&m.containsKey(x[10]))started.add(m.get(x[10]).round);}
  boolean ongoing=started.contains(next.round)&&(next.open||live.length>0);
  String round=ongoing?next.round:last;
  List<RoundCalendar.Fixture> sorted=new ArrayList<>(m.values());sorted.sort(Comparator.comparingLong(RoundCalendar.Fixture::time).thenComparing(f->f.id));
  List<String> results=new ArrayList<>();
  for(RoundCalendar.Fixture f:sorted)if(f.round.equals(round)&&byId.containsKey(f.id)){String[] x=RecentFinals.split(byId.get(f.id));results.add(f.id+"|"+f.home+"|"+f.away+"|"+x[3]+"–"+x[4]);}
  return new View(round,ongoing,results.toArray(new String[0]),ongoing?new String[0]:next.pending);
 }
}
