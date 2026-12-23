package es.obradoiro.ligauwidget;
import org.jsoup.Jsoup;
import org.json.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
public class Data {
 static final String DEFAULT_POSITIONS="", LIVE="https://ligau.com/partidos";
 static final ZoneId MADRID=ZoneId.of("Europe/Madrid");
 static final Locale ES=new Locale("es","ES");
 static final String API="https://ebthophzalnwztjbujaq.supabase.co/rest/v1/";
 // Public anonymous API key distributed in the official Liga U web client.
 static final String KEY="eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6ImVidGhvcGh6YWxud3p0amJ1amFxIiwicm9sZSI6ImFub24iLCJpYXQiOjE3NTM2MzQ5NjgsImV4cCI6MjA2OTIxMDk2OH0.i6Y9KjjA0tNdhnN0dd30sK_CY2NNPpFjl59quUXVQUw";
 static JSONArray query(String path)throws Exception{return new JSONArray(Jsoup.connect(API+path).header("apikey",KEY).header("Authorization","Bearer "+KEY).ignoreContentType(true).timeout(13000).maxBodySize(5000000).execute().body());}
 static String code(String s){return Teams.code(s);}
 static ZonedDateTime date(String s){try{return Instant.parse(s).atZone(MADRID);}catch(Exception e){try{return OffsetDateTime.parse(s).atZoneSameInstant(MADRID);}catch(Exception ignored){return null;}}}
 static String fmt(ZonedDateTime d,String p){return d==null?"Por confirmar":d.format(DateTimeFormatter.ofPattern(p,ES));}
 static int number(String s){try{return Integer.parseInt(s);}catch(Exception e){return -1;}}
 static String normalizePeriod(String s){return s;}
 static String playsUrl(String s){return s;}
 static String matchId(String s){return s.replaceFirst(".*(?:partido|partido-previo)/([0-9]+).*","$1");}
 static String quarterName(int q){return q<=4?q+"C":"PR"+(q-4);}
 static int round(String phase,int n){switch(phase){case "Primera fase":return n;case "Play-out":return 15;case "Segunda fase":return 15+n;case "Play-in":return 30;case "Cuartos de final":return 31;case "Semifinal":return 32;case "3º-4º puesto":return 33;case "Final":return 34;default:return 0;}}
 static String roundName(int n){return n<=14?"J"+n+" · 1ª fase":n==15?"Play-out":n<=29?"J"+(n-15)+" · 2ª fase":n==30?"Play-in":n==31?"Cuartos":n==32?"Semifinal":n==33?"3º–4º puesto":"Final";}
 static final class Fixture{
  final String id,h,a,phase,group,start,clock;final int rn,hs,as,q;final long time;final boolean end,active,post;
  Fixture(JSONObject j){id=j.optString("match_id");h=Teams.byId(j.optInt("team1_id")).code;a=Teams.byId(j.optInt("team2_id")).code;phase=j.optString("fase");rn=round(phase,j.optInt("jornada"));group=j.optString("group_name","").trim().replace("GRUPO ","").replace("Grupo ","");time=j.optLong("fecha",0)*1000L;start=time>0?Instant.ofEpochMilli(time).toString():"";hs=j.optInt("local_points",-1);as=j.optInt("visitor_points",-1);q=j.optInt("quarter",0);clock=j.optString("game_time","");end=clock.equalsIgnoreCase("FINAL")&&hs>=0&&as>=0;post=j.optBoolean("aplazado",false);active=!end&&!post&&hs>=0&&as>=0&&(j.optInt("status_code",-1)==2||q>0||hs+as>0)&&time>0&&System.currentTimeMillis()>=time&&System.currentTimeMillis()-time<4*3600000L;}
  boolean involves(String c){return h.equals(c)||a.equals(c);}
  String other(String c){return h.equals(c)?a:h;}
  boolean won(String c){return h.equals(c)?hs>as:as>hs;}
  String row(){return String.join("|",id,"J"+rn,Teams.abbr(h),Teams.abbr(a),post?"":start,end?"FINALIZED":active?"STARTED":post?"POSTPONED":"NOT_STARTED");}
  String live(){return live(true);} String live(boolean details){String period=end?"FINAL":(clock.matches("[0-9]{1,2}:[0-9]{2}")?(clock.startsWith("00:")?Integer.parseInt(clock.substring(3))+"″":clock)+" · "+quarterName(Math.max(1,q)):q>0?quarterName(q):"En juego");
   String partials="",action="",hot="";int run=0;
   if(active&&details)try{
    JSONArray ps=query("quarter_data_lf_endesa?select=*&match_id=eq."+id+"&order=quarter");List<String> parts=new ArrayList<>();for(int i=0;i<ps.length();i++){JSONObject p=ps.getJSONObject(i);if(!p.isNull("local_points")&&!p.isNull("visitor_points"))parts.add(quarterName(p.optInt("quarter"))+" "+p.optInt("local_points")+"–"+p.optInt("visitor_points"));}partials=String.join(" · ",parts);
    JSONArray plays=query("pbp_player_name_ligau_view?select=*&match_id=eq."+id+"&order=num.desc&limit=80");
    if(!clock.matches("[0-9]{1,2}:[0-9]{2}")&&q>0&&plays.length()>0){JSONObject latest=plays.getJSONObject(0);String observed=latest.optString("time","");if(latest.optInt("quarter",-1)==q&&observed.matches("[0-9]{1,2}:[0-9]{2}"))period=(observed.startsWith("00:")?Integer.parseInt(observed.substring(3))+"″":observed)+" · "+quarterName(q);}
    String lastSide="";int points=0;boolean first=true;int sh=hs,sa=as;
    for(int i=0;i<plays.length();i++){JSONObject p=plays.getJSONObject(i);if(p.optBoolean("deleted"))continue;int ph=p.optInt("scoreA",-1),pa=p.optInt("scoreB",-1);if(ph<0||pa<0)continue;
     if(first){if(ph!=hs||pa!=as)break;first=false;String t=p.optString("text","");if(!t.isEmpty())action=t.replace('|',' ').replace('\n',' ');continue;}
     int dh=sh-ph,da=sa-pa;if(dh<0||da<0||(dh>0&&da>0))break;if(dh+da>0){String side=dh>0?"H":"A";if(!lastSide.isEmpty()&&!lastSide.equals(side))break;lastSide=side;points+=dh+da;}sh=ph;sa=pa;
    }if(points>=6){hot=lastSide;run=points;}
   }catch(Exception ignored){}
   return String.join("|",Teams.abbr(h),Teams.abbr(a),hs+"–"+as,period,action,hot,""+run,"","-1","-1",id,"0",Links.game(id,false),partials);
  }
 }
 static final class Standings {
  final String[] full;final String positions;boolean second;final Map<String,String> groups=new HashMap<>();final Map<String,String> fixtureGroups=new HashMap<>();final Map<String,String[]> tables=new HashMap<>(),matches=new HashMap<>();
  final Map<String,String> streaks=new HashMap<>(),rivals=new HashMap<>(),states=new HashMap<>(),history=new HashMap<>(),statistics=new HashMap<>(),calendar=new LinkedHashMap<>();
  Standings(String[] f,String p){full=f;positions=p;}
 }
 static final class Snapshot{final Standings table;final String[] live,finals;Snapshot(Standings t,String[] l,String[] f){table=t;live=l;finals=f;}}
 static final class Entry{String c,group;int w,l,pf,pa;Entry(String c,String g){this.c=c;group=g;}void add(Fixture f){boolean home=f.h.equals(c);int a=home?f.hs:f.as,b=home?f.as:f.hs;pf+=a;pa+=b;if(a>b)w++;else l++;}}
 static int metric(Entry e,List<Fixture> fs,Set<String> tied,int type){int v=0;for(Fixture f:fs)if(f.involves(e.c)&&tied.contains(f.other(e.c))){int a=f.h.equals(e.c)?f.hs:f.as,b=f.h.equals(e.c)?f.as:f.hs;v+=type==0?(a>b?1:0):type==1?a-b:a;}return v;}
 static List<Entry> rank(List<Fixture> fs,Map<String,String> groups){
  List<Entry> result=new ArrayList<>();for(String g:new String[]{"A","B"}){List<Entry> entries=new ArrayList<>();for(Teams.Team t:Teams.ALL)if(g.equals(groups.get(t.code))){Entry e=new Entry(t.code,g);for(Fixture f:fs)if(f.involves(e.c))e.add(f);entries.add(e);}
   entries.sort((a,b)->Integer.compare(b.w,a.w));
   for(int i=0;i<entries.size();){int j=i+1;while(j<entries.size()&&entries.get(j).w==entries.get(i).w)j++;List<Entry> tied=entries.subList(i,j);Set<String> codes=new HashSet<>();for(Entry e:tied)codes.add(e.c);boolean direct=true;
    for(Entry a:tied)for(Entry b:tied)if(a!=b){boolean found=false;for(Fixture f:fs)if(f.h.equals(a.c)&&f.a.equals(b.c)){found=true;break;}if(!found)direct=false;}final boolean h2h=direct;
    tied.sort((a,b)->{int cmp=0;if(h2h)for(int k=0;k<3&&cmp==0;k++)cmp=Integer.compare(metric(b,fs,codes,k),metric(a,fs,codes,k));if(cmp==0)cmp=Integer.compare(b.pf-b.pa,a.pf-a.pa);if(cmp==0)cmp=Integer.compare(b.pf,a.pf);return cmp!=0?cmp:a.c.compareTo(b.c);});i=j;
   }result.addAll(entries);
  }return result;
 }
 static Snapshot fetch()throws Exception{return parse(query("all_matches_data_lf_endesa?select=*&season=eq.2026-27&order=fecha.asc"),true);}
 static Snapshot parse(JSONArray raw,boolean details)throws Exception{
  List<Fixture> all=new ArrayList<>();for(int i=0;i<raw.length();i++){JSONObject j=raw.getJSONObject(i);if(!"2026-27".equals(j.optString("season")))continue;Fixture f=new Fixture(j);if(f.rn>0&&Teams.valid(f.h)&&Teams.valid(f.a))all.add(f);}
  if(all.size()<6)throw new Exception("Calendario Liga U no disponible");all.sort(Comparator.comparingLong(f->f.time));
  boolean second=false;int playOut=0;for(Fixture f:all){if(f.phase.equals("Segunda fase")&&(f.end||f.active))second=true;if(f.rn==15&&f.end)playOut++;}second|=playOut>=2;
  String phase=second?"Segunda fase":"Primera fase";Map<String,String> groups=new HashMap<>();for(Teams.Team t:Teams.ALL)groups.put(t.code,t.group);
  if(second)groups=Competition.groupsAfter(all);else for(Fixture f:all)if(f.phase.equals(phase)&&(f.group.equals("A")||f.group.equals("B"))){groups.put(f.h,f.group);groups.put(f.a,f.group);}
  List<Fixture> done=new ArrayList<>();int max=0;for(Fixture f:all)if(f.phase.equals(phase)&&f.end){done.add(f);max=Math.max(max,f.rn);}
  List<Fixture> prev=new ArrayList<>();for(Fixture f:done)if(f.rn<max)prev.add(f);Map<String,Integer> previous=new HashMap<>();Map<String,Integer> count=new HashMap<>();for(Entry e:rank(prev,groups)){int n=count.getOrDefault(e.group,0)+1;count.put(e.group,n);previous.put(e.c,n);}
  List<String> rows=new ArrayList<>(),pos=new ArrayList<>();count.clear();
  Map<String,Fixture> lasts=new HashMap<>(),nexts=new HashMap<>();long now=System.currentTimeMillis();
  for(Teams.Team t:Teams.ALL)for(Fixture f:all)if(f.involves(t.code)){if(f.end)lasts.put(t.code,f);else if(!f.active&&!nexts.containsKey(t.code)&&(f.time>=now||f.time==0))nexts.put(t.code,f);}
  for(Entry e:rank(done,groups)){int n=count.getOrDefault(e.group,0)+1;count.put(e.group,n);Fixture last=lasts.get(e.c),next=nexts.get(e.c);String color=last==null||!last.phase.equals(phase)?"gray":last.won(e.c)?"green":"red";int old=previous.getOrDefault(e.c,n);String trend=max<=1?"":n<old?"up":n>old?"down":"";String nx=next==null?"":(next.h.equals(e.c)?"vs. ":"@ ")+Teams.abbr(next.other(e.c));rows.add(String.join("|",""+n,Teams.get(e.c).name,e.w+"–"+e.l,e.c,color,"",trend,nx,e.group));pos.add(e.c+"="+n+e.group);}
  Standings st=new Standings(rows.toArray(new String[0]),String.join(",",pos));st.second=second;st.groups.putAll(groups);
  for(Teams.Team t:Teams.ALL){Fixture last=lasts.get(t.code),next=nexts.get(t.code);String[] cards={"Sin resultado disponible","Liga U","Sin próximo partido confirmado","Consulta ligau.com"};
   if(last!=null){cards[0]=Teams.get(last.h).shortName+" "+last.hs+"–"+last.as+" "+Teams.get(last.a).shortName;cards[1]=(last.won(t.code)?"Victoria":"Derrota")+" · "+roundName(last.rn)+" · "+fmt(date(last.start),"dd/MM");st.statistics.put(t.code,Links.game(last.id,false));}
   if(next!=null){cards[2]=Teams.get(next.h).shortName+" – "+Teams.get(next.a).shortName;cards[3]=roundName(next.rn)+" · "+fmt(date(next.start),"EEE dd/MM · HH:mm")+" · "+(next.h.equals(t.code)?"Local":"Fuera");st.rivals.put(t.code,next.other(t.code));}
   st.matches.put(t.code,cards);StringBuilder form=new StringBuilder();for(Fixture f:all)if(f.end&&f.involves(t.code))form.append(f.won(t.code)?"V":"D");st.streaks.put(t.code,form.substring(Math.max(0,form.length()-5)));st.tables.put(t.code,st.full);
  }
  List<String> live=new ArrayList<>(),finals=new ArrayList<>();List<Fixture> active=new ArrayList<>();
  for(Fixture f:all){st.calendar.put(f.id,f.row());st.fixtureGroups.put(f.id, (f.rn<=14||f.rn>=16&&f.rn<=29)?(f.group.equals("A")||f.group.equals("B")?f.group:f.rn<=14?Teams.group(f.h):groups.getOrDefault(f.h,"")):"");st.states.put(f.id,f.end?"FINALIZED":f.active?"STARTED":"NOT_STARTED");if(f.end){st.history.put(f.id,String.join("|",f.h,f.a,""+f.hs,""+f.as));finals.add(f.live());}else if(f.active)active.add(f);}
  if(!active.isEmpty()){java.util.concurrent.ExecutorService pool=java.util.concurrent.Executors.newFixedThreadPool(Math.min(active.size(),6));try{List<java.util.concurrent.Callable<String>> tasks=new ArrayList<>();for(Fixture f:active)tasks.add(()->f.live(details));for(java.util.concurrent.Future<String> future:pool.invokeAll(tasks,28,java.util.concurrent.TimeUnit.SECONDS))try{live.add(future.get());}catch(Exception ignored){} }finally{pool.shutdownNow();}}
  return new Snapshot(st,live.toArray(new String[0]),finals.toArray(new String[0]));
 }
}
