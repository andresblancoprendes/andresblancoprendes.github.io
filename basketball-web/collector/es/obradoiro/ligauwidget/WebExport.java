package es.obradoiro.ligauwidget;
import java.nio.file.*;import java.util.*;
public class WebExport {
 static void writeText(Path path,String content)throws Exception{Files.write(path,content.getBytes(java.nio.charset.StandardCharsets.UTF_8));}

 static String quote(String s){return "\""+s.replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n").replace("\r","\\r").replace("\t","\\t")+"\"";}
 static String arr(String[] rows){List<String> a=new ArrayList<>();for(String r:rows)a.add(quote(r));return "["+String.join(",",a)+"]";}
 public static void main(String[] args)throws Exception{
  Data.Snapshot r=args.length>1?Data.parse(new org.json.JSONArray(new String(Files.readAllBytes(Path.of(args[1])),java.nio.charset.StandardCharsets.UTF_8)),false):Data.fetch();
  Data.Standings s=r.table;String[] score=RoundResults.merge(new String[0],s.history,r.finals);List<String> teams=new ArrayList<>();for(Teams.Team t:Teams.ALL)teams.add(t.code+"|"+t.name+"|"+t.abbr);
  long time=args.length>1?Files.getLastModifiedTime(Path.of(args[1])).toMillis():System.currentTimeMillis();
  writeText(Path.of(args[0]),"{\"updated\":"+time+",\"table\":"+arr(s.full)+",\"fixtures\":"+arr(s.calendar.values().toArray(new String[0]))+",\"scores\":"+arr(score)+",\"live\":"+arr(r.live)+",\"teams\":"+arr(teams.toArray(new String[0]))+"}");
  if(args.length==1)try{PlayerExport.write(r,Path.of("/tmp/bh-players.json"));}catch(Exception e){System.err.println("Player feed unavailable; keeping previous: "+e.getMessage());}
 }
}
