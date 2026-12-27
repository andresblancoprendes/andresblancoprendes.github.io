package es.obradoiro.ligauwidget;
import org.json.*;import java.util.*;import java.nio.file.*;
/** Export only public roster and box-score records; no personal/contact data. */
final class PlayerExport{
 static void writeText(Path path,String content)throws Exception{Files.write(path,content.getBytes(java.nio.charset.StandardCharsets.UTF_8));}

 static JSONArray pages(String path)throws Exception{
  JSONArray out=new JSONArray();for(int offset=0;offset<20000;offset+=500){JSONArray page=Data.query(path+"&limit=500&offset="+offset);for(int i=0;i<page.length();i++)out.put(page.get(i));if(page.length()<500)return out;}throw new IllegalStateException("Incomplete player feed");
 }
 static void write(Data.Snapshot snapshot,Path path)throws Exception{
  JSONArray roster=pages("player_info_ligau22?select=player_id,name,first_name,last_name,id_equipo&season=eq.2026-27&order=player_id.asc"),players=new JSONArray();Set<String> ids=new HashSet<>();
  for(int i=0;i<roster.length();i++){JSONObject p=roster.getJSONObject(i);String id=p.optString("player_id"),name=p.optString("name");if(name.isEmpty()||name.equals("null"))name=p.optString("first_name")+" "+p.optString("last_name");String team=Teams.byId(p.optInt("id_equipo")).code;if(id.matches("[0-9]+")&&Teams.valid(team)&&ids.add(id))players.put(new JSONArray().put(id).put(name).put(team));}
  if(players.length()<20)throw new IllegalStateException("Roster incomplete");
  JSONArray raw=pages("all_players_boxscores_lf_endesa?select=id,match_id,min,minFormatted,pts,reb,assist,val,id_equipo&season=eq.2026-27&order=match_id.asc,id.asc"),stats=new JSONArray();
  Map<String,RoundCalendar.Fixture> games=RoundCalendar.parse(snapshot.table.calendar.values().toArray(new String[0])); Set<String> live=new HashSet<>(),seen=new HashSet<>(); for(String row:snapshot.live){String[] x=RecentFinals.split(row);if(x.length>10)live.add(x[10]);}
  for(int i=0;i<raw.length();i++){JSONObject p=raw.getJSONObject(i);String id=p.optString("id"),match=p.optString("match_id");RoundCalendar.Fixture g=games.get(match);if(!ids.contains(id)||g==null||(!g.finalised()&&!live.contains(match))||p.optInt("min",0)<=0||!seen.add(id+":"+match))continue;
   stats.put(new JSONArray().put(id).put(match).put(g.finalised()?"FINAL":"LIVE").put(p.optInt("pts")).put(p.optInt("reb")).put(p.optInt("assist")).put(p.optInt("val")).put(p.optString("minFormatted","")));
  }if(stats.length()==0)throw new IllegalStateException("No verified box scores");
  writeText(path,new JSONObject().put("updated",System.currentTimeMillis()).put("players",players).put("stats",stats).toString());
 }
}
