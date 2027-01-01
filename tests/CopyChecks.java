package app.presence;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

public class CopyChecks {
    static String request(URL url,String method,String path,String host)throws IOException{
        try(Socket s=new Socket(url.getHost(),url.getPort())){
            s.setSoTimeout(2000);
            s.getOutputStream().write((method+" "+path+" HTTP/1.1\r\nHost: "+host+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            BufferedReader r=new BufferedReader(new InputStreamReader(s.getInputStream(),StandardCharsets.UTF_8));
            StringBuilder out=new StringBuilder();
            String line;
            while((line=r.readLine())!=null)out.append(line).append('\n');
            return out.toString();
        }
    }
    public static void main(String[] args)throws Exception{
        String key="abcd1234abcd1234abcd1234abcd1234";
        InetAddress local=InetAddress.getByName("127.0.0.1");
        try(ServerSocket busy=new ServerSocket(); AddonServer retry=new AddonServer(key,null)){
            busy.setReuseAddress(true);
            busy.bind(new InetSocketAddress(local,AddonServer.PORT));
            retry.start();
            Thread.sleep(120);
            assert !retry.ready;
            busy.close();
            for(int i=0;i<100&&!retry.ready;i++)Thread.sleep(10);
            assert retry.ready;
        }
        try(AddonServer setup=new AddonServer(key,null)){
            setup.start();
            for(int i=0;i<100&&!setup.ready;i++)Thread.sleep(10);
            assert setup.setupOnly() && setup.ready;
            assert AddonChecks.fetch(key+"/manifest.json",200).contains("MireuRPC");
            AddonChecks.fetch(key+"/"+AddonChecks.path,404);
            AddonChecks.fetch("browse41/manifest.json",404);
            assert setup.ready;
        }
        AddonServer.Counts test=new AddonServer.Counts();
        try(AddonServer server=new AddonServer(key,null,test)){
            server.start();
            for(int i=0;i<100&&!server.ready;i++)Thread.sleep(10);
            assert server.ready;
            AddonChecks.fetch(key+"/manifest.json",200);
            String testDoc=AddonChecks.fetch("browse41/manifest.json",200);
            assert testDoc.contains("Mireu Browse Test") && !testDoc.contains("player");
            assert AddonChecks.fetch("browse41/catalog/movie/mireu41.json",200).equals("{\"metas\":[]}");
            AddonChecks.fetch("browse41/catalog/movie/mireu41/skip=0.json",200);
            assert AddonChecks.fetch("browse41/meta/movie/tt123.json",200).equals("{\"meta\":null}");
            assert AddonChecks.fetch("browse41/stream/series/tt123%3A1%3A2.json",200).equals("{\"streams\":[]}");
            AddonChecks.fetch("browse41/"+AddonChecks.path,404);
            assert test.testManifest==1 && test.catalog==2 && test.meta==1 && test.stream==1;
            assert test.starts==0;
            AddonChecks.fetch("unknown/"+AddonChecks.path,404);
            AddonChecks.fetch(key+"/browse",404);
            for(String action:new String[]{"start","pause","start","stop"})
                AddonChecks.fetch(key+"/"+AddonChecks.path.replace("start",action),200);
            assert test.manifests==1 && test.other==1 && test.starts==2 && test.pauses==1 && test.stops==1;
            assert !test.summary().contains(key) && !test.summary().contains("tt123");
        }
        try(CopyPage page=new CopyPage(); AddonServer active=new AddonServer(key,null)){
            active.bound=local;
            active.installWindow(true);
            URL link=new URL(page.open(local,key,active));
            assert link.getRef().equals(key) && !link.getPath().contains(key);
            Thread worker=new Thread(()->page.serve(3000));worker.start();
            String path=link.getPath(),host=link.getAuthority();
            assert request(link,"GET","/copykey",host).startsWith("HTTP/1.1 404");
            assert request(link,"GET","/"+key+"/manifest.json",host).startsWith("HTTP/1.1 404");
            assert request(link,"GET",path,"wrong").startsWith("HTTP/1.1 404");
            assert request(link,"POST",path,host).startsWith("HTTP/1.1 404");
            String body=request(link,"GET",path,host);
            assert body.startsWith("HTTP/1.1 200") && body.contains("no-store");
            assert body.contains("Copy for Nuvio Mobile") && !body.contains(key);
            assert body.contains("Install Addon");
            assert body.contains("location.hostname") && body.contains("Nuvio Mobile");

            page.close();worker.join(1000);
            assert !worker.isAlive();
        }
        try(CopyPage page=new CopyPage(); AddonServer active=new AddonServer(key,null)){
            active.bound=local;
            active.installWindow(true);
            URL url=new URL(page.open(local,key,active));
            assert url.getRef().equals(key);
            page.serve(50);
            try(Socket unexpected=new Socket(local,url.getPort())){throw new AssertionError();}
            catch(ConnectException expected){}
        }
        System.out.println("Manifest-only setup, phone copy page, time limit and close checks passed");
    }
}

