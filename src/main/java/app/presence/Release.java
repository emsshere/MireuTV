package app.presence;

import java.io.*;
import java.net.*;
import java.security.*;
import java.util.regex.*;
import org.json.*;

final class Release {
    static final String API="https://api.github.com/repos/emsshere/MireuTV/releases/latest";
    static final String ROOT="https://github.com/emsshere/MireuTV/releases/download/";
    static final long LIMIT=200L*1024*1024;
    static final String BETAS="https://api.github.com/repos/emsshere/MireuTV/releases?per_page=10";
    // A legacy auto build precedes revision 1. A numbered beta precedes its final revision.
    private static final Pattern TV=Pattern.compile("v?([0-9]{1,6})\\.([0-9]{1,6})\\.([0-9]{1,6})-tv\\.(?:auto([0-9]{1,6})|([0-9]{1,6})(?:-beta\\.([0-9]{1,6}))?)");
    final String tag,version,notes,apk,digest;
    final boolean beta;
    final long size;
    private static int[] rank(String version){
        Matcher m=TV.matcher(version);
        if(!m.matches())return null;
        String legacy=m.group(4),preview=m.group(6);
        return new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3)),
            legacy==null?Integer.parseInt(m.group(5)):0,
            legacy!=null?Integer.parseInt(legacy):preview!=null?Integer.parseInt(preview):Integer.MAX_VALUE};
    }
    static boolean newer(String next,String installed){
        int[] a=rank(next),b=rank(installed);
        if(a==null || b==null)return false;
        for(int i=0;i<a.length;i++)if(a[i]!=b[i])return a[i]>b[i];
        return false;
    }
    static Release parse(String data,String installed)throws Exception{
        JSONObject j=new JSONObject(data);
        if(j.getBoolean("draft") || j.getBoolean("prerelease"))return null;
        String tag=j.getString("tag_name");
        if(tag.contains("auto") || tag.contains("-beta") || !newer(tag,installed))return null;
        return new Release(j,tag);
    }
    static Release betaFrom(String data,String installed)throws Exception{
        JSONArray list=new JSONArray(data);
        Release best=null;
        for(int i=0;i<list.length();i++){
            JSONObject j=list.getJSONObject(i);
            if(j.getBoolean("draft") || !j.getBoolean("prerelease"))continue;
            String tag=j.getString("tag_name");
            if(!newer(tag,best==null?installed:best.version))continue;
            best=new Release(j,tag);
        }
        return best;
    }
    private Release(JSONObject j,String tag)throws Exception{
        beta=j.getBoolean("prerelease");
        this.tag=tag;version=tag.replaceFirst("^v","");
        notes=j.isNull("body")?"No release notes provided.":j.getString("body").trim()
            .replace("**","").replaceAll("(?m)^#+ +","").replaceAll("(?m)^[-*] ","• ");
        apk=ROOT+tag+"/MireuTV.apk";
        JSONArray assets=j.getJSONArray("assets");
        JSONObject file=null;
        for(int i=0;i<assets.length();i++){
            JSONObject a=assets.getJSONObject(i);
            if(!"MireuTV.apk".equals(a.getString("name")))continue;
            if(file!=null || !apk.equals(a.getString("browser_download_url")))throw new IOException();
            file=a;
        }
        if(file==null)throw new IOException();
        size=file.getLong("size");
        digest=file.optString("digest","");
        if(size<1 || size>LIMIT || !digest.matches("sha256:[0-9a-f]{64}"))throw new IOException();
    }
    static InputStream open(String url)throws Exception{
        URL target=new URL(url);
        for(int i=0;i<5;i++){
            String host=target.getHost();
            if(!"https".equals(target.getProtocol()) || target.getUserInfo()!=null || target.getPort()!=-1 ||
                !(host.equals("github.com") || host.equals("api.github.com") ||
                  host.equals("release-assets.githubusercontent.com") || host.equals("objects.githubusercontent.com")))throw new IOException();
            HttpURLConnection c=(HttpURLConnection)target.openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent","MireuTV-Android");c.setUseCaches(false);
            int code=c.getResponseCode();
            if(code==200)return c.getInputStream();
            String next=c.getHeaderField("Location");c.disconnect();
            if(code<300 || code>=400 || next==null)throw new IOException();
            target=new URL(target,next);
        }
        throw new IOException();
    }
    static String metadata(InputStream stream)throws IOException{
        try(InputStream in=stream){
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            byte[] buf=new byte[8192];
            for(int n;(n=in.read(buf))!=-1;){
                if(body.size()+n>262144)throw new IOException();
                body.write(buf,0,n);
            }
            return body.toString("UTF-8");
        }
    }
    interface Progress { void show(int percent); }
    void copy(InputStream stream,File dest,Progress progress)throws Exception{
        boolean valid=false;
        try(InputStream in=stream;FileOutputStream out=new FileOutputStream(dest)){
            MessageDigest hash=MessageDigest.getInstance("SHA-256");
            byte[] buf=new byte[65536];long count=0;int last=-1;
            for(int n;(n=in.read(buf))!=-1;){
                if(Thread.currentThread().isInterrupted() || (count+=n)>size)throw new IOException();
                hash.update(buf,0,n);out.write(buf,0,n);
                int percent=(int)(count*100/size);
                if(percent!=last){last=percent;progress.show(percent);}
            }
            StringBuilder actual=new StringBuilder("sha256:");
            for(byte b:hash.digest())actual.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
            if(count!=size || !digest.contentEquals(actual))throw new IOException();
            valid=true;
        }finally{if(!valid)dest.delete();}
    }
}
