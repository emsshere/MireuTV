package app.presence;

import java.net.URLEncoder;
import java.text.Normalizer;
import java.util.*;
import org.json.*;

final class SeriesArt {
    interface Source { String read(String endpoint) throws Exception; }
    private static final String API="https://api.tvmaze.com/";
    static String key(String s){
        return Normalizer.normalize(s,Normalizer.Form.NFKD).toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{N}]","");
    }
    private static String picture(JSONObject item){
        JSONObject image=item.optJSONObject("image");
        if(image!=null) for(String size:new String[]{"original","medium"}){
            String url=image.optString(size,"");
            if(url.matches("https://static\\.tvmaze\\.com/uploads/images/[A-Za-z0-9_/-]+\\.(?:jpg|jpeg|png|webp)")) return url;
        }
        return "";
    }
    static String lookup(String title,String year,String subtitle,Source source,String... release) throws Exception {
        int[] ep=Policy.episode(subtitle);
        String wanted=ep==null?"":key(subtitle.replaceFirst("^\\D*\\d+\\D+\\d+",""));
        String[] parts=title.split("[:：]|\\s+[–—-]\\s+",2);
        List<String> queries=new ArrayList<>();
        queries.add(title);
        if(parts.length==2){
            for(int i=1;i>=0;i--) if(key(parts[i]).length()>=3) queries.add(parts[i].trim());
        }
        Map<Integer,JSONObject> shows=new LinkedHashMap<>();
        Set<Integer> exact=new HashSet<>();
        for(String q:queries){
            String endpoint=API+"search/shows?q="+URLEncoder.encode(q,"UTF-8").replace("+","%20");
            JSONArray hits=new JSONArray(source.read(endpoint));
            for(int i=0;i<hits.length();i++){
                JSONObject show=hits.getJSONObject(i).getJSONObject("show");
                String name=key(show.optString("name"));
                if(!key(q).equals(name)) continue;
                if(!year.isEmpty() && !show.optString("premiered").startsWith(year)) continue;
                int id=show.getInt("id");
                if(key(title).equals(name)) exact.add(id);
                shows.put(id,show);
            }
            if(!exact.isEmpty() || shows.size()>=2) break;
        }
        String best="",selected="";
        int score=-1,checked=0;
        boolean tied=false;
        Exception issue=null;
        for(JSONObject show:shows.values()){
            if(++checked>4) break;
            int id=show.getInt("id");
            String url=picture(show);
            int rank=exact.contains(id)?2:0;
            if(ep!=null){
                try{
                    String raw=source.read(API+"shows/"+id+"/episodebynumber?season="+ep[0]+"&number="+ep[1]);
                    if(!raw.isEmpty()){
                        JSONObject episode=new JSONObject(raw);
                        String still=picture(episode);
                        if(!still.isEmpty()) url=still;
                        rank++;
                        if(!wanted.isEmpty() && wanted.equals(key(episode.optString("name")))) rank+=10;
                    }
                }catch(java.io.InterruptedIOException e){
                    if(Thread.currentThread().isInterrupted()) throw e;
                    issue=e;
                }catch(Exception e){issue=e;}
            }
            if(rank>score){JSONObject external=show.optJSONObject("externals");
                selected=external==null?"":Posters.id(external.optString("imdb"));
                best=url;score=rank;tied=false;}
            else if(rank==score) tied=true;
        }
        if((tied || best.isEmpty()) && issue!=null) throw issue;
        if(!tied && release.length>1)release[1]=selected;
        return tied?"":best;
    }
}
