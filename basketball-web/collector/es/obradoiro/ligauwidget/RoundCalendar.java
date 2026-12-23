package es.obradoiro.ligauwidget;
import java.util.*;
/** Round selection from official fixture IDs, statuses and kickoff times, independent of the selected web page. */
final class RoundCalendar {
 static final long HOUR=3600000L,WINDOW=24*HOUR,LIVE_MAX=4*HOUR;
 static final class Fixture{
  final String id,round,home,away,start,status;
  private volatile long parsedTime=Long.MIN_VALUE;
  Fixture(String i,String r,String h,String a,String s,String st){id=i;round=r;home=h;away=a;start=s;status=st;}
  long time(){long cached=parsedTime;if(cached!=Long.MIN_VALUE)return cached;java.time.ZonedDateTime d=Data.date(start);return parsedTime=d==null?Long.MAX_VALUE:d.toInstant().toEpochMilli();}
  boolean pending(){return status.equals("NOT_STARTED")||status.equals("POSTPONED");}
  boolean active(){return status.equals("STARTED")||status.equals("IN_PROGRESS")||status.equals("LIVE");}
  boolean finalised(){return status.equals("FINALIZED");}
  String row(){return String.join("|",id,round,home,away,start,status);}
  String pendingRow(){return String.join("|",id,home,away,start);}
 }
 static Map<String,Fixture> parse(String[] raw){
  Map<String,Fixture> out=new LinkedHashMap<>();
  for(String row:raw){String[] x=RecentFinals.split(row);if(x.length==6&&!x[0].isEmpty())out.put(x[0],new Fixture(x[0],x[1],x[2],x[3],x[4],x[5]));}
  return out;
 }
 static String[] serialize(Map<String,Fixture> map){List<String> out=new ArrayList<>();for(Fixture f:map.values())out.add(f.row());return out.toArray(new String[0]);}
 static String[] merge(String[] previous,String[] official,String pageRound,String[] pending,String[] live,String[] finals){
  Map<String,Fixture> map=parse(previous);for(Fixture f:parse(official).values()){Fixture old=map.get(f.id);if(old==null||!old.finalised()||f.finalised())map.put(f.id,old!=null&&f.start.isEmpty()&&!old.start.isEmpty()&&f.finalised()?new Fixture(f.id,f.round,f.home,f.away,old.start,f.status):f);}
  for(String row:pending){String[] p=RecentFinals.split(row);if(p.length<4||p[0].isEmpty())continue;Fixture old=map.get(p[0]);if(old!=null&&(old.finalised()||old.active()))continue;
   String round=old==null?pageRound:old.round;if(round.isEmpty())continue;
   String start=p[3].isEmpty()&&old!=null?old.start:p[3];String status=old!=null&&old.status.equals("POSTPONED")?"POSTPONED":"NOT_STARTED";
   map.put(p[0],new Fixture(p[0],round,p[1],p[2],start,status));
  }
  for(String[] rows:new String[][]{live,finals})for(String row:rows){String[] p=RecentFinals.split(row);if(p.length<11||p[10].isEmpty())continue;Fixture old=map.get(p[10]);String round=old==null?pageRound:old.round;if(round.isEmpty())continue;
   boolean finished="FINAL".equals(p[3])||(old!=null&&old.finalised());
   map.put(p[10],new Fixture(p[10],round,p[0],p[1],old==null?"":old.start,finished?"FINALIZED":"STARTED"));
  }
  return serialize(map);
 }
 static String[] filterLive(String[] live,Map<String,Fixture> map){
  List<String> out=new ArrayList<>();for(String r:live){String[] x=RecentFinals.split(r);if(x.length<4||x[3].equals("FINAL"))continue;Fixture f=x.length>10?map.get(x[10]):null;if(f==null||!f.finalised())out.add(r);}return out.toArray(new String[0]);
 }
 static final class Selection{
  final String round;final String[] pending;final long openAt,nextKickoff;final boolean open;
  Selection(String r,String[] p,long o,long k,boolean on){round=r;pending=p;openAt=o;nextKickoff=k;open=on;}
 }
 static Selection select(String[] raw,String[] live,long now){
  Map<String,Fixture> map=parse(raw);
  Set<String> liveIds=new HashSet<>();String activeRound="";
  for(String row:live){String[] p=RecentFinals.split(row);if(p.length>10){liveIds.add(p[10]);Fixture f=map.get(p[10]);if(f!=null&&!f.finalised()&&!f.round.isEmpty())activeRound=f.round;}}
  Fixture next=null;for(Fixture f:map.values()){
   long t=f.time();if(f.pending()&&t!=Long.MAX_VALUE&&t>=now-LIVE_MAX&&(next==null||t<next.time()))next=f;
   if(activeRound.isEmpty()&&f.active()&&t!=Long.MAX_VALUE&&Math.abs(t-now)<=LIVE_MAX)activeRound=f.round;
  }
  String round=!activeRound.isEmpty()?activeRound:next==null?"":next.round;
  if(round.isEmpty())return new Selection("",new String[0],Long.MAX_VALUE,Long.MAX_VALUE,live.length>0);
  List<Fixture> pending=new ArrayList<>();long nextKickoff=Long.MAX_VALUE;
  for(Fixture f:map.values())if(f.round.equals(round)&&f.pending()&&!liveIds.contains(f.id)){
   long t=f.time();if(t==Long.MAX_VALUE||t>=now-LIVE_MAX){pending.add(f);nextKickoff=Math.min(nextKickoff,t);}
  }
  pending.sort(Comparator.comparingLong(Fixture::time).thenComparing(f->f.id));
  long openAt=nextKickoff==Long.MAX_VALUE?Long.MAX_VALUE:nextKickoff-WINDOW;
  // A normal split matchday remains visible after its first game; a distant postponed fixture does not hold a round open.
  if(nextKickoff!=Long.MAX_VALUE)for(Fixture f:map.values())if(f.round.equals(round)&&f.finalised()&&f.time()!=Long.MAX_VALUE&&f.time()<=now&&nextKickoff-f.time()<=72*HOUR)openAt=Math.min(openAt,f.time());
  boolean open=!activeRound.isEmpty()||live.length>0||now>=openAt;
  List<String> rows=new ArrayList<>();for(Fixture f:pending)rows.add(f.pendingRow());
  return new Selection(round,rows.toArray(new String[0]),openAt,nextKickoff,open);
 }
}
