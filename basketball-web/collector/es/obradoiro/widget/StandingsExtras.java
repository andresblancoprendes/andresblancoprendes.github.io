package es.obradoiro.widget;
import java.util.*;
import java.time.*;
/** Reads the official embedded standings, including Next.js references between teams. */
final class StandingsExtras {
 static final class Extra { final String trend,next,streak,rival,lastId,lastHome,lastAway; final String[] matches;final Map<String,String> states,history,calendar; Extra(String t,String n,String[] m,String s,String r,Map<String,String> g,Map<String,String> hist,Map<String,String> cal,String li,String lh,String la){lastId=li;lastHome=lh;lastAway=la;trend=t;next=n;matches=m;streak=s;rival=r;states=g;history=hist;calendar=cal;} }
 static Map<String,Extra> read(String html){
  Map<String,Extra> out=new HashMap<>();
  try{
   String s=html.replace("\\\"","\"");
   int p=s.indexOf("\"standings\":[{\"team\"");if(p<0)return out;
   List<?> rows=(List<?>)new Parser(s,p+12).value();
   for(Object row:rows){
    Map<?,?> r=(Map<?,?>)row;
    String team=team(r.get("team"),rows);if(team.isEmpty())continue;
    int position=num(r.get("position")),round=0,previous=0;List<?> games=(List<?>)r.get("rounds");
    // The highest nonzero official historical round is the current classification.
    for(Object o:games){Map<?,?> g=(Map<?,?>)o;int rn=num(((Map<?,?>)g.get("roundData")).get("roundNumber"));if(num(g.get("position"))>0&&rn>round)round=rn;}
    String next="",lastMatch=null,lastDetail=null,nextMatch=null,nextDetail=null;ZonedDateTime earliest=null,lastDate=null;boolean found=false;String nextRival="",lastId="",lastHome="",lastAway="";TreeMap<ZonedDateTime,String> outcomes=new TreeMap<>();Map<String,String> states=new HashMap<>(),history=new HashMap<>(),calendar=new HashMap<>();
    for(Object o:games){
     Map<?,?> g=(Map<?,?>)o;int rn=num(((Map<?,?>)g.get("roundData")).get("roundNumber"));
     if(rn==round-1)previous=num(g.get("position"));
     Object match=resolve(g.get("matchData"),rows,0);if(!(match instanceof Map))continue;Map<?,?> m=(Map<?,?>)match;
     String status=str(m.get("matchStatus"));String matchId=str(m.get("id"));if(!matchId.isEmpty())states.put(matchId,status);
     String h=team(m.get("homeTeam"),rows),a=team(m.get("awayTeam"),rows);
     if(!Teams.valid(h)||!Teams.valid(a)||(!team.equals(h)&&!team.equals(a)))continue;
     ZonedDateTime dt=Data.date(str(m.get("startDateTime")));boolean home=team.equals(h);
     if(!matchId.isEmpty()&&rn>0)calendar.put(matchId,new RoundCalendar.Fixture(matchId,"J"+rn,h.equals("ku")?"K&U":h.toUpperCase(Locale.ROOT),a.equals("ku")?"K&U":a.toUpperCase(Locale.ROOT),status.equals("POSTPONED")?"":str(m.get("startDateTime")),status).row());
     String pair=Teams.matchName(h)+" – "+Teams.matchName(a);
     if(status.equals("FINALIZED")){
      int hs=num(m.get("homeScore")),as=num(m.get("awayScore"));
      if(hs!=as&&str(m.get("homeScore")).matches("[0-9]+")&&str(m.get("awayScore")).matches("[0-9]+"))history.put(matchId,h+"|"+a+"|"+hs+"|"+as);
      if(dt!=null&&hs!=as&&str(m.get("homeScore")).matches("[0-9]+")&&str(m.get("awayScore")).matches("[0-9]+"))outcomes.put(dt,(home?hs>as:as>hs)?"V":"D");
      if(dt!=null&&hs!=as&&hs>=0&&as>=0&&(lastDate==null||dt.isAfter(lastDate))){
       lastDate=dt;lastId=matchId;lastHome=h;lastAway=a;lastMatch=Teams.matchName(h)+" "+hs+"–"+as+" "+Teams.matchName(a);
       lastDetail=((home?hs>as:as>hs)?"Victoria":"Derrota")+" · J"+rn+" · "+Data.fmt(dt,"dd/MM/yyyy");
      }continue;
     }
     if(!status.equals("NOT_STARTED")&&!status.equals("POSTPONED"))continue;
     if(status.equals("POSTPONED"))dt=null;
     if(found&&(dt==null||earliest!=null&&!dt.isBefore(earliest)))continue;
     String rival=home?a:h;
     found=true;earliest=dt;nextRival=rival;
     next=(home?"vs ":"@ ")+(rival.equals("ku")?"K&U":rival.toUpperCase(Locale.ROOT))+(dt==null?"":" · "+Data.fmt(dt,"dd/MM"));
     nextMatch=pair;nextDetail="J"+rn+" · "+(dt==null?"Por confirmar":Data.fmt(dt,"EEE dd/MM · HH:mm"))+" · "+(home?"Local":"Fuera");
    }
    String trend=previous>0&&position>0?(position<previous?"up":position>previous?"down":"same"):str(r.get("positionTrend"));
    List<String> form=new ArrayList<>(outcomes.values());String streak=String.join("",form.subList(Math.max(0,form.size()-5),form.size()));
    out.put(team,new Extra(trend,next,lastMatch==null?null:new String[]{lastMatch,lastDetail,nextMatch==null?"Sin próximo partido confirmado":nextMatch,nextDetail==null?"Consulta el calendario ACB":nextDetail},streak,nextRival,states,history,calendar,lastId,lastHome,lastAway));
   }
  }catch(Exception e){/* Optional data: leave unseen teams blank rather than guess. */}
  return out;
 }
 static int num(Object x){try{return Integer.parseInt(str(x));}catch(Exception e){return 0;}}
 static String str(Object x){return x==null?"":String.valueOf(x);}
 static Object resolve(Object x,List<?> rows,int depth){
  if(depth>20||!(x instanceof String))return x;
  String s=(String)x;int p=s.indexOf(":props:data:standings:");if(p<0)return x;
  Object v=rows;try{for(String k:s.substring(p+22).split(":"))v=v instanceof List?((List<?>)v).get(Integer.parseInt(k)):((Map<?,?>)v).get(k);return resolve(v,rows,depth+1);}catch(Exception e){return null;}
 }
 static String team(Object x,List<?> rows){Object v=resolve(x,rows,0);return v instanceof Map?Data.code(str(((Map<?,?>)v).get("abbreviatedName"))):"";}
 // Small JSON reader, only used for the known nested standings object.
 static final class Parser{
  final String s;int p;
  Parser(String s,int p){this.s=s;this.p=p;}
  void ws(){while(p<s.length()&&Character.isWhitespace(s.charAt(p)))p++;}
  char ch(){ws();return s.charAt(p);}
  Object value(){char c=ch();if(c=='"')return string();
   if(c=='{'){p++;Map<String,Object> m=new LinkedHashMap<>();if(ch()=='}'){p++;return m;}while(true){String k=string();if(ch()!=':')throw new IllegalArgumentException();p++;m.put(k,value());char x=ch();p++;if(x=='}')return m;if(x!=',')throw new IllegalArgumentException();}}
   if(c=='['){p++;List<Object> a=new ArrayList<>();if(ch()==']'){p++;return a;}while(true){a.add(value());char x=ch();p++;if(x==']')return a;if(x!=',')throw new IllegalArgumentException();}}
   int start=p;while(p<s.length()&&",]} \t\r\n".indexOf(s.charAt(p))<0)p++;if(start==p)throw new IllegalArgumentException();String t=s.substring(start,p);return t.equals("null")?null:t;
  }
  String string(){if(ch()!='"')throw new IllegalArgumentException();p++;StringBuilder b=new StringBuilder();while(p<s.length()){char c=s.charAt(p++);if(c=='"')return b.toString();if(c=='\\'){char e=s.charAt(p++);if(e=='u'){b.append((char)Integer.parseInt(s.substring(p,p+4),16));p+=4;}else if(e=='n')b.append('\n');else if(e=='r')b.append('\r');else if(e=='t')b.append('\t');else b.append(e);}else b.append(c);}throw new IllegalArgumentException();}
 }
}
