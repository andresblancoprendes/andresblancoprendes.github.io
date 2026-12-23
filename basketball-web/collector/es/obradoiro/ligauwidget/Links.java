package es.obradoiro.ligauwidget;
final class Links{
 static final String HOME="https://ligau.com/",TABLE=HOME+"clasificacion",MATCH=HOME+"partido/";
 static String round(int n){return HOME+"partidos";}
 static String team(String code){return Teams.valid(code)?HOME+"equipo/"+Teams.get(code).id+"?season=2026":Teams.LEAGUE.equals(code)?HOME:"";}
 static String game(String id,boolean pending){return HOME+(pending?"partido-previo/":"partido/")+id;}
}
