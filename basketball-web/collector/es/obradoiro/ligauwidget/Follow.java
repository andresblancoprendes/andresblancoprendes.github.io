package es.obradoiro.ligauwidget;
import java.util.*;
final class Follow {
 static String[] parse(String raw){
  LinkedHashSet<String> out=new LinkedHashSet<>();for(String p:raw.split(",")){if(Teams.LEAGUE.equals(p)&&out.isEmpty())return new String[]{Teams.LEAGUE};if(Teams.valid(p))out.add(p);if(out.size()==3)break;}if(out.isEmpty())out.add(Teams.DEFAULT);return out.toArray(new String[0]);
 }
 static String[] table(String[] full,String[] teams,boolean leader,boolean cutoff,boolean relegation,boolean projection,int cut){
  if(full.length==0)return full;
  Set<Integer> indices=new TreeSet<>();boolean generic=teams.length==1&&Teams.LEAGUE.equals(teams[0]);
  if(generic)for(int i=0;i<Math.min(8,full.length);i++)indices.add(i);
  for(int i=0;i<full.length;i++){String[] row=RecentFinals.split(full[i]);int column=projection?1:3;if(row.length<=column)continue;if(Arrays.asList(teams).contains(row[column]))for(int j=Math.max(0,i-2);j<=Math.min(full.length-1,i+2);j++)indices.add(j);}
  if(leader)indices.add(0);if(cutoff&&cut>0&&cut<=full.length)indices.add(cut-1);if(relegation){indices.add(Math.max(0,full.length-2));indices.add(full.length-1);}
  List<String> out=new ArrayList<>();for(int i:indices)out.add(full[i]);return out.toArray(new String[0]);
 }
 static int cutoff(String[] full){for(String r:full){String[] x=RecentFinals.split(r);if(x.length>=6&&!x[5].isEmpty())try{return Integer.parseInt(x[0]);}catch(Exception ignored){}}return 8;}
}
