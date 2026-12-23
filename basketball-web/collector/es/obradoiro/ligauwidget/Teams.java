package es.obradoiro.ligauwidget;
import java.util.*;
final class Teams {
 static final String DEFAULT="mob",LEAGUE="league";
 static final class Team{
 final String code,name,shortName,accent,abbr,group;final int id;
 Team(String c,String n,String s,String a,String ab,String g,int i){code=c;name=n;shortName=s;accent=a;abbr=ab;group=g;id=i;}
 }
 static final Team[] ALL={
new Team("mob","Obradoiro","Obradoiro","#374B7B","OBR","B",1009924),
new Team("ile","Amara Lleida","Lleida","#374B7B","AML","B",1009143),
new Team("bar","Barça Atlètic","Barça","#374B7B","BAR","A",1009145),
new Team("bur","Burgos Grupo De Santiago","Burgos","#374B7B","BGS","A",1009590),
new Team("gir","Bàsquet Girona","Girona","#374B7B","GIR","A",1009059),
new Team("caz","Casademont Zaragoza","Zaragoza","#374B7B","CAZ","A",1008629),
new Team("sbb","Euskaltax Bilbao Basket","Bilbao Basket","#374B7B","BB","B",1009080),
new Team("llt","Fundación CB Canarias","Canarias","#374B7B","CBC","A",1009916),
new Team("jov","Joventut Badalona","Joventut","#374B7B","CJB","B",1009175),
new Team("ku","Kids&Us Manresa","Manresa","#374B7B","K&U","B",1010500),
new Team("rmb","Real Madrid","Real Madrid","#374B7B","RMB","A",1009917),
new Team("ucm","UCAM Murcia CAR","UCAM Murcia","#374B7B","UCM","B",1009930),
new Team("uni","Unicaja Alhaurín De La Torre","Unicaja","#374B7B","UNI","B",1009135),
new Team("vbc","Valencia Basket","Valencia","#374B7B","VBC","A",1009833),
};
 static Team get(String code){for(Team t:ALL)if(t.code.equals(code))return t;return new Team(LEAGUE,"Liga U","Liga U","#315775","U22","",0);}
 static Team byId(int id){for(Team t:ALL)if(t.id==id)return t;return get("");}
 static boolean valid(String code){return !get(code).code.equals(LEAGUE);}
 static String matchName(String code){return get(code).name;}
 static String abbr(String code){return get(code).abbr;}
 static String group(String code){return get(code).group;}
 static String code(String raw){String s=raw.trim();for(Team t:ALL)if(t.code.equalsIgnoreCase(s)||t.abbr.equalsIgnoreCase(s)||t.name.equalsIgnoreCase(s))return t.code;return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");}
}
