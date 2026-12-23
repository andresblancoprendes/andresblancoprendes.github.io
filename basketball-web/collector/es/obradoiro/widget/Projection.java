package es.obradoiro.widget;
import java.util.*;
/** Projects ACB regular-season results, using Art. 7 of the published 25/26 internal rules as the tie-break model. */
final class Projection {
 static final class Entry{
  String code,name;int rank,w,l,lo,hi,pf,pa,played;double quotient;boolean complete;
  Entry(String[] p){rank=Integer.parseInt(p[0]);name=p[1];code=p[3];String[] b=p[2].split("–");w=Integer.parseInt(b[0]);l=Integer.parseInt(b[1]);}
  String row(){return lo+"|"+code+"|"+w+"–"+l+"|"+rank;}
 }
 static final class Game{
  final String h,a; final int hs,as;
  Game(String[] g){h=g[0];a=g[1];hs=Integer.parseInt(g[2]);as=Integer.parseInt(g[3]);}
 }
 static void accumulate(Entry e,int f,int a){e.pf+=f;e.pa+=a;e.played++;if(a>0)e.quotient+=(double)f/a;}
 static int cmp(Entry a,Entry b){int c=Long.compare((long)b.w*(a.w+a.l),(long)a.w*(b.w+b.l));if(c==0&&a.w==b.w)c=Integer.compare(a.w+a.l,b.w+b.l);return c;}
 static final class Result{String[] rows;String note;Result(String[] r,String n){rows=r;note=n;}}
 static Result build(String[] full,Map<String,String> states,String[] live,String[] finals){return build(full,states,Collections.emptyMap(),live,finals);}
 static Result build(String[] full,Map<String,String> states,Map<String,String> history,String[] live,String[] finals){
  Map<String,Entry> teams=new HashMap<>();for(String r:full){try{Entry x=new Entry(r.split("\\|",-1));teams.put(x.code,x);}catch(Exception ignored){}}
  if(teams.size()<16||live.length==0)return new Result(new String[0],"Sin partidos en juego");
  List<Game> played=new ArrayList<>();for(String raw:history.values())try{Game g=new Game(raw.split("\\|",-1));Entry h=teams.get(g.h),a=teams.get(g.a);if(h!=null&&a!=null){accumulate(h,g.hs,g.as);accumulate(a,g.as,g.hs);played.add(g);}}catch(Exception ignored){}
  for(Entry e:teams.values())e.complete=e.played==e.w+e.l;
  int counted=0,unresolved=0;Set<String> seen=new HashSet<>();
  List<String> games=new ArrayList<>(Arrays.asList(live));games.addAll(Arrays.asList(finals));
  for(String row:games){
   String[] g=RecentFinals.split(row);if(g.length<11)continue;String id=g[10],state=states.get(id);
   if("FINALIZED".equals(state))continue;
   if(id.isEmpty()||state==null){unresolved++;continue;}
   if(!seen.add(id))continue;
   Entry h=teams.get(Data.code(g[0])),a=teams.get(Data.code(g[1]));String[] score=g[2].split("–");
   if(h==null||a==null||score.length!=2){unresolved++;continue;}
   int hs=Data.number(score[0]),as=Data.number(score[1]);if(hs<0||as<0||hs==as){unresolved++;continue;}
   if(hs>as){h.w++;a.l++;}else{a.w++;h.l++;}
   accumulate(h,hs,as);accumulate(a,as,hs);played.add(new Game(new String[]{h.code,a.code,""+hs,""+as}));counted++;
  }
  if(counted==0)return new Result(new String[0],"Sin marcador proyectable");
  List<Entry> sorted=new ArrayList<>(teams.values());sorted.sort((a,b)->{int c=cmp(a,b);return c!=0?c:Integer.compare(a.rank,b.rank);});
  List<Entry> ordered=new ArrayList<>();boolean[] fallback={false};
  for(int i=0;i<sorted.size();){
   int j=i+1;while(j<sorted.size()&&cmp(sorted.get(i),sorted.get(j))==0)j++;
   ordered.addAll(resolve(new ArrayList<>(sorted.subList(i,j)),played,fallback));i=j;
  }
  List<String> out=new ArrayList<>();for(int i=0;i<ordered.size();i++){Entry e=ordered.get(i);e.lo=e.hi=i+1;out.add(e.row());}
  return new Result(out.toArray(new String[0]),"Desempates ACB"+(unresolved>0?" · "+unresolved+" sin resolver":"")+(fallback[0]?" · orden oficial en empate residual":""));
 }
 static boolean directComplete(List<Entry> g,List<Game> games){
  for(int i=0;i<g.size();i++)for(int j=i+1;j<g.size();j++){boolean home=false,away=false;String x=g.get(i).code,y=g.get(j).code;for(Game m:games){if(m.h.equals(x)&&m.a.equals(y))home=true;if(m.h.equals(y)&&m.a.equals(x))away=true;}if(!home||!away)return false;}return true;
 }
 static long metric(Entry e,int type,Set<String> group,List<Game> games){
  if(type==3)return e.pf-e.pa;if(type==4)return e.pf;if(type==5)return Math.round(e.quotient*1000);
  long v=0;for(Game m:games){int f,a;if(m.h.equals(e.code)&&group.contains(m.a)){f=m.hs;a=m.as;}else if(m.a.equals(e.code)&&group.contains(m.h)){f=m.as;a=m.hs;}else continue;
   if(type==0)v+=f>a?1:0;else if(type==1)v+=f-a;else v+=f;
  }return v;
 }
 static List<Entry> resolve(List<Entry> group,List<Game> games,boolean[] fallback){
  if(group.size()<2)return group;
  for(Entry e:group)if(!e.complete){fallback[0]=true;group.sort(Comparator.comparingInt(x->x.rank));return group;}
  boolean direct=directComplete(group,games);int[] stages=direct?(group.size()==2?new int[]{0,1,3,4,5}:new int[]{0,1,2,3,4,5}):new int[]{3,4,5};
  return stage(group,games,fallback,stages,0,direct);
 }
 static List<Entry> stage(List<Entry> g,List<Game> games,boolean[] fallback,int[] stages,int n,boolean direct){
  if(g.size()<2)return g;
  if(n>=stages.length){fallback[0]=true;g.sort(Comparator.comparingInt(x->x.rank));return g;}
  Set<String> codes=new HashSet<>();for(Entry e:g)codes.add(e.code);int type=stages[n];
  g.sort((a,b)->Long.compare(metric(b,type,codes,games),metric(a,type,codes,games)));
  if(metric(g.get(0),type,codes,games)==metric(g.get(g.size()-1),type,codes,games))return stage(g,games,fallback,stages,n+1,direct);
  List<Entry> out=new ArrayList<>();for(int i=0;i<g.size();){int j=i+1;while(j<g.size()&&metric(g.get(i),type,codes,games)==metric(g.get(j),type,codes,games))j++;List<Entry> sub=new ArrayList<>(g.subList(i,j));out.addAll(direct?resolve(sub,games,fallback):stage(sub,games,fallback,stages,n+1,false));i=j;}return out;
 }
 static String[] near(String[] all,String selected){int i=-1;for(int n=0;n<all.length;n++){String[] a=all[n].split("\\|",-1);if(a.length>1&&a[1].equals(selected))i=n;}return i<0?new String[0]:Arrays.copyOfRange(all,Math.max(0,i-2),Math.min(all.length,i+3));}
}
