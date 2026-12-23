package es.obradoiro.ligauwidget;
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
  if(live.length==0)return new Result(new String[0],"Sin partidos en juego");
  List<String> result=new ArrayList<>();int counted=0;
  for(String group:new String[]{"A","B"}){
   Map<String,Entry> teams=new LinkedHashMap<>();
   for(String raw:full){String[] x=RecentFinals.split(raw);if(x.length>=9&&x[8].equals(group))try{Entry e=new Entry(x);teams.put(e.code,e);}catch(Exception ignored){}}
   for(String raw:live){String[] x=RecentFinals.split(raw);if(x.length<11)continue;Entry h=teams.get(Data.code(x[0])),a=teams.get(Data.code(x[1]));if(h==null||a==null)continue;String[] score=x[2].split("–");if(score.length!=2)continue;int hs=Data.number(score[0]),as=Data.number(score[1]);if(hs<0||as<0||hs==as)continue;if(hs>as){h.w++;a.l++;}else{a.w++;h.l++;}counted++;}
   List<Entry> ordered=new ArrayList<>(teams.values());ordered.sort((a,b)->{int cmp=Integer.compare(b.w,a.w);return cmp!=0?cmp:Integer.compare(a.rank,b.rank);});
   for(int i=0;i<ordered.size();i++){Entry e=ordered.get(i);e.lo=i+1;result.add(e.row()+"|"+group);}
  }
  return new Result(counted==0?new String[0]:result.toArray(new String[0]),"Estimación por grupo · orden oficial en empates");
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
