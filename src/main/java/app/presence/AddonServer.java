package app.presence;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.regex.*;

/** Loopback plus a private IPv4 listener for phone installation. No library resource, file serving, access logs or playback history. */
final class AddonServer implements Closeable {
    static final int PORT=38148;
    static final String PROBE="2e2c08c9";
    static String url(String key){return "http://127.0.0.1:"+PORT+"/"+key+"/manifest.json";}
    interface Sink {void received(AddonServer source,Event event);}
    static final class Event {
        final String action,id;
        final long position,duration;
        Event(String action,String id,long position,long duration){
            this.action=action;this.id=id;this.position=position;this.duration=duration;
        }
    }
    private final String base,manifest;
    private final Sink sink;
    // Explicit, local-only diagnostic. Never retain identifiers, URLs or timing.
    static final String TEST="browse41";
    private static final String TEST_MANIFEST="{\"id\":\"local.mireu.browse41\",\"name\":\"Mireu Browse Test\",\"version\":\"1.0.0\",\"description\":\"Temporary local diagnostic. Counts requests only. Remove after testing. No Discord sharing.\",\"resources\":[\"catalog\",\"meta\",\"stream\"],\"types\":[\"movie\",\"series\"],\"catalogs\":[{\"type\":\"movie\",\"id\":\"mireu41\",\"name\":\"Mireu Browse Test\"}]}";
    static final class Counts {
        volatile int testManifest,catalog,meta,stream;
        // The extra manifest exists only in diagnostic mode. No request can authorize playback.
        String resource(String path){
            if(path.equals("manifest.json")){testManifest++;return TEST_MANIFEST;}
            if(path.matches("catalog/movie/mireu41(/[^/]{1,512})?[.]json")){
                catalog++;return "{\"metas\":[]}";
            }
            if(path.matches("meta/(movie|series)/[^/]{1,1024}[.]json")){
                meta++;return "{\"meta\":null}";
            }
            if(path.matches("stream/(movie|series)/[^/]{1,1024}[.]json")){
                stream++;return "{\"streams\":[]}";
            }
            return null;
        }

        volatile int manifests,starts,pauses,stops,other;
        String summary(){
            return "Test manifest "+testManifest+"   •   Catalog "+catalog+"   •   Details "+meta+"   •   Sources "+stream+
                "\nPlayback manifest "+manifests+"   •   Start "+starts+"   •   Pause "+pauses+
                "   •   Stop "+stops+"   •   Other "+other;
        }
    }
    final Counts counts;
    private volatile ServerSocket socket,network;
    static final long INSTALL_MS=10*60*1000L;
    private volatile long installUntil;
    volatile boolean phoneRequestedManifest,phoneUsedName;
    long remainingMillis(){return Math.max(0L,(installUntil-System.nanoTime())/1000000L);}
    volatile InetAddress bound;
    volatile String localName,verifiedName;
    volatile String publisherState="Starting",resolverState="Waiting";
    volatile boolean networkFailed;
    void installWindow(boolean open){
        if(open){phoneRequestedManifest=false;phoneUsedName=false;}
        installUntil=open?System.nanoTime()+INSTALL_MS*1000000L:0;
    }
    boolean acceptsPhone(){return !closed && installUntil!=0 && installUntil-System.nanoTime()>0;}
    void startNetwork(InetAddress address){
        if(!(address instanceof Inet4Address) || !(address.isSiteLocalAddress() || address.isLoopbackAddress() && !address.getHostAddress().equals("127.0.0.1"))){
            networkFailed=true;return;
        }
        Thread worker=new Thread(()->{
            try(ServerSocket s=bindLocal(address,true)){
                if(closed)return;
                bound=address;
                if(!ready)status="Listening • waiting for Nuvio";
                while(!closed){
                    try(Socket client=s.accept()){
                        InetAddress peer=client.getInetAddress();
                        if(!address.equals(peer) && !(acceptsPhone() && (peer.isSiteLocalAddress() || (address.isLoopbackAddress() && peer.isLoopbackAddress()))))continue;
                        client.setSoTimeout(1200);
                        serve(client);
                    }catch(SocketTimeoutException ignored){}
                    catch(IOException|RuntimeException e){if(s.isClosed())break;}
                }
            }catch(IOException|RuntimeException ignored){}
            finally{bound=null;networkFailed=true;}
        },"Mireu Shield address");
        worker.setDaemon(true);worker.start();
    }
    private volatile boolean closed;
    volatile String status="Starting receiver…";
    volatile boolean ready,failed;
    // A LAN endpoint can serve the TV even if a different local app owns the loopback port.
    boolean usable(){return !closed && (ready || bound!=null);}
    boolean setupOnly(){return sink==null;}
    AddonServer(String key,Sink sink){this(key,sink,null);}
    AddonServer(String key,Sink sink,Counts counts){
        this.counts=counts;
        if(!key.matches("[0-9a-f]{8,32}"))throw new IllegalArgumentException();
        this.sink=sink;base="/"+key+"/";
        String id=(PROBE.equals(key)?"local.mireu.probe.":"local.mireu.rpc.")+key;
        manifest="{\"id\":\""+id+"\",\"name\":\"MireuRPC\",\"version\":\"1.1.0\","
            +"\"description\":\"Sends playback ID, timing and player actions to MireuTV on this TV. While sharing, playback may appear on Discord and titles go to artwork providers. No event history. Only add to profiles you intend to share.\","
            +"\"resources\":[\"player\"],\"types\":[\"movie\",\"series\",\"anime\"],\"catalogs\":[]}";
    }
    void start(){
        Thread worker=new Thread(this::listen,"Mireu addon");
        worker.setDaemon(true);worker.start();
    }
    private ServerSocket bindLocal(InetAddress ip,boolean lan)throws IOException{
        InetSocketAddress address=new InetSocketAddress(ip,PORT);
        for(int attempt=0;!closed;attempt++){
            ServerSocket s=new ServerSocket();
            if(lan)network=s;else socket=s;
            try{
                if(closed)throw new SocketException("Closed");
                s.setReuseAddress(true);
                s.bind(address,6);
                return s;
            }catch(BindException busy){
                s.close();
                if(attempt>=5 || closed)throw busy;
                try{Thread.sleep(80);}catch(InterruptedException e){
                    Thread.currentThread().interrupt();throw new InterruptedIOException();
                }
            }catch(IOException|RuntimeException e){s.close();throw e;}
        }
        throw new SocketException("Closed");
    }
    private void listen(){
        try(ServerSocket s=bindLocal(InetAddress.getByName("127.0.0.1"),false)){
            if(closed)return;
            status="Listening • waiting for Nuvio";ready=true;
            while(!closed){
                Socket incoming=s.accept();
                try(Socket client=incoming){
                    client.setSoTimeout(1500);
                    serve(client);
                }catch(IOException|RuntimeException ignored){ /* Invalid or interrupted request. */ }
            }
        }catch(IOException|RuntimeException failure){
            if(!closed && bound==null)status="Receiver unavailable • retry setup";
        }finally{
            ready=false;
            if(!closed){failed=true;if(!setupOnly() && bound==null)sink.received(this,null);}
        }
    }
    public void close(){
        closed=true;ready=false;
        ServerSocket n=network;
        if(n!=null)try{n.close();}catch(IOException ignored){}
        ServerSocket s=socket;
        if(s!=null)try{s.close();}catch(IOException ignored){}
    }
    private static final Pattern PATH=Pattern.compile("player/(movie|series|anime)/([^/]{1,1024})/([^/]{1,256})[.]json");
    static Event parse(String path)throws IOException{
        Matcher m=PATH.matcher(path);
        if(!m.matches())return null;
        String id=URLDecoder.decode(m.group(2),"UTF-8");
        if(id.trim().isEmpty() || id.matches("(?s).*\\p{Cntrl}.*"))return null;
        String action=null;long pos=-1,dur=-1;
        for(String pair:URLDecoder.decode(m.group(3),"UTF-8").split("&",-1)){
            String[] kv=pair.split("=",2);
            if(kv.length!=2)return null;
            if(kv[0].equals("action") && action==null && kv[1].matches("start|pause|stop"))action=kv[1];
            else if(kv[1].matches("[0-9]{1,12}")){
                if(kv[0].equals("currentTime") && pos<0)pos=Long.parseLong(kv[1]);
                else if(kv[0].equals("duration") && dur<0)dur=Long.parseLong(kv[1]);
                else return null;
            }else return null;
        }
        return action==null || pos<0 || dur<0?null:new Event(action,m.group(1)+"/"+id,pos,dur);
    }
    private void serve(Socket client)throws IOException{
        BufferedInputStream in=new BufferedInputStream(client.getInputStream());
        StringBuilder head=new StringBuilder();
        long until=System.nanoTime()+2000000000L;
        while(true){
            int b=in.read();
            if(b<0 || head.length()>=8192 || System.nanoTime()>until)return;
            head.append((char)b);
            int n=head.length();
            if(b==10 && n>=4 && head.substring(n-4).equals("\r\n\r\n"))break;
        }
        String[] lines=head.toString().split("\r\n");
        String[] first=lines[0].split(" ");
        boolean local=false;
        int hosts=0;
        String expected=client.getLocalAddress().getHostAddress()+":"+PORT;
        String alias=localName;
        boolean named=false;
        // Never trust a request header to identify the Shield.
        boolean self=client.getLocalAddress().equals(client.getInetAddress());
        for(int i=1;i<lines.length;i++){
            String h=lines[i].toLowerCase(java.util.Locale.ROOT);
            if(h.startsWith("host:")){
                hosts++;
                String host=h.substring(5).trim();
                named=alias!=null && client.getLocalAddress().equals(bound) && host.equals(alias+":"+PORT);
                local=host.equals(expected) || named;
            }
            if(h.startsWith("origin:") || h.startsWith("sec-fetch-") || h.startsWith("referer:"))return;
        }
        if(closed || hosts!=1 || !local)return;
        if(!self && !(acceptsPhone() && first.length==3 && first[0].equals("GET") &&
            first[1].equals(base+"manifest.json")))return;
        String body="{}",code="404 Not Found";
        String testBase="/"+TEST+"/";
        if(local && counts!=null && first.length==3 && first[0].equals("GET") && first[1].startsWith(testBase)){
            String response=counts.resource(first[1].substring(testBase.length()));
            if(response!=null){body=response;code="200 OK";}
        }else if(local && first.length==3 && first[0].equals("GET") && first[1].startsWith(base)){
            String path=first[1].substring(base.length());
            if(path.equals("manifest.json")){
                if(!self){phoneUsedName=named;phoneRequestedManifest=true;}
                if(counts!=null)counts.manifests++;
                body=manifest;code="200 OK";
                if(status.startsWith("Listening"))status="Manifest received • waiting for playback";
            }else if(counts!=null){
                Event e=parse(path);
                if(e==null)counts.other++;
                else{
                    if(e.action.equals("start"))counts.starts++;
                    else if(e.action.equals("pause"))counts.pauses++;
                    else if(e.action.equals("stop"))counts.stops++;
                    code="200 OK";
                }
            }else if(!setupOnly()){
                Event e=parse(path);
                if(e==null)status="Invalid player event";
                if(e!=null && !closed){
                    status="Last event • "+e.action.toUpperCase(java.util.Locale.ROOT);
                    sink.received(this,e);
                    code="200 OK";
                }
            }
        }
        if(local && first.length==3 && first[1].startsWith("/"+PROBE+"/") && !first[1].startsWith(base))
            status="Probe URL detected • install the URL shown in Household Mode";
        byte[] bytes=body.getBytes(StandardCharsets.UTF_8);
        OutputStream out=client.getOutputStream();
        out.write(("HTTP/1.1 "+code+"\r\nContent-Type: application/json\r\nCache-Control: no-store\r\nConnection: close\r\nContent-Length: "+bytes.length+"\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(bytes);out.flush();
    }
}
