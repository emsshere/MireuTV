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
    static String imdbId="";
    static String status="", year="";
    private static final android.util.LruCache<String,String> ids=new android.util.LruCache<>(12);
    private static final android.util.LruCache<String,String> years=new android.util.LruCache<>(12);

    private static final android.util.LruCache<String,String> recent=new android.util.LruCache<>(12);
    private static final android.util.LruCache<String,Posters.Movie> movies=new android.util.LruCache<>(12);
    private static long movieRetry;
    private static Future<?> movieJob;
    static Posters.Movie movie(){
        String id=imdbId;
        if(id.isEmpty())return null;
        Posters.Movie cached=movies.get(id);
        if(cached!=null || movieJob!=null || SystemClock.elapsedRealtime()<movieRetry)return cached;
        int ticket=version;
        movieJob=worker.submit(()->{
            Posters.Movie value;
            try{value=Posters.movie(id,Artwork::read);}
            catch(Exception unavailable){value=null;}
            final Posters.Movie result=value;
            main.post(()->{
                if(ticket!=version)return;
                movieJob=null;
                if(result==null){movieRetry=SystemClock.elapsedRealtime()+60000;return;}
                movies.put(id,result);
                Listener.wake();
            });
        });
        return null;
    }
    static void forget(){reset();movies.evictAll();recent.evictAll();years.evictAll();ids.evictAll();}
    static void reset(){
        version++;
        if(movieJob!=null)movieJob.cancel(true);
        movieJob=null;
        movieRetry=0;
        if(job!=null) job.cancel(true);
        job=null;
        imdbId=key=url=status=year="";
        retry=0;
    }
    static String get(String title,String subtitle,String mediaId){
        String imdb=Posters.id(mediaId);
        if(!imdb.isEmpty()){
            if(!key.equals(imdb)){reset();key=imdb;imdbId=imdb;status="Player poster";}
            return Posters.poster(imdb);
        }
        String next=title+"\n"+subtitle;
        if(next.equals(key) && SystemClock.elapsedRealtime()<retry) return url;
        reset();
        key=next;
        String cached=recent.get(key);
        if(cached!=null){
            status="Artwork found";retry=Long.MAX_VALUE;
            String id=ids.get(next);imdbId=id==null?"":id;String y=years.get(next);year=y==null?"":y;url=cached;return url;
        }
        int ticket=version;
        retry=Long.MAX_VALUE;
        status="Looking for artwork…";
        job=worker.submit(()->{
            String[] release={"",""}; String found="",error="";
            try {found=lookup(title,subtitle,release);}
            catch(HttpError e){error="Artwork service • HTTP "+e.code;}
            catch(IOException e){error="Artwork network error";}
            catch(Exception e){error="Artwork response unreadable";}
            final String failure=error;
            final String image=found;
            main.post(()->{
                if(ticket!=version) return;
                url=image;year=release[0];imdbId=release[1];if(!year.isEmpty()) Listener.wake();
                if(!image.isEmpty()){
                    recent.put(next,image);years.put(next,year);ids.put(next,imdbId);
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
        c.setRequestProperty("User-Agent","MireuTV/0.7");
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
            return SeriesArt.lookup(title,year,subtitle,Artwork::read,release);
        }
        return Posters.find(title,raw.equals(title)?"":Policy.movieYear(raw),query,release,Artwork::read);
    }
}
