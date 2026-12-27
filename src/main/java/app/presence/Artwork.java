package app.presence;

import android.os.*;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import org.json.*;

final class Artwork {
    private static final Handler main=new Handler(Looper.getMainLooper());
    private static final ExecutorService worker=Executors.newFixedThreadPool(2);
    private static Future<?> job;
    private static int version;
    private static String key="", url="";
    private static long retry;
    static String status="", year="";
    private static final android.util.LruCache<String,String> years=new android.util.LruCache<>(12);

    private static final android.util.LruCache<String,String> recent=new android.util.LruCache<>(12);
    static void forget(){reset();recent.evictAll();years.evictAll();}
    static void reset(){
        version++;
        if(job!=null) job.cancel(true);
        job=null;
        key=url=status=year="";
        retry=0;
    }
    static String get(String title,String subtitle){
        String next=title+"\n"+subtitle;
        if(next.equals(key) && SystemClock.elapsedRealtime()<retry) return url;
        reset();
        key=next;
        String cached=recent.get(key);
        if(cached!=null){
            status="Artwork found";retry=Long.MAX_VALUE;
            String y=years.get(next);year=y==null?"":y;url=cached;return url;
        }
        int ticket=version;
        retry=Long.MAX_VALUE;
        status="Looking for artwork…";
        job=worker.submit(()->{
            String[] release={""}; String found="",error="";
            try {found=lookup(title,subtitle,release);}
            catch(HttpError e){error="Artwork service • HTTP "+e.code;}
            catch(IOException e){error="Artwork network error";}
            catch(Exception e){error="Artwork response unreadable";}
            final String failure=error;
            final String image=found;
            main.post(()->{
                if(ticket!=version) return;
                url=image;year=release[0];if(!year.isEmpty()) Listener.wake();
                if(!image.isEmpty()){
                    recent.put(next,image);years.put(next,year);
                    Listener.wake();
                }
                status=!failure.isEmpty()?failure+" • retrying in 1 min":image.isEmpty()?"No artwork match • sharing text only":"Artwork found";
                if(image.isEmpty()) retry=SystemClock.elapsedRealtime()+(failure.isEmpty()?300000:60000);
            });
        });
        return "";
    }
    private static final class HttpError extends IOException {
        private static final long serialVersionUID=1L;
        final int code;
        HttpError(int code){this.code=code;}
    }
    private static String read(String endpoint) throws Exception {
        if(Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
        HttpURLConnection c=(HttpURLConnection)new URL(endpoint).openConnection();
        c.setConnectTimeout(5000);c.setReadTimeout(6000);c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent","NuvioPresence/0.5.4");
        try {
            int code=c.getResponseCode();
            if(code==404 && endpoint.contains("/episodebynumber?")) return "";
            if(code!=200) throw new HttpError(code);
            try(InputStream in=c.getInputStream()){
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                byte[] buf=new byte[8192];
                for(int n;(n=in.read(buf))!=-1;){
                    if(data.size()+n>1000000 || Thread.currentThread().isInterrupted()) throw new IOException();
                    data.write(buf,0,n);
                }
                return data.toString("UTF-8");
            }
        }finally{c.disconnect();}
    }
    private static String lookup(String raw,String subtitle,String[] release) throws Exception {
        String title=raw.replaceFirst("\\s*\\((?:19|20)\\d{2}\\)$","").trim();
        if(title.isEmpty()) return "";
        String query=URLEncoder.encode(title,"UTF-8").replace("+","%20");
        if(!subtitle.isEmpty()){
            String year=raw.equals(title)?"":raw.substring(raw.length()-5,raw.length()-1);
            return SeriesArt.lookup(title,year,subtitle,Artwork::read);
        }
        JSONArray list=new JSONObject(read("https://v3-cinemeta.strem.io/catalog/movie/top/search="+query+".json")).getJSONArray("metas");
        for(int i=0;i<list.length();i++){
            JSONObject film=list.getJSONObject(i);
            if(!title.equalsIgnoreCase(film.optString("name").trim())) continue;
            String y=film.optString("year","");
            if(!y.matches("(19|20)[0-9]{2}")) y=film.optString("releaseInfo","").replaceFirst("^([0-9]{4}).*","$1");
            if(!y.matches("(19|20)[0-9]{2}")) y="";
            if(!title.equals(raw) && !raw.endsWith("("+y+")")) continue;
            release[0]=y;
            String poster=film.optString("poster","");
            if(poster.matches("https://(images\\.metahub\\.space|image\\.tmdb\\.org|m\\.media-amazon\\.com)/[A-Za-z0-9_./@-]+")) return poster;
            String id=film.optString("id","");
            if(id.matches("tt[0-9]{6,12}")) return "https://images.metahub.space/poster/medium/"+id+"/img";
            return "";
        }
        return "";
    }
}
