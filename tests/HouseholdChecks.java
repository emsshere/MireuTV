package app.presence;
import java.net.*;
import java.util.concurrent.atomic.AtomicInteger;

public final class HouseholdChecks {
    public static void main(String[] args)throws Exception{
        String id="a123bcdef1234567";
        HouseholdLink before=HouseholdLink.create(id,123);
        HouseholdLink after=HouseholdLink.create(id.toUpperCase(java.util.Locale.ROOT),123);
        HouseholdLink other=HouseholdLink.create(id,234);
        HouseholdLink tv=HouseholdLink.create("a123bcdef1234568",123);
        assert before.key.equals(after.key) && before.label.equals(after.label);
        assert !before.key.equals(other.key) && !before.label.equals(other.label);
        assert !before.key.equals(tv.key) && !before.label.equals(tv.label);
        assert before.key.matches("[a-f0-9]{32}") && before.label.matches("mireutv-[a-f0-9]{16}");
        assert !before.key.contains(id) && !before.key.contains(before.label.substring(8));
        assert HouseholdLink.create(null,123)==null && HouseholdLink.create("0",123)==null;
        assert HouseholdLink.create(id,0)==null;
        assert !ProfileGate.allowed(Policy.NUVIO,ProfileGate.UNSET);
        assert ProfileGate.allowed(Policy.STREMIO,ProfileGate.UNSET);
        String url;
        try(AddonServer first=new AddonServer(before.key,null)){
            assert HouseholdLink.manifest(first,before.key).equals(AddonServer.url(before.key));
            first.bound=InetAddress.getByName("192.168.10.11");
            first.localName=before.label+".local";
            assert HouseholdLink.manifest(first,before.key).startsWith("http://192.168.10.11:");
            first.verifiedName=first.localName;
            url=HouseholdLink.manifest(first,before.key);
            assert url.startsWith("http://"+first.localName+":38148/");
        }
        AtomicInteger received=new AtomicInteger();
        try(AddonServer second=new AddonServer(after.key,(s,e)->received.incrementAndGet())){
            second.bound=InetAddress.getByName("192.168.10.15");
            second.localName=second.verifiedName=after.label+".local";
            assert url.equals(HouseholdLink.manifest(second,after.key));
            second.start();
            for(int i=0;i<100&&!second.ready;i++)Thread.sleep(20);
            assert second.ready;
            AddonChecks.fetch(before.key+"/manifest.json",200);
            AddonChecks.fetch(other.key+"/"+AddonChecks.path,404);
            AddonChecks.fetch(tv.key+"/"+AddonChecks.path,404);
            assert received.get()==0;
            AddonChecks.fetch(before.key+"/"+AddonChecks.path,200);
            assert received.get()==1;
        }
        // LAN listener alone, with no server bound to localhost.
        InetAddress tvAddress=InetAddress.getByName("127.0.0.4");
        try(AddonServer network=new AddonServer(after.key,(s,e)->received.incrementAndGet())){
            network.startNetwork(tvAddress);
            for(int i=0;i<100 && !network.usable();i++)Thread.sleep(20);
            assert !network.ready && network.usable();
            try(Socket client=new Socket(tvAddress,AddonServer.PORT,tvAddress,0)){
                client.setSoTimeout(2000);
                String request="GET /"+before.key+"/"+AddonChecks.path+
                    " HTTP/1.1\r\nHost: "+tvAddress.getHostAddress()+":"+AddonServer.PORT+"\r\n\r\n";
                client.getOutputStream().write(request.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
                assert new String(client.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).startsWith("HTTP/1.1 200");
            }
            assert received.get()==2;
        }
        System.out.println("Reinstall, IP change, account separation and playback routing passed");
    }
}
