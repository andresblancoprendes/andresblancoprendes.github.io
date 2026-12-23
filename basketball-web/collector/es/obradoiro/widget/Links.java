package es.obradoiro.widget;
import java.util.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
/** Official routes from the ACB standings links and match identifiers. */
final class Links{
 static final String HOME="https://acb.com/",TABLE=HOME+"es/liga/clasificacion",CLUB=HOME+"es/liga/equipos/",MATCH="https://live.acb.com/partidos/";
 static final String[] CODES={"jov","bar","caz","gir","ile","ku","bkn","llt","cor","mob","mba","rmb","bur","bre","sbb","ucm","uni","vbc"};
 static final String[] PATHS={"asisa-joventut-8","barca-2","casademont-zaragoza-16","fiatc-girona-591","ilerna-lleida-658","kidsandus-manresa-10","kosner-baskonia-3","la-laguna-tenerife-28","leyma-coruna-657","monbus-obradoiro-57","morabanc-andorra-22","real-madrid-9","recoletas-salud-san-pablo-burgos-549","rio-breogan-25","surne-bilbao-4","ucam-murcia-12","unicaja-14","valencia-basket-13"};
 // Official round IDs from the 2026/27 Liga Endesa selector (J1–J34).
 static final String ROUNDS=HOME+"es/liga/partidos";
 static String round(int n){return n>=1&&n<=34?ROUNDS+"?jornada="+(6014+n):ROUNDS;}
 static String path(String code){for(int i=0;i<CODES.length;i++)if(CODES[i].equals(code))return PATHS[i];return "";}
 static String team(String code){if(Teams.LEAGUE.equals(code))return HOME;String p=path(code);return p.isEmpty()?"":CLUB+p;}
 static String slug(String code){return path(code).replaceFirst("-[0-9]+$","");}
 static String statistics(String link){return link!=null&&link.startsWith(MATCH)&&!Data.matchId(link).isEmpty()?link.replaceFirst("/(resumen|previa|cronica|estadisticas|jugadas)(?:[?#].*)?$","/estadisticas"):"";}
 static Map<String,String> matchLinks(String html){
  Map<String,String> m=new HashMap<>();for(Element a:Jsoup.parse(html).select("a[href*=live.acb.com/partidos/]")){String url=a.attr("href"),id=Data.matchId(url);if(!id.isEmpty()&&url.startsWith(MATCH))m.put(id,url);}return m;
 }
 static String stats(String id,String home,String away,Map<String,String> urls){
  String actual=statistics(urls.get(id));if(!actual.isEmpty())return actual;
  if(id==null||!id.matches("[0-9]+")||slug(home).isEmpty()||slug(away).isEmpty())return "";
  return MATCH+slug(home)+"-vs-"+slug(away)+"-"+id+"/estadisticas";
 }
}
