package es.obradoiro.widget;
import java.nio.file.*;import java.util.*;
public class WebExport {
 static String quote(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
 static String arr(String[] rows){List<String> a=new ArrayList<>();for(String r:rows)a.add(quote(r));return "["+String.join(",",a)+"]";}
 public static void main(String[] args)throws Exception{
  String html=args.length>1?Files.readString(Path.of(args[1])):Data.get(Data.TABLE);
  String liveHtml=args.length>2?Files.readString(Path.of(args[2])):Data.get(Data.LIVE);
  Data.Standings s=Data.standings(html);Data.RoundSnapshot r;boolean liveAvailable=true;try{r=Data.roundSnapshot(liveHtml,args.length==1);}catch(Exception e){liveAvailable=false;r=new Data.RoundSnapshot(new String[0],new String[0],new String[0],"");System.err.println(e.getMessage());}
  String[] cal=RoundCalendar.merge(new String[0],s.calendar.values().toArray(new String[0]),r.round,r.pending,r.live,r.finals);
  String[] score=RoundResults.merge(new String[0],s.history,r.finals);List<String> teams=new ArrayList<>();for(Teams.Team t:Teams.ALL)teams.add(t.code+"|"+t.name);
  long time=args.length>1?Math.min(Files.getLastModifiedTime(Path.of(args[1])).toMillis(),Files.getLastModifiedTime(Path.of(args[2])).toMillis()):System.currentTimeMillis();
  Files.writeString(Path.of(args[0]),"{\"updated\":"+time+",\"liveAvailable\":"+liveAvailable+",\"table\":"+arr(s.full)+",\"fixtures\":"+arr(cal)+",\"scores\":"+arr(score)+",\"live\":"+arr(r.live)+",\"teams\":"+arr(teams.toArray(new String[0]))+"}");
 }
}
