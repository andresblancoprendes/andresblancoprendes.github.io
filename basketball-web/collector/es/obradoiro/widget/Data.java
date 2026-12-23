package es.obradoiro.widget;
import org.jsoup.Jsoup;
import org.jsoup.nodes.*;
import org.jsoup.select.Elements;
import java.util.*;
import java.util.regex.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
public class Data {
 static final String MATCHES="https://acb.com/es/liga/equipos/monbus-obradoiro-57/partidos?categoria=points&filtro=temporada";
 static final String LIVE="https://acb.com/es/liga/partidos";
 static final String TABLE="https://acb.com/es/liga/clasificacion";
 static final String[] DEFAULT={"Obradoiro 91–79 Leyma Coruña","Victoria · J13 · 20/12/2026","Obradoiro – UCAM Murcia","J14 · dom 27/12 · 19:00 · Local","8|Casademont Zaragoza|7–5|caz|yellow|Copa","10|Unicaja|6–7|uni|green","11|Río Breogán|6–7|bre|red","12|Monbus Obradoiro|6–7|mob|green","13|Kids&Us Manresa|5–8|ku|red","14|Asisa Joventut|4–9|jov|red","17|iLERNA Lleida|3–10|ile|green","18|MoraBanc Andorra|1–12|mba|red"};
 static final ZoneId MADRID=ZoneId.of("Europe/Madrid");
 static final Locale ES=new Locale("es","ES");
 static String get(String url) throws Exception {return Jsoup.connect(url).userAgent("Mozilla/5.0 (Android) ACBWidget/2.5").timeout(15000).maxBodySize(5000000).execute().body();}
 static String name(String s){return s.contains("Obradoiro")?"Monbus Obradoiro":s;}
 static ZonedDateTime date(String s){ try{return Instant.parse(s).atZone(MADRID);}catch(Exception e){try{return java.time.OffsetDateTime.parse(s).atZoneSameInstant(MADRID);}catch(Exception ignored){return null;}} }
 static String fmt(ZonedDateTime d,String pattern){return d==null?"Por confirmar":d.format(DateTimeFormatter.ofPattern(pattern,ES));}
 static String[] matches(String html) throws Exception{
  Elements rows=Jsoup.parse(html).select("tr:has([class*=partidosTable__matchCell])");
  rows.removeIf(r -> r.select("[class*=__longFormatTeamName]").size()!=2 || !r.text().contains("Obradoiro"));
  Matcher m=Pattern.compile("\"dateString\"\\s*:\\s*\"([^\"]*)\"").matcher(html.replace("\\\"","\""));
  List<String> dates=new ArrayList<>(); while(m.find()) dates.add(m.group(1));
  if(rows.size()<10||rows.size()!=dates.size())throw new Exception("Calendario no reconocido "+rows.size()+" / "+dates.size());
  String last=null,ld=null,next=null,nd=null; ZonedDateTime ldtime=null,ndtime=null; boolean pending=false;
  for(int i=0;i<rows.size();i++){
   Element row=rows.get(i); Elements teams=row.select("[class*=__longFormatTeamName]"), scores=row.select("[class*=partidosTable__score]");
   if(teams.size()!=2||scores.size()!=2)continue;
   String a=teams.get(0).text(), b=teams.get(1).text(), sa=scores.get(0).text().trim(), sb=scores.get(1).text().trim();
   if(!a.contains("Obradoiro")&&!b.contains("Obradoiro"))continue;
   boolean home=a.contains("Obradoiro");
   String jornada=row.select("[class*=__jornadaCell]").text().trim(); ZonedDateTime d=date(dates.get(i));
   if(sa.matches("[0-9]+")&&sb.matches("[0-9]+")&&row.select("[class*=__scoreWinning]").size()>0){
    if(d==null) continue;
    if(ldtime==null||d.isAfter(ldtime)){
     ldtime=d; int pa=Integer.parseInt(sa),pb=Integer.parseInt(sb);
     last=name(a)+" "+sa+"–"+sb+" "+name(b);
     ld=((home?pa>pb:pb>pa)?"Victoria":"Derrota")+" · J"+jornada+" · "+fmt(d,"dd/MM/yyyy");
    }
   } else if(d!=null && d.isAfter(ZonedDateTime.now(MADRID)) && (ldtime==null||d.isAfter(ldtime)) && (ndtime==null||d.isBefore(ndtime))){
    ndtime=d; next=name(a)+" – "+name(b); nd="J"+jornada+" · "+fmt(d,"EEE dd/MM · HH:mm")+" · "+(home?"Local":"Fuera");
   } else if(d==null){pending=true;}
  }
  if(last==null)throw new Exception("Sin resultados");
  if(next==null){next=pending?"Partido por confirmar":"Sin partido programado";nd="Consulta el calendario ACB";}
  return new String[]{last,ld,next,nd};
 }
 static String code(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
 static final String DEFAULT_POSITIONS="rmb=1,vbc=2,bkn=3,llt=4,bar=5,sbb=6,gir=7,caz=8,ucm=9,uni=10,bre=11,mob=12,ku=13,jov=14,cor=15,bur=16,ile=17,mba=18";
 static final class Standings {
  final String[] rows;final String positions;final Map<String,String[]> tables,matches; final Map<String,String> streaks,rivals,states,history,statistics,calendar; final String[] full;
  Standings(String[] r,String p,Map<String,String[]> t,Map<String,String[]> m,Map<String,String> st,Map<String,String> rv,Map<String,String> gs,Map<String,String> hist,Map<String,String> stats,Map<String,String> cal,String[] f){calendar=cal;statistics=stats;rows=r;positions=p;tables=t;matches=m;streaks=st;rivals=rv;states=gs;history=hist;full=f;}
 }
 static String[] table(String html) throws Exception{return standings(html).rows;}
 static Standings standings(String html) throws Exception{
  Elements links=Jsoup.parse(html).select("[data-testid=standings-team-link]");
  TreeMap<Integer,String[]> all=new TreeMap<>(); int ob=-1,max=0,min=Integer.MAX_VALUE,host=-1;
  for(Element a:links){
   Element team=a.parent(),pos=team.previousElementSibling(),pj=team.nextElementSibling();
   if(pos==null||pj==null||pj.nextElementSibling()==null||pj.nextElementSibling().nextElementSibling()==null)continue;
   String rk=pos.text().trim(),name=a.select("[class*=__teamNameFull]").text(),id=code(a.select("[class*=__teamNameShort]").text()),w=pj.nextElementSibling().text().trim(),l=pj.nextElementSibling().nextElementSibling().text().trim();
   if(!rk.matches("[0-9]+")||name.isEmpty()||!w.matches("[0-9]+")||!l.matches("[0-9]+")||!pj.text().matches("[0-9]+"))continue;
   int rank=Integer.parseInt(rk), played=Integer.parseInt(pj.text());
   Element streak=team.nextElementSibling();
   while(streak!=null&&!streak.className().contains("standingsTableRow__streak"))streak=streak.nextElementSibling();
   String color="gray";
   if(streak!=null){Element recent=streak.select("[class*=matchResultIndicator--]").last();if(recent!=null)color=recent.className().contains("--win")?"green":recent.className().contains("--loss")?"red":"gray";}
   all.put(rank,new String[]{rk,name,w+"–"+l,id,color,""+played});max=Math.max(max,played);min=Math.min(min,played);if(name.contains("Obradoiro"))ob=rank;if(id.equals("vbc")||name.contains("Valencia Basket"))host=rank;
  }
  if(all.size()<16||ob<0)throw new Exception("Clasificación no reconocida");
  boolean copa=min<17;int cutoff=copa&&host>8?7:8;
  Map<String,StandingsExtras.Extra> extras=StandingsExtras.read(html);
  Map<String,String[]> tables=new HashMap<>(),matches=new HashMap<>();
  List<String> positions=new ArrayList<>(),full=new ArrayList<>();Map<String,String> streaks=new HashMap<>(),rivals=new HashMap<>(),states=new HashMap<>(),history=new HashMap<>(),statistics=new HashMap<>(),calendar=new HashMap<>();
  Map<String,String> urls=Links.matchLinks(html);
  for(Map.Entry<Integer,String[]> e:all.entrySet()){
   String[] r=e.getValue();positions.add(r[3]+"="+e.getKey());
   if(Integer.parseInt(r[5])<max)r[4]="yellow";
   StandingsExtras.Extra extra=extras.get(r[3]);
   if(extra!=null){if(extra.matches!=null)matches.put(r[3],extra.matches);streaks.put(r[3],extra.streak);rivals.put(r[3],extra.rival);states.putAll(extra.states);history.putAll(extra.history);calendar.putAll(extra.calendar);statistics.put(r[3],Links.stats(extra.lastId,extra.lastHome,extra.lastAway,urls));}
   full.add(String.join("|",Arrays.copyOf(r,5))+"|"+(e.getKey()==cutoff?(copa?"Copa":"Playoff"):"")+"|"+(extra==null?"":extra.trend)+"|"+(extra==null?"":extra.next));
  }
  for(Map.Entry<Integer,String[]> target:all.entrySet()){
   int rank=target.getKey();boolean outside=rank>cutoff;
   TreeSet<Integer> keep=new TreeSet<>();
   keep.add(outside&&all.containsKey(cutoff)?cutoff:all.firstKey());
   keep.add(all.lastKey());keep.add(all.lowerKey(all.lastKey()));
   for(int i=rank-2;i<=rank+2;i++)if(all.containsKey(i))keep.add(i);
   List<String> out=new ArrayList<>();
   for(int i:keep){
    String[] r=all.get(i);StandingsExtras.Extra extra=extras.get(r[3]);
    out.add(String.join("|",Arrays.copyOf(r,5))+"|"+(outside&&i==cutoff?(copa?"Copa":"Playoff"):"")+"|"+(extra==null?"":extra.trend)+"|"+(extra==null?"":extra.next));
   }
   tables.put(target.getValue()[3],out.toArray(new String[0]));
  }
  return new Standings(tables.get(Teams.DEFAULT),String.join(",",positions),tables,matches,streaks,rivals,states,history,statistics,calendar,full.toArray(new String[0]));
 }
 static class LiveGame{
  String home,away,score,period,url,action="",hot="",possession="",partials="";long observedEnd=0;int run=0,quarter=0,remaining=-1,homeFouls=-1,awayFouls=-1; LiveGame(String h,String a,String s,String p,String u){home=h;away=a;score=s;period=normalizePeriod(p);url=u;}
  String row(){return home+"|"+away+"|"+score+"|"+period+"|"+action+"|"+hot+"|"+run+"|"+possession+"|"+homeFouls+"|"+awayFouls+"|"+matchId(url)+"|"+observedEnd+"|"+url+"|"+partials;}
 }
 static String normalizePeriod(String period){
  if(period.equalsIgnoreCase("Descanso"))return "Fin 2C";
  return period.replaceFirst("^m([0-9]+)","$1'");
 }
 static String quarterName(int q){return q<=4?q+"C":"PR"+(q-4);}
 static String minuteLabel(int q,int remaining){
  int duration=q<=4?10:5;if(q<1||remaining<0||remaining>duration*60)return "";
  if(remaining==0)return "Fin "+quarterName(q);
  if(remaining<60)return remaining+"″ · "+quarterName(q);
  int base=q<=4?(q-1)*10:40+(q-5)*5;
  int minute=base+Math.max(1,(duration*60-remaining+59)/60);return minute+"' · "+quarterName(q);
 }
 static String matchId(String url){Matcher m=Pattern.compile("-(\\d+)/(?:previa|resumen|cronica|estadisticas|jugadas)(?:[?#].*)?$").matcher(url);return m.find()?m.group(1):"";}
 static List<LiveGame> live(String html)throws Exception{return gamesByStatus(html,false);}
 static List<LiveGame> gamesByStatus(String html,boolean finished)throws Exception{
  Elements rows=Jsoup.parse(html).select("[class*=matchCard__teamsRow]");
  List<LiveGame> out=new ArrayList<>(); int valid=0;
  for(Element r:rows){
   Element st=r.selectFirst("p[class*=matchStatusText]");Elements teams=r.select("[class*=teamName__abbreviatedName]"),scores=r.select("p[class*=matchScore]");
   if(teams.size()!=2)continue;valid++; if(st==null||scores.size()!=2)continue;
   String cl=st.className().toLowerCase(Locale.ROOT),period=st.text();
   boolean finalStatus=cl.contains("--finalized")||period.equalsIgnoreCase("Final");
   if(finished){if(!finalStatus)continue;period="FINAL";}
   else if(finalStatus||(!cl.contains("--started")&&!cl.contains("halftime")&&!cl.contains("half-time")&&!period.equalsIgnoreCase("Descanso")&&!period.matches("(?i)fin(?:al)?[ ]*[1-4]C")))continue;
   String sa=scores.get(0).text(),sb=scores.get(1).text();if(!sa.matches("[0-9]+")||!sb.matches("[0-9]+"))continue;
   Element link=r.parent().selectFirst("a[href*=live.acb.com/partidos/]");String url=link==null?"":link.attr("href");
   out.add(new LiveGame(teams.get(0).text(),teams.get(1).text(),sa+"–"+sb,period,url));
  }
  if(valid<2)throw new Exception("Marcadores no disponibles");
  return out;
 }
 static String field(String header,String key){Matcher m=Pattern.compile("\""+key+"\"\\s*:\\s*(?:\"([^\"]*)\"|([^,}]+))").matcher(header);return m.find()?(m.group(1)!=null?m.group(1):m.group(2).trim()):"";}
 static void detail(LiveGame game,String html){
  String s=html.replace("\\\"","\"");int start=s.indexOf("\"initialMatchHeader\":{");if(start<0)return;
  String h=s.substring(start,Math.min(s.length(),start+3000));int end=h.indexOf("\"teams\"");if(end>0)h=h.substring(0,end);
  String status=field(h,"status"),q=field(h,"currentQuarter"),clock=field(h,"timeLeft"),sa=field(h,"currentHomeScore"),sb=field(h,"currentAwayScore");
  if(status.equals("FINALIZED")){
   if(sa.matches("[0-9]+")&&sb.matches("[0-9]+")){
    game.score=sa+"–"+sb;game.period="FINAL";game.observedEnd=System.currentTimeMillis();
   }return;
  }
  if(!status.equals("STARTED")&&!status.equals("IN_PROGRESS")&&!status.equals("LIVE"))return;
  if(sa.matches("[0-9]+")&&sb.matches("[0-9]+")){String[] old=game.score.split("–");if(old.length==2&&(Integer.parseInt(sa)<Integer.parseInt(old[0])||Integer.parseInt(sb)<Integer.parseInt(old[1])))return;game.score=sa+"–"+sb;}
  game.homeFouls=number(field(h,"currentHomeBonus"));game.awayFouls=number(field(h,"currentAwayBonus"));
  if(field(h,"isOnHalfTime").equals("true")){game.period="Fin 2C";game.quarter=2;game.remaining=0;return;}
  if(!q.matches("[1-9][0-9]*")||!clock.matches("[0-9]{1,2}:[0-5][0-9](?:[.,][0-9]+)?"))return;
  int qt=Integer.parseInt(q), duration=qt<=4?10:5, remaining=Integer.parseInt(clock.split(":")[0])*60+Integer.parseInt(clock.split(":")[1].split("[.,]")[0]);
  if(remaining==0&&clock.matches(".*[.,][0-9]*[1-9][0-9]*"))remaining=1;
  if(remaining>duration*60)return;
  game.quarter=qt;game.remaining=remaining;game.period=minuteLabel(qt,remaining);
 }
 static String compactAction(String label,String player,String team){
  if(label.isEmpty())return "";
  if(player==null||player.isEmpty()||player.equals("null")){return label.equals("Tiempo muerto")?label+" · "+team:label;}
  String join=label.equals("Entra")||label.equals("Sale")?" ":" de ";
  String[] words=(label+join+player).trim().split("\\s+");if(words.length<=6)return String.join(" ",words);
  String[] pn=player.trim().split("\\s+");return label+join+pn[pn.length-1];
 }
 static final class Play{
  final long order;final int type,quarter,minute,second,home,away;final boolean local;final String player;
  Play(long o,int t,int q,int m,int s,int h,int a,boolean l,String p){order=o;type=t;quarter=q;minute=m;second=s;home=h;away=a;local=l;player=p;}
  String score(){return home+"–"+away;}
 }
 static int number(String s){try{return Integer.parseInt(s);}catch(Exception e){return -1;}}
 static List<Play> parsePlays(String html){
  String s=html.replace("\\\"","\"");
  int start=s.indexOf("\"plays\":[{\"order\"");if(start<0)return Collections.emptyList();
  String plays=s.substring(start);
  Pattern pattern=Pattern.compile("\"order\"\\s*:\\s*(\\d+)\\s*,\\s*\"playType\"\\s*:\\s*(\\d+)[^{}]{0,800}?\"playerName\"\\s*:\\s*(?:\"([^\"]*)\"|null)");
  Matcher m=pattern.matcher(plays);TreeMap<Long,Play> byOrder=new TreeMap<>();
  while(m.find()){
   String event=m.group();long ord=Long.parseLong(m.group(1));int sh=number(field(event,"scoreHome")),sa=number(field(event,"scoreAway"));
   if(sh<0||sa<0)continue;
   Play p=new Play(ord,Integer.parseInt(m.group(2)),number(field(event,"quarter")),number(field(event,"minute")),number(field(event,"second")),sh,sa,field(event,"local").equals("true"),m.group(3));
   if(!byOrder.containsKey(ord))byOrder.put(ord,p);
  }
  return new ArrayList<>(byOrder.values());
 }
 // Count only consecutive points evidenced by cumulative score changes. Never infer a streak from a lead.
 static void scoringRun(LiveGame game,List<Play> plays){
  game.hot="";game.run=0;if(plays.size()<2)return;
  Play latest=plays.get(plays.size()-1);if(!latest.score().equals(game.score))return;
  String side="";int points=0;
  for(int i=plays.size()-1;i>0;i--){
   Play n=plays.get(i),p=plays.get(i-1);int h=n.home-p.home,a=n.away-p.away;
   if(h==0&&a==0)continue;if(h<0||a<0||(h>0&&a>0))break;
   String who=h>0?"H":"A";if(!side.isEmpty()&&!side.equals(who))break;
   side=who;points+=Math.max(h,a);
  }
  if(points>=6){game.hot=side;game.run=points;}
 }
 static void lastPlay(LiveGame game,String html){
  List<Play> plays=parsePlays(html);if(plays.isEmpty())return;
  Play p=plays.get(plays.size()-1);
  game.action=lastScoringAction(plays,game.score);
  game.partials=quarterPartials(plays,game.score);
  if(game.period.equals("FINAL")){game.possession="";game.hot="";game.run=0;return;}
  game.possession=estimatedPossession(game,plays);
  // The play-by-play may announce the end before the header changes to the next quarter.
  if(p.type==116&&p.quarter>0&&p.score().equals(game.score)&&(game.quarter<=p.quarter||(game.quarter==p.quarter+1&&game.remaining==(game.quarter<=4?600:300))))game.period="Fin "+quarterName(p.quarter);
  scoringRun(game,plays);
 }
 static String quarterPartials(List<Play> plays,String score){
  if(plays.isEmpty())return "";
  Play last=plays.get(plays.size()-1);if(last.quarter<1||last.quarter>12||!last.score().equals(score))return "";
  Map<Integer,Play> ends=new HashMap<>();
  for(Play p:plays)if(p.type==116&&p.quarter>0)ends.put(p.quarter,p);
  int h=0,a=0;List<String> out=new ArrayList<>();
  for(int q=1;q<=last.quarter;q++){
   Play p=q==last.quarter?last:ends.get(q);
   if(p==null||p.home<h||p.away<a)return "";
   out.add(quarterName(q)+" "+(p.home-h)+"–"+(p.away-a));h=p.home;a=p.away;
  }
  return String.join(" · ",out);
 }
 static String lastScoringAction(List<Play> plays,String score){
  String[] target=score.split("–");int sh=target.length==2?number(target[0]):-1,sa=target.length==2?number(target[1]):-1;
  for(int i=plays.size()-1;i>=0;i--){
   Play shot=plays.get(i);if(shot.type!=92&&!fieldGoal(shot.type))continue;
   if(sh>=0&&sa>=0&&(shot.home>sh||shot.away>sa))continue;
   int pts=shot.type==92?1:(shot.type==94||shot.type==131?3:2);
   if(i>0){Play before=plays.get(i-1);int dh=shot.home-before.home,da=shot.away-before.away;
    if((shot.local?dh:da)!=pts||(shot.local?da:dh)!=0)continue;
   }else if((shot.local?shot.home:shot.away)<pts)continue;
   String label=pts==1?"Tiro libre":pts==3?"Triple":"Canasta";
   return compactAction(label,shot.player,"").replace("|"," ").replace("\n"," ");
  }return "";
 }
 static boolean fieldGoal(int type){return type==93||type==94||type==100||type==130||type==131;}
 static String estimatedPossession(LiveGame game,List<Play> plays){
  if(plays.isEmpty()||game.period.startsWith("Fin")||game.period.equals("Desc.")||!plays.get(plays.size()-1).score().equals(game.score))return "";
  for(int i=plays.size()-1;i>=0;i--){
   Play p=plays.get(i);if(game.quarter>0&&p.quarter!=game.quarter)return "";
   if(p.type==107||p.type==108||p.type==119||p.type==112||p.type==115)continue;
   if(fieldGoal(p.type)||p.type==106||p.type==109)return p.local?"A":"H";
   if(p.type==101||p.type==103||p.type==104||p.type==178)return p.local?"H":"A";
   return ""; // Fouls, free throws, missed shots, stoppages: not enough evidence.
  }return "";
 }
 static String playsUrl(String url){return url.replaceFirst("/(resumen|previa|cronica|estadisticas|jugadas)(?:[?#].*)?$","/jugadas");}
 static final class PendingGame {
  final String id,home,away,start;
  PendingGame(String i,String h,String a,String s){id=i;home=h;away=a;start=s;}
  String row(){return id+"|"+home+"|"+away+"|"+start;}
 }
 static final class RoundSnapshot{
  final String[] live,pending,finals;final String round;
  RoundSnapshot(String[] l,String[] p,String[] f,String r){live=l;pending=p;finals=f;round=r;}
 }
 static String roundLabel(String html){
  Element title=Jsoup.parse(html).selectFirst("[class*=contentHeader__title]");
  if(title!=null){Matcher m=Pattern.compile("(?i)Jornada[ ]+(\\d+)").matcher(title.text());if(m.find())return "J"+m.group(1);}
  return "";
 }
 static List<PendingGame> pending(String html)throws Exception{
  // Calendar cards belong to the same round currently selected by the official ACB page.
  String serialized=html.replace("\\\"","\"");
  Pattern metadata=Pattern.compile("\"id\"\\s*:\\s*(\\d+)\\s*,\\s*\"homeTeam\"\\s*:[^{}]{1,1200}?\"startDateTime\"\\s*:\\s*(?:\"([^\"]*)\"|null)\\s*,\\s*\"matchStatus\"\\s*:\\s*\"([^\"]+)\"");
  Matcher meta=metadata.matcher(serialized);Map<String,String[]> dates=new HashMap<>();
  while(meta.find()){dates.putIfAbsent(meta.group(1),new String[]{meta.group(2)==null?"":meta.group(2),meta.group(3)});}
  Elements cards=Jsoup.parse(html).select("[class*=matchCard__teamsRow]");
  List<PendingGame> out=new ArrayList<>();Set<String> seen=new HashSet<>();int valid=0;
  Pattern matchId=Pattern.compile("-(\\d+)/(?:previa|resumen|cronica|estadisticas|jugadas)(?:[?#].*)?$");
  for(Element card:cards){
   Elements teams=card.select("[class*=teamName__abbreviatedName]");if(teams.size()!=2)continue;valid++;
   Element link=card.parent().selectFirst("a[href*=live.acb.com/partidos/]");
   String home=teams.get(0).text(),away=teams.get(1).text(),id=home+"-"+away;
   if(link!=null){Matcher match=matchId.matcher(link.attr("href"));if(match.find())id=match.group(1);}
   String[] info=dates.get(id);
   boolean scheduled=card.selectFirst("[class*=matchScheduleInfo]")!=null;
   if(info!=null){
    if(!info[1].equals("NOT_STARTED")&&!info[1].equals("POSTPONED"))continue;
    if(!scheduled&&card.selectFirst("p[class*=matchStatusText]")!=null&&!info[1].equals("POSTPONED"))continue;
    String start=info[1].equals("POSTPONED")?"":info[0];
    if(seen.add(id))out.add(new PendingGame(id,home,away,start));
   }else if(scheduled&&seen.add(id)){
    // An unhydrated date/time placeholder is not an authoritative kickoff time.
    out.add(new PendingGame(id,home,away,""));
   }
  }
  if(valid<2)throw new Exception("Jornada no disponible");
  out.sort((a,b)->{
   ZonedDateTime da=date(a.start),db=date(b.start);
   if(da==null)return db==null?a.id.compareTo(b.id):1;
   if(db==null)return -1;return da.compareTo(db);
  });return out;
 }
 static String pendingTime(String start){ZonedDateTime d=date(start);return d==null?"Por confirmar":fmt(d,"HH:mm");}
 static String pendingDay(String start){ZonedDateTime d=date(start);return d==null||d.toLocalDate().equals(ZonedDateTime.now(MADRID).toLocalDate())?"":fmt(d,"EEE dd/MM");}
 static RoundSnapshot roundSnapshot(String html,boolean fetchDetails)throws Exception{
  List<PendingGame> games=pending(html);List<String> scheduled=new ArrayList<>();for(PendingGame game:games)scheduled.add(game.row());
  List<String> active=new ArrayList<>(),finals=new ArrayList<>();
  for(String row:liveRows(html,fetchDetails)){if(row.split("\\|",-1)[3].equals("FINAL"))finals.add(row);else active.add(row);}
  for(LiveGame g:gamesByStatus(html,true))finals.add(g.row());
  return new RoundSnapshot(active.toArray(new String[0]),scheduled.toArray(new String[0]),finals.toArray(new String[0]),roundLabel(html));
 }
 static String[] liveRows(String html,boolean fetchDetails)throws Exception{
  List<LiveGame> list=live(html);if(fetchDetails&&!list.isEmpty()){
   java.util.concurrent.ExecutorService p=java.util.concurrent.Executors.newFixedThreadPool(Math.min(9,list.size()));
   List<java.util.concurrent.Callable<Void>> tasks=new ArrayList<>();
   for(LiveGame g:list)tasks.add(()->{try{if(g.url.startsWith("https://live.acb.com/partidos/")){String htmlDetail=get(playsUrl(g.url));detail(g,htmlDetail);lastPlay(g,htmlDetail);}}catch(Exception ignored){}return null;});
   try{p.invokeAll(tasks,13,java.util.concurrent.TimeUnit.SECONDS);}finally{p.shutdownNow();}
  }
  List<String> out=new ArrayList<>();for(LiveGame g:list)out.add(g.row());return out.toArray(new String[0]);
 }
 public static void main(String[] args)throws Exception{
  String[] m=matches(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[0])),java.nio.charset.StandardCharsets.UTF_8));System.out.println(Arrays.toString(m));
  System.out.println(Arrays.toString(table(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[1])),java.nio.charset.StandardCharsets.UTF_8))));
  if(args.length>2){String h=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[2])),java.nio.charset.StandardCharsets.UTF_8);List<LiveGame> l=live(h);for(LiveGame g:l){if(args.length>3){String d=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(args[3])),java.nio.charset.StandardCharsets.UTF_8);detail(g,d);lastPlay(g,d);}System.out.println(g.row());}}
 }
}
