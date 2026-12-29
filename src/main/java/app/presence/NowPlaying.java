package app.presence;

import java.util.Locale;

final class NowPlaying {
    static String episode(String title,String sub){
        int[] ep=Policy.episode(sub);
        if(ep==null)return Policy.filmKey(title).equalsIgnoreCase(Policy.filmKey(sub))?"":sub;
        String tail=sub.replaceFirst("^\\D*\\d+\\D+\\d+[\\s:|•—–-]*","").trim();
        if(Policy.filmKey(title).equalsIgnoreCase(Policy.filmKey(tail)))tail="";
        return Policy.clean("Season "+ep[0]+" · Episode "+ep[1]+(tail.isEmpty()?"":" · "+tail));
    }
    static String movieTitle(String title,String year){
        if(!year.matches("(19|20)[0-9]{2}"))return title;
        String full=Policy.movieBase(title)+" ("+year+")";
        return Policy.clean(full).equals(full)?full:title;
    }
    static String movieDetail(boolean paused,String genres,long position){
        if(paused)return detail(true,"","",position);
        return genres.isEmpty()?"🎬 Watching a movie":genres;
    }
    static String detail(boolean paused,String title,String sub,long position){
        String line=episode(title,sub);
        if(!paused)return line.isEmpty()?"Playing on "+Policy.source():line;
        long s=Math.max(0,position/1000);
        String time=(s>=3600?s/3600+":":"")+String.format(Locale.ROOT,s>=3600?"%02d:%02d":"%d:%02d",s/60%60,s%60);
        return Policy.clean("⏸ Paused at "+time+(line.isEmpty()?"":"  ·  "+line));
    }
    static String link(String name,String year,String id){
        if(name.trim().isEmpty())return "";
        String trusted=Posters.id(id);
        if(!trusted.isEmpty())return "https://www.imdb.com/title/"+trusted+"/";
        String q=name+(year.matches("(19|20)[0-9]{2}")?" ("+year+")":"");
        try{return "https://www.imdb.com/find/?s=tt&q="+java.net.URLEncoder.encode(q,"UTF-8").replace("+","%20");}
        catch(java.io.UnsupportedEncodingException impossible){return "";}
    }
}
