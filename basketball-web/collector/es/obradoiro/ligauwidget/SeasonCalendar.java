package es.obradoiro.ligauwidget;
import java.util.*;
import java.util.regex.*;
import java.time.*;
import java.util.concurrent.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
/** Supplement a missing future round from public club season calendars. Never use
 * speculative/date-only fixtures as live status or alert triggers. */
final class SeasonCalendar {
 static String key(RoundCalendar.Fixture f){return f.round+"-"+Data.code(f.home)+"-"+Data.code(f.away);}
 static String[] merge(String[] base,String[] fallback){
  Map<String,RoundCalendar.Fixture> m=new LinkedHashMap<>();
  for(RoundCalendar.Fixture f:RoundCalendar.parse(fallback).values())m.put(key(f),f);
  for(RoundCalendar.Fixture f:RoundCalendar.parse(base).values()){
   RoundCalendar.Fixture alt=m.get(key(f));
   // An explicit unscheduled date from a club page must not be shown as a confirmed time.
   if(alt!=null&&f.pending()&&(f.start.isEmpty()||alt.start.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")))f=new RoundCalendar.Fixture(f.id,f.round,f.home,f.away,alt.start,f.status);
   m.put(key(f),f);
  }
  return RoundCalendar.serialize(m);
 }
 static String[] updateCache(String[] fresh,String[] old){
  Map<String,RoundCalendar.Fixture> m=new LinkedHashMap<>();
  for(RoundCalendar.Fixture f:RoundCalendar.parse(old).values())m.put(key(f),f);
  for(RoundCalendar.Fixture f:RoundCalendar.parse(fresh).values())m.put(key(f),f);
  return RoundCalendar.serialize(m);
 }
 static int count(String[] calendar,int round){int n=0;for(RoundCalendar.Fixture f:RoundCalendar.parse(calendar).values())if(f.round.equals("J"+round))n++;return n;}
}
