package app.presence;

import java.net.*;
import java.util.concurrent.*;
import java.io.*;

public class AddonChecks {
    static final String path="player/series/tt1234567%3A1%3A5/action=start&currentTime=9000&duration=123000.json";
    static boolean check(PlaybackGrant g,int session,long time,boolean paused){
        return g.accept(session,"Movie","S01E05",123000,9000,paused,time);
    }
    static String fetch(String path,int expected)throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL("http://127.0.0.1:38148/"+path).openConnection(Proxy.NO_PROXY);
        c.setConnectTimeout(1500);c.setReadTimeout(2000);
        try{
            int code=c.getResponseCode();
            if(code!=expected)throw new AssertionError("HTTP "+code);
            if(code!=200)return "";
            try(BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                return in.readLine();
            }
        }finally{c.disconnect();}
    }
    public static void main(String[] args)throws Exception {
        PlaybackGrant g=new PlaybackGrant();
        AddonServer.Event start=AddonServer.parse(path),pause=AddonServer.parse(path.replace("start","pause")),
            stop=AddonServer.parse(path.replace("start","stop"));
        assert start.id.equals("series/tt1234567:1:5");
        assert AddonServer.parse(path.replace("start","unknown"))==null;
        assert AddonServer.parse(path.replace("9000","-1"))==null;
        assert AddonServer.parse(path.replace("player","library"))==null;
        assert !check(g,1,100,false);
        g.event(pause,100);assert !check(g,1,101,true);
        g.event(start,200);assert check(g,1,201,false);
        g.event(pause,300);assert check(g,1,301,true);
        g.event(start,400);assert check(g,1,401,false);
        g.event(stop,500);assert !check(g,1,501,false);
        assert !check(g,2,900,false);
        g.event(start,1000);assert check(g,3,1010,false);
        assert !check(g,4,1020,false); // same episode, new session, lost stop
        g.event(start,2000);assert check(g,4,2010,false);
        assert !g.accept(4,"Other","S01E05",123000,9000,false,2020);
        g.event(start,3000);assert !check(g,4,8100,false);
        g.event(start,9000);
        assert !g.accept(4,"Movie","S01E06",123000,9000,false,9010);
        g.event(start,9015);
        assert !g.accept(4,"Movie","S01E05",100000,9000,false,9020);
        assert !g.accept(4,"Movie","S01E05",123000,55000,false,9030);
        g.clear();g.event(start,9040);g.event(pause,9050);
        assert !check(g,4,9060,false);
        g.clear();g.event(start,10000);assert check(g,4,10001,false);
        g.unavailable(10002);assert !check(g,4,10003,false);
        g.event(start,11000);assert check(g,4,11001,false);
        assert check(g,4,12000,true);
        assert !check(g,4,13000,false);
        g.event(start,14000);assert check(g,4,14001,false);
        assert !check(g,4,22000,false);
        assert ProfileGate.allowed(Policy.STREMIO,ProfileGate.ADDON);
        assert !ProfileGate.allowed(Policy.NUVIO,ProfileGate.ADDON);
        assert ProfileGate.allowed(Policy.NUVIO,ProfileGate.ALL);
        g.event(start,23000);
        assert !g.accept(4,"Movie","",123000,9000,false,23010);
        assert check(g,4,23020,false);
        g.clear();g.event(start,24000);
        assert !g.accept(4,"Movie","",123000,9000,false,24010);
        assert !check(g,5,24020,false);
        BlockingQueue<String> events=new LinkedBlockingQueue<>();
        try(AddonServer server=new AddonServer(AddonServer.PROBE,(s,e)->events.add(e==null?"error":e.action))){
            server.start();
            for(int i=0;i<100&&!server.ready;i++)Thread.sleep(10);
            assert server.ready;
            fetch("browse41/manifest.json",404);
            String base=AddonServer.PROBE+"/";
            assert fetch(base+"manifest.json",200).contains("local.mireu.probe.2e2c08c9");
            fetch("bad/"+path,404);fetch(base+path.replace("player","library"),404);
            assert events.isEmpty();
            for(String action:new String[]{"start","pause","start","stop"}){
                fetch(base+path.replace("start",action),200);
                assert action.equals(events.poll(1,TimeUnit.SECONDS));
            }
        }
        try(AddonServer server=new AddonServer("abcdef123456",(s,e)->events.add("bad"))){
            server.start();
            for(int i=0;i<100&&!server.ready;i++)Thread.sleep(10);
            fetch(AddonServer.PROBE+"/"+path,404);
            assert server.status.contains("Probe URL detected") && events.isEmpty();
        }
        System.out.println("Local addon HTTP, session boundaries and privacy checks passed.");
    }
}
