package app.presence;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

/** Run with java -ea after compiling alongside AddonServer and CopyPage. */
public final class PhoneSetupCheck {
    private static String get(String url) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)URI.create(url).toURL().openConnection(Proxy.NO_PROXY);
        conn.setConnectTimeout(2000);
        conn.setReadTimeout(2500);
        try(java.io.InputStream in=conn.getInputStream()){
            return new String(in.readAllBytes(),StandardCharsets.UTF_8);
        }finally{conn.disconnect();}
    }
    public static void main(String[] args)throws Exception{
        String key="0123456789abcdef0123456789abcdef";
        String stable=AddonServer.url(key);
        String alias="mireutv-1234567890abcdef.local";
        AtomicInteger events=new AtomicInteger();
        for(int i=2;i<=3;i++){
            // Distinct local aliases simulate the TV and a separate phone client.
            InetAddress tv=InetAddress.getByName("127.0.0."+i);
            try(AddonServer receiver=new AddonServer(key,(s,e)->{
                if(e!=null && "start".equals(e.action))events.incrementAndGet();
            }); CopyPage page=new CopyPage()){
                receiver.localName=alias;
                receiver.start();
                receiver.startNetwork(tv);
                receiver.installWindow(true);
                assert receiver.remainingMillis()>599000 && receiver.remainingMillis()<=600000;
                for(int j=0;j<150 && (!receiver.ready || receiver.bound==null);j++)Thread.sleep(10);
                assert receiver.ready && tv.equals(receiver.bound);
                try{
                    page.open(tv,AddonServer.PROBE,receiver);
                    throw new AssertionError("Diagnostic key accepted");
                }catch(java.io.IOException expected){}
                try{
                    page.open(InetAddress.getLoopbackAddress(),key,receiver);
                    throw new AssertionError("Wrong address accepted");
                }catch(java.io.IOException expected){}
                String link=page.open(tv,key,receiver);
                assert link.endsWith("#"+key);
                Thread worker=new Thread(()->page.serve(4000));
                worker.start();
                String pending=get(link);
                assert pending.contains("run(false)");
                assert pending.indexOf("b.hidden=u.hidden=false;")>=0;
                assert pending.indexOf("b.hidden=u.hidden=false;")<pending.indexOf("run(false)");
                assert !pending.contains("u.hidden=b.hidden=el('backup').hidden=true");
                String status=link.split("#")[0]+"/status";
                assert get(status).contains("\"ready\":false");
                receiver.publisherState="Started";
                receiver.resolverState="Passed";
                receiver.verifiedName=alias;
                assert get(status).contains("\"ready\":true");
                String body=get(link);
                assert body.contains("run(true)");
                assert body.contains(alias);
                int port=URI.create(link).getPort();
                String origin="http://"+tv.getHostAddress()+":"+port;
                String proof=fetch(tv,port,alias,"/reach",origin);
                assert proof.contains("Access-Control-Allow-Origin: "+origin+"\r\n");
                assert proof.startsWith("HTTP/1.1 200") && body.contains(proof.split("\r\n\r\n")[1]);
                assert !proof.contains(key);
                assert fetch(tv,port,alias,"/reach","http://other").startsWith("HTTP/1.1 404");
                assert fetch(tv,AddonServer.PORT,alias,"/"+key+"/manifest.json",null).contains("MireuRPC");
                assert receiver.phoneUsedName;
                assert !fetch(tv,AddonServer.PORT,"other.local","/"+key+"/manifest.json",null).contains("MireuRPC");
                assert !body.contains(key) && !body.contains("REMAINING_MS");
                assert body.contains("u.value='http://'+location.hostname+':"+AddonServer.PORT+"/'");
                assert body.contains("Copy for Nuvio Mobile");
                if(args.length>0)java.nio.file.Files.writeString(java.nio.file.Path.of(args[0],"page"+i+".html"),body);
                String mobile=stable.replace("127.0.0.1",URI.create(link).getHost());
                assert get(mobile).contains("MireuRPC");
                assert receiver.phoneRequestedManifest && !receiver.phoneUsedName;
                String event="player/movie/tt123/action=start&currentTime=1&duration=90.json";
                denied(mobile.replace("manifest.json",event));
                assert events.get()==2*(i-2);
                receiver.installWindow(false);
                assert !fetch(tv,AddonServer.PORT,alias,"/"+key+"/manifest.json",null).contains("MireuRPC");
                denied(mobile);
                denied(link);
                page.close();
                try(CopyPage fresh=new CopyPage()){
                    receiver.installWindow(true);
                    assert receiver.remainingMillis()>599000;
                    String next=fresh.open(tv,key,receiver);
                    assert !link.equals(next) && next.endsWith("#"+key);
                    Thread renewed=new Thread(()->fresh.serve(4000));
                    renewed.start();
                    denied(link);
                    assert get(next).contains("Time left");
                    assert get(mobile).contains("MireuRPC");
                    receiver.installWindow(false);
                    denied(next);
                }
                assert get(stable).contains("MireuRPC");
                get(stable.replace("manifest.json",event));
                assert events.get()==2*(i-2)+1;
                // The TV itself can keep playing through the network URL after setup closes.
                try(Socket client=new Socket(tv,AddonServer.PORT,tv,0)){
                    client.setSoTimeout(2000);
                    String request="GET /"+key+"/"+event+" HTTP/1.1\r\nHost: "+alias+":"+AddonServer.PORT+"\r\n\r\n";
                    client.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
                    assert new String(client.getInputStream().readAllBytes(),StandardCharsets.UTF_8).startsWith("HTTP/1.1 200");
                }
                assert events.get()==2*(i-1);
            }
        }
    }
    private static String fetch(InetAddress tv,int port,String host,String path,String origin)throws Exception{
        try(Socket s=new Socket(tv,port)){
            s.setSoTimeout(2000);
            String request="GET "+path+" HTTP/1.1\r\nHost: "+host+":"+port+"\r\n"
                +(origin==null?"":"Origin: "+origin+"\r\n")+"\r\n";
            s.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
            try{return new String(s.getInputStream().readAllBytes(),StandardCharsets.UTF_8);}
            catch(SocketException reset){return "";}
        }
    }
    private static void denied(String url)throws Exception{
        try{get(url);throw new AssertionError("Unexpected access");}
        catch(java.io.IOException expected){}
    }
}
