package es.obradoiro.widget;
import java.util.*;
final class Teams {
 static final String DEFAULT="mob",LEAGUE="league";
 static final class Team{
  final String code,name,shortName,accent;
  Team(String c,String n,String s,String a){code=c;name=n;shortName=s;accent=a;}
 }
 static final Team[] ALL={
  new Team("mob","Monbus Obradoiro","Obradoiro","#67354A"),
  new Team("jov","Asisa Joventut","Joventut","#235443"),
  new Team("bar","Barça","Barça","#274778"),
  new Team("caz","Casademont Zaragoza","Zaragoza","#702D3A"),
  new Team("gir","FIATC Girona","Girona","#702F3D"),
  new Team("ile","iLERNA Lleida","Lleida","#614052"),
  new Team("ku","Kids&Us Manresa","Manresa","#702F3D"),
  new Team("bkn","Kosner Baskonia","Baskonia","#374B7B"),
  new Team("llt","La Laguna Tenerife","Tenerife","#645321"),
  new Team("cor","Leyma Coruña","Coruña","#74462A"),
  new Team("mba","MoraBanc Andorra","Andorra","#3C5275"),
  new Team("rmb","Real Madrid","Real Madrid","#55596A"),
  new Team("bur","Recoletas Salud San Pablo Burgos","Burgos","#315775"),
  new Team("bre","Río Breogán","Breogán","#315B75"),
  new Team("sbb","Surne Bilbao Basket","Bilbao Basket","#444D59"),
  new Team("ucm","UCAM Murcia","UCAM Murcia","#713C40"),
  new Team("uni","Unicaja","Unicaja","#24614B"),
  new Team("vbc","Valencia Basket","Valencia","#75432C")
 };
 static Team get(String code){if(LEAGUE.equals(code))return new Team(LEAGUE,"Liga Endesa","Liga Endesa","#315775");for(Team t:ALL)if(t.code.equals(code))return t;return ALL[0];}
 static boolean valid(String code){for(Team t:ALL)if(t.code.equals(code))return true;return false;}
 static String matchName(String code){return get(code).name;}
 static String abbr(String code){return LEAGUE.equals(code)?"ACB":code.equals("ku")?"K&U":code.equals("mob")?"OBRA":code.toUpperCase(Locale.ROOT);}
}
