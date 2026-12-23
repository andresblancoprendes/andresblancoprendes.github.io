package es.obradoiro.widget;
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
 static String[] parseClub(String html,String club){
  Elements rows=Jsoup.parse(html).select("tr:has([class*=partidosTable__matchCell])");
  rows.removeIf(r->r.select("[class*=__shortFormatTeamName]").size()!=2||!r.select("[class*=__jornadaCell]").text().trim().matches("[0-9]+"));
  Matcher m=Pattern.compile("\"dateString\"\\s*:\\s*(?:\"([^\"]*)\"|null)\\s*,\\s*\"isUnscheduled\"\\s*:\\s*(true|false)").matcher(html.replace("\\\"","\""));
  List<String> dates=new ArrayList<>();while(m.find()){
   String raw=m.group(1)==null?"":m.group(1);
   if(m.group(2).equals("true")&&!raw.isEmpty()){ZonedDateTime date=Data.date(raw);raw=date==null?raw:date.toLocalDate().toString();}
   dates.add(raw);
  }
  if(rows.size()!=dates.size()||rows.size()<10)return new String[0];
  List<String> out=new ArrayList<>();
  for(int i=0;i<rows.size();i++){Element row=rows.get(i);Elements teams=row.select("[class*=__shortFormatTeamName]"),scores=row.select("[class*=partidosTable__score]");
   String h=Data.code(teams.get(0).text()),a=Data.code(teams.get(1).text());
   if(!Teams.valid(h)||!Teams.valid(a)||(!h.equals(club)&&!a.equals(club)))continue;
   String rn=row.select("[class*=__jornadaCell]").text().trim();if(!rn.matches("[0-9]+"))continue;int n=Integer.parseInt(rn);if(n<1||n>34)continue;
   boolean ended=scores.size()==2&&scores.get(0).text().matches("[0-9]+")&&scores.get(1).text().matches("[0-9]+")&&row.select("[class*=__scoreWinning]").size()>0;
   // Historical scores belong to the authoritative standings; fallback only provides fixtures without a final.
   if(ended)continue;
   String id="J"+rn+"-"+h+"-"+a;
   Element link=row.selectFirst("a[href*=live.acb.com/partidos/]");if(link!=null&&!Data.matchId(link.attr("href")).isEmpty())id=Data.matchId(link.attr("href"));
   out.add(new RoundCalendar.Fixture(id,"J"+rn,Teams.abbr(h).equals("OBRA")?"MOB":Teams.abbr(h),Teams.abbr(a).equals("OBRA")?"MOB":Teams.abbr(a),dates.get(i),"NOT_STARTED").row());
  }return out.toArray(new String[0]);
 }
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
 static String[] fetch(){
  ExecutorService pool=Executors.newFixedThreadPool(6);List<Callable<String[]>> tasks=new ArrayList<>();
  for(String club:Links.CODES)tasks.add(()->{try{return parseClub(Jsoup.connect(Links.team(club)+"/partidos?categoria=points&filtro=temporada").userAgent("Mozilla/5.0").timeout(7000).maxBodySize(3000000).execute().body(),club);}catch(Exception e){return new String[0];}});
  Map<String,RoundCalendar.Fixture> map=new LinkedHashMap<>();
  try{for(Future<String[]> f:pool.invokeAll(tasks,24,TimeUnit.SECONDS)){try{for(RoundCalendar.Fixture x:RoundCalendar.parse(f.get()).values())map.put(key(x),x);}catch(Exception ignored){}}}catch(InterruptedException e){Thread.currentThread().interrupt();}finally{pool.shutdownNow();}
  return RoundCalendar.serialize(map);
 }
}
