package es.obradoiro.ligauwidget;
import java.util.*;
/** Track observed transitions without mistaking older finalized fixtures for recent results. */
final class RecentFinals {
 static final long WINDOW=30*60*1000L;
 static String[] split(String row){return row.split("\\|",-1);}
 static String[] rows(String raw){return raw==null||raw.isEmpty()?new String[0]:raw.split("\n",-1);}
 static String pair(String[] a){return a.length>=2?Data.code(a[0])+":"+Data.code(a[1]):"";}
 static String key(String[] a){return a.length>10&&!a[10].isEmpty()?"id:"+a[10]:pair(a);}
 static long stamp(String[] a){try{return a.length>11?Long.parseLong(a[11]):0;}catch(Exception e){return 0;}}
 static String finalRow(String[] a,long at){
  String[] b=Arrays.copyOf(a,Math.max(14,a.length));for(int i=0;i<b.length;i++)if(b[i]==null)b[i]="";
  b[3]="FINAL";b[4]="";b[5]="";b[6]="0";b[7]="";b[8]="-1";b[9]="-1";b[11]=String.valueOf(at);
  return String.join("|",b);
 }
 static String[] visible(String[] rows,long now){
  List<String> out=new ArrayList<>();
  for(String r:rows){String[] a=split(r);long at=stamp(a);if(a.length>=12&&a[3].equals("FINAL")&&at>0&&now>=at&&now-at<WINDOW)out.add(r);}
  out.sort((a,b)->Long.compare(stamp(split(b)),stamp(split(a))));return out.toArray(new String[0]);
 }
 static long nextExpiry(String[] rows,long now){long earliest=Long.MAX_VALUE;for(String r:visible(rows,now))earliest=Math.min(earliest,stamp(split(r))+WINDOW);return earliest;}
 static String[] merge(String[] previous,long previousAt,String[] old,String[] confirmed,String[] active,long now){
  LinkedHashMap<String,String> retained=new LinkedHashMap<>();
  Set<String> wasLive=new HashSet<>(),oldPairs=new HashSet<>(),stillLive=new HashSet<>();
  if(previousAt>0&&now>=previousAt&&now-previousAt<=WINDOW+60000){
   for(String r:previous){String[] a=split(r);if(a.length>=4&&!a[3].equals("FINAL")){wasLive.add(key(a));if(a.length<11||a[10].isEmpty())oldPairs.add(pair(a));}}
  }
  for(String r:active){String[] a=split(r);stillLive.add(key(a));}
  for(String r:visible(old,now)){String[] a=split(r);if(!stillLive.contains(key(a)))retained.put(key(a),r);}
  for(String r:confirmed){
   String[] a=split(r);if(a.length<4||!a[3].equals("FINAL"))continue;
   String k=key(a);if(stillLive.contains(k))continue;
   String existing=retained.get(k);
   long at=existing==null?stamp(a):stamp(split(existing));
   if(at<=0&&(wasLive.contains(k)||oldPairs.contains(pair(a))))at=now;
   if(at>0&&now>=at&&now-at<WINDOW)retained.put(k,finalRow(a,at));
  }
  return visible(retained.values().toArray(new String[0]),now);
 }
}
