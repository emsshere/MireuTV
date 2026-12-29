package app.presence;

import org.json.*;

final class Posters {
    static String id(String value){
        if(value==null || !value.matches("(?:imdb:)?tt[0-9]{6,12}(?::[0-9]{1,3}:[0-9]{1,4})?"))return "";
        return value.replaceFirst("^imdb:","").split(":")[0];
    }
    static String poster(String id){
        return "https://images.metahub.space/poster/medium/"+id+"/img";
    }
    static final class Movie {
        final String year, genres;
        Movie(JSONObject row){
            String y=row.optString("year",row.optString("releaseInfo",""));
            year=y.matches("(19|20)[0-9]{2}")?y:"";
            JSONArray list=row.optJSONArray("genres");
            if(list==null)list=row.optJSONArray("genre");
            java.util.Set<String> names=new java.util.LinkedHashSet<>();
            if(list!=null)for(int i=0;i<list.length() && names.size()<3;i++){
                if(!(list.opt(i) instanceof String))continue;
                String name=Policy.clean(list.optString(i));
                if(!name.isEmpty() && name.length()<=32)names.add(name);
            }
            genres=Policy.clean(String.join(" · ",names));
        }
    }
    static Movie movie(String imdb,SeriesArt.Source source) throws Exception {
        if(imdb.isEmpty() || !id(imdb).equals(imdb))throw new IllegalArgumentException();
        JSONObject meta=new JSONObject(source.read("https://v3-cinemeta.strem.io/meta/movie/"+imdb+".json")).getJSONObject("meta");
        if(!imdb.equals(meta.optString("id",meta.optString("imdb_id",""))))throw new java.io.IOException();
        return new Movie(meta);
    }
    static String find(String title,String year,String query,String[] release,SeriesArt.Source source) throws Exception {
        String key=Policy.filmKey(title);
        if(key.isEmpty())return "";
        Exception failure=null;
        for(int pass=0;pass<2;pass++){
            if(Thread.currentThread().isInterrupted())throw new java.io.InterruptedIOException();
            boolean imdb=pass==1;
            String first=key.substring(0,1).toLowerCase(java.util.Locale.ROOT);
            if(imdb && !first.matches("[a-z0-9]"))break;
            String endpoint=imdb?"https://v3.sg.media-imdb.com/suggestion/"+first+"/"+query+".json":
                "https://v3-cinemeta.strem.io/catalog/movie/top/search="+query+".json";
            try{
                JSONArray rows=new JSONObject(source.read(endpoint)).getJSONArray(imdb?"d":"metas");
                String found="",matched="",matchId="";
                for(int i=0;i<rows.length();i++){
                    JSONObject r=rows.optJSONObject(i);
                    if(r==null || !key.equalsIgnoreCase(Policy.filmKey(r.optString(imdb?"l":"name"))))continue;
                    if(imdb && !Policy.videoRelease(r.optString("qid"),r.optString("q")))continue;
                    String y=r.optString(imdb?"y":"year","");
                    if(!y.matches("(19|20)[0-9]{2}"))y=r.optString("releaseInfo","").replaceFirst("^([0-9]{4}).*","$1");
                    if(!y.matches("(19|20)[0-9]{2}") || (!year.isEmpty() && !year.equals(y)))continue;
                    if(!matched.isEmpty() && !matched.equals(y))return "";
                    matched=y;matchId=id(r.optString("id"));
                    JSONObject image=r.optJSONObject("i");
                    String url=imdb?(image==null?"":image.optString("imageUrl","")):r.optString("poster","");
                    if(url.matches("https://(images[.]metahub[.]space|image[.]tmdb[.]org|m[.]media-amazon[.]com)/[A-Za-z0-9_./@-]+"))
                        found=url;
                    else if(!id(r.optString("id")).isEmpty())found=poster(id(r.optString("id")));
                }
                if(!found.isEmpty()){release[0]=matched;if(release.length>1)release[1]=matchId;return found;}
            }catch(Exception e){failure=e;}
        }
        if(failure!=null)throw failure;
        return "";
    }
}
