package es.obradoiro.widget;
import java.nio.file.*;import java.util.*;
public class WebExport {
 static void writeText(Path path,String content)throws Exception{Files.write(path,content.getBytes(java.nio.charset.StandardCharsets.UTF_8));}

 static String quote(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
 static String arr(String[] rows){List<String> a=new ArrayList<>();for(String r:rows)a.add(quote(r));return "["+String.join(",",a)+"]";}
 public static void main(String[] args)throws Exception{
  String html=args.length>1?new String(Files.readAllBytes(Path.of(args[1])),java.nio.charset.StandardCharsets.UTF_8):Data.get(Data.TABLE);
  String liveHtml=args.length>2?new String(Files.readAllBytes(Path.of(args[2])),java.nio.charset.StandardCharsets.UTF_8):Data.get(Data.LIVE);
  Data.Standings s=Data.standings(html);Data.RoundSnapshot r;boolean liveAvailable=true;try{r=Data.roundSnapshot(liveHtml,args.length==1);}catch(Exception e){liveAvailable=false;r=new Data.RoundSnapshot(new String[0],new String[0],new String[0],"");System.err.println(e.getMessage());}
  String[] cal=RoundCalendar.merge(new String[0],s.calendar.values().toArray(new String[0]),r.round,r.pending,r.live,r.finals);
  // Preserve the previously published calendar and supplement missing future rounds.
  String[] old=new String[0];long calendarUpdated=0; if(args.length==1){Path previous=Path.of("basketball-web/acb.json");if(Files.exists(previous))try{org.json.JSONObject prev=new org.json.JSONObject(new String(Files.readAllBytes(previous),java.nio.charset.StandardCharsets.UTF_8));calendarUpdated=prev.optLong("calendarUpdated",0);org.json.JSONArray a=prev.getJSONArray("fixtures");old=new String[a.length()];for(int i=0;i<a.length();i++)old[i]=a.getString(i);}catch(Exception ignored){}}
  if(args.length==1){String[] future=new String[0];if(System.currentTimeMillis()-calendarUpdated>8*3600000L){future=SeasonCalendar.fetch();if(future.length>=100)calendarUpdated=System.currentTimeMillis();}cal=SeasonCalendar.merge(cal,SeasonCalendar.updateCache(future,old));}
  String[] score=RoundResults.merge(new String[0],s.history,r.finals);List<String> teams=new ArrayList<>();for(Teams.Team t:Teams.ALL)teams.add(t.code+"|"+t.name);
  long time=args.length>1?Math.min(Files.getLastModifiedTime(Path.of(args[1])).toMillis(),Files.getLastModifiedTime(Path.of(args[2])).toMillis()):System.currentTimeMillis();
  writeText(Path.of(args[0]),"{\"updated\":"+time+",\"calendarUpdated\":"+calendarUpdated+",\"liveAvailable\":"+liveAvailable+",\"table\":"+arr(s.full)+",\"fixtures\":"+arr(cal)+",\"scores\":"+arr(score)+",\"live\":"+arr(r.live)+",\"teams\":"+arr(teams.toArray(new String[0]))+"}");
 }
}
