package app.presence;
import java.io.*;
import org.json.*;
public final class UpdateChecks {
    public static void main(String[] args)throws Exception{
        String old="0.7.8-tv.2",tag="v0.7.9-tv.1";
        assert Release.newer("0.7.10-tv.1","0.7.9-tv.1");
        assert Release.newer("v0.7.9-tv.10","0.7.9-tv.2");
        assert !Release.newer("0.7.9-tv.1-beta",old);
        assert !Release.newer("0.12.22",old);
        JSONObject asset=new JSONObject().put("name","MireuTV.apk")
            .put("browser_download_url",Release.ROOT+tag+"/MireuTV.apk")
            .put("size",3).put("digest","sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        JSONObject data=new JSONObject().put("assets",new JSONArray().put(asset))
            .put("draft",false).put("prerelease",false).put("tag_name",tag).put("body","## Fixes\n- Reconnect");
        Release r=Release.parse(data.toString(),old);
        assert r.notes.equals("Fixes\n• Reconnect");
        assert Release.parse(data.toString(),r.version)==null;
        assert Release.parse(data.toString(),"0.8.0-tv.1")==null;
        for(String flag:new String[]{"draft","prerelease"}){
            assert Release.parse(data.put(flag,true).toString(),old)==null;
            data.put(flag,false);
        }
        String current="0.7.10-tv.1";
        assert Release.newer(current,"0.7.10-tv.auto20");
        assert !Release.newer("0.7.10-tv.auto20",current);
        assert Release.newer("0.7.10-tv.auto21","0.7.10-tv.auto20");
        assert Release.newer("0.7.10-tv.2-beta.1",current);
        assert Release.newer("0.7.10-tv.2","0.7.10-tv.2-beta.10");
        assert !Release.newer("0.7.10-tv.1-beta.99",current);
        assert !Release.newer("0.7.10-tv.auto",current);
        JSONObject preview=new JSONObject(data.toString());
        String beta="v0.7.11-tv.1-beta.2";
        preview.put("prerelease",true).put("tag_name",beta);
        preview.getJSONArray("assets").getJSONObject(0).put("browser_download_url",Release.ROOT+beta+"/MireuTV.apk");
        assert Release.parse(preview.toString(),current)==null;
        JSONArray list=new JSONArray().put(data).put(preview);
        Release candidate=Release.betaFrom(list.toString(),current);
        assert candidate.beta && candidate.tag.equals(beta);
        assert Release.betaFrom(list.toString(),"0.7.11-tv.1")==null;
        preview.put("draft",true);
        assert Release.betaFrom(list.toString(),current)==null;
        preview.put("draft",false).put("prerelease",false);
        assert Release.parse(preview.toString(),current)==null;
        File dest=File.createTempFile("update","apk");
        r.copy(new ByteArrayInputStream("abc".getBytes()),dest,p->{});
        assert dest.length()==3;
        for(String bad:new String[]{"xyz","ab","abcd"}){
            try{r.copy(new ByteArrayInputStream(bad.getBytes()),dest,p->{});throw new AssertionError();}
            catch(IOException expected){assert !dest.exists();}
        }
        for(String key:new String[]{"digest","browser_download_url","size","name"}){
            Object original=asset.get(key);
            asset.put(key,key.equals("size")?Release.LIMIT+1:"https://other.invalid/app.apk");
            try{Release.parse(data.toString(),old);throw new AssertionError();}catch(IOException expected){}
            asset.put(key,original);
        }
        for(String bad:new String[]{"http://github.com/x","https://github.com.other.invalid/x","https://github.com@other.invalid/x"}){
            try{Release.open(bad);throw new AssertionError();}catch(IOException expected){}
        }
    }
}
