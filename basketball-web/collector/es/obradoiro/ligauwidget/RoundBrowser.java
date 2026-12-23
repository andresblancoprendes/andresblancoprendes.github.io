package es.obradoiro.ligauwidget;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
final class RoundBrowser {
 static int current(String[] calendar,String[] scores,String[] live,long now){
  RoundResults.View v=RoundResults.view(calendar,scores,live,now);
  RoundCalendar.Selection next=RoundCalendar.select(calendar,live,now);
  int upcoming=RoundResults.number(next.round),last=RoundResults.number(v.round);
  // Stay on the last completed round until the next round starts or its 24-hour window opens.
  if(upcoming>0&&next.open)return upcoming;
  return last>0?last:Math.max(1,upcoming);
 }
 static String dateLabel(String raw){
  ZonedDateTime dt=Data.date(raw);if(dt!=null)return Data.fmt(dt,"EEE dd/MM");
  try{return LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("EEE dd/MM",Data.ES));}catch(Exception e){return "";}
 }
 static String timeLabel(String raw){ZonedDateTime dt=Data.date(raw);return dt==null?"—":Data.fmt(dt,"HH:mm");}
 static String detail(String raw){
  String d=dateLabel(raw);return d.isEmpty()?"Fecha y hora por determinar":Data.date(raw)==null?d+" · Hora por confirmar":d;
 }
 static long sortTime(RoundCalendar.Fixture f){try{return LocalDate.parse(f.start).atStartOfDay(Data.MADRID).toInstant().toEpochMilli();}catch(Exception e){return f.time();}}
 static final class Match{
  final RoundCalendar.Fixture fixture;final String score,detail,state;final String[] live;
  Match(RoundCalendar.Fixture f,String score,String detail,String state,String[] live){fixture=f;this.score=score;this.detail=detail;this.state=state;this.live=live;}
 }
 private static String[][] lastInput;
 private static List<Match> lastMatches=Collections.emptyList();
 static List<Match> matches(String[] calendar,String[] scores,String[] live,String[] recent,int round){
  List<Match> all=all(calendar,scores,live,recent);if(round==0)return all;
  List<Match> filtered=new ArrayList<>();String key="J"+round;for(Match m:all)if(key.equals(m.fixture.round))filtered.add(m);return filtered;
 }
 static synchronized List<Match> all(String[] calendar,String[] scores,String[] live,String[] recent){
  String[][] current={calendar,scores,live,recent};if(lastInput!=null&&Arrays.deepEquals(lastInput,current))return lastMatches;
  lastMatches=Collections.unmodifiableList(collect(calendar,scores,live,recent,0));lastInput=new String[][]{calendar.clone(),scores.clone(),live.clone(),recent.clone()};return lastMatches;
 }
 private static List<Match> collect(String[] calendar,String[] scores,String[] live,String[] recent,int round){
  Map<String,String> results=new HashMap<>();Map<String,String[]> running=new HashMap<>(),last=new HashMap<>();
  for(String raw:scores){String[] x=RecentFinals.split(raw);if(x.length==5&&x[3].matches("[0-9]+")&&x[4].matches("[0-9]+"))results.put(x[0],x[3]+"–"+x[4]);}
  for(String raw:live){String[] x=RecentFinals.split(raw);if(x.length>10)running.put(x[10],x);}
  for(String raw:recent){String[] x=RecentFinals.split(raw);if(x.length>10)last.put(x[10],x);}
  List<RoundCalendar.Fixture> f=new ArrayList<>(RoundCalendar.parse(calendar).values());
  f.sort(Comparator.comparingLong(RoundBrowser::sortTime).thenComparing(x->SeasonCalendar.key(x)));
  List<Match> out=new ArrayList<>();for(RoundCalendar.Fixture x:f)if(round==0||x.round.equals("J"+round)){
   String score=results.get(x.id);String[] in=running.get(x.id),fin=last.get(x.id);
   if(score!=null||x.finalised()||fin!=null)out.add(new Match(x,score!=null?score:fin!=null?fin[2]:"—","Final","FINAL",fin==null?new String[0]:fin));
   else if(in!=null)out.add(new Match(x,in[2],in[3],"LIVE",in));
   else if(x.active())out.add(new Match(x,"—","En juego · Sin datos","LIVE",new String[0]));
   else out.add(new Match(x,timeLabel(x.start),detail(x.start),"PENDING",new String[0]));
  }return out;
 }
 // Legacy pure row API kept for tests.
 static String[] rows(String[] calendar,String[] scores,String[] live,int round){
  List<String> out=new ArrayList<>();for(Match m:matches(calendar,scores,live,new String[0],round))out.add(String.join("|",m.fixture.id,m.fixture.home,m.fixture.away,m.score,m.state.equals("PENDING")?m.detail:m.state));
  return out.toArray(new String[0]);
 }
}
