package app.presence;
import java.io.*;
import java.net.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.nio.charset.StandardCharsets;

class ShieldChecks {
    static String send(InetAddress source,InetAddress shield,String path)throws Exception{
        try(Socket c=new Socket()){
            c.bind(new InetSocketAddress(source,0));
            c.connect(new InetSocketAddress(shield,38148),1000);
            c.setSoTimeout(2000);
            try{
                c.getOutputStream().write(("GET /"+path+" HTTP/1.1\r\nHost: "+shield.getHostAddress()+":38148\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                BufferedReader in=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"));
                StringBuilder buf=new StringBuilder();
                String line;
                while((line=in.readLine())!=null)buf.append(line);
                return buf.toString();
            }catch(SocketException reset){return "";}
        }
    }
    public static void main(String[] args)throws Exception{
        InetAddress tv=InetAddress.getByName("127.0.0.2"),phone=InetAddress.getByName("127.0.0.3");
        assert !tv.equals(phone);
        String key="1234567890abcdef",manifest=key+"/manifest.json",play=key+"/"+AddonChecks.path;
        AtomicInteger n=new AtomicInteger();
        try(AddonServer s=new AddonServer(key,(source,e)->n.incrementAndGet())){
            s.start();s.startNetwork(tv);
            for(int i=0;i<100 && (s.bound==null || !s.ready);i++)Thread.sleep(10);
            assert s.bound!=null && s.ready;
            assert !send(phone,tv,manifest).contains("200 OK");
            s.installWindow(true);
            assert send(phone,tv,manifest).contains("MireuRPC");
            assert !send(phone,tv,play).contains("200 OK");
            assert !send(phone,tv,"other/manifest.json").contains("200 OK");
            assert n.get()==0;
            s.installWindow(false);
            assert !send(phone,tv,manifest).contains("200 OK");
            assert send(tv,tv,play).contains("200 OK");
            assert n.get()==1;
            AddonChecks.fetch(play,200);
            assert n.get()==2;
        }
        System.out.println("Two-address install window, phone rejection and TV events passed");
    }
}
