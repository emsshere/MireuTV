package app.presence;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.*;
import android.net.wifi.WifiManager;
import android.os.Handler;
import android.os.Looper;
import java.net.InetAddress;
import java.util.UUID;
import java.util.concurrent.*;
import javax.jmdns.JmDNS;

/** One lifetime per receiver. Never use the private addon key as a DNS label. */
final class LocalName implements AutoCloseable {
    private static final Handler ui=new Handler(Looper.getMainLooper());
    // Withdraw an old address before claiming the same name on the next network.
    private static final ScheduledExecutorService dns=Executors.newSingleThreadScheduledExecutor(r->{
        Thread t=new Thread(r,"Mireu local name");t.setDaemon(true);return t;
    });
    private final Context app;
    private final ConnectivityManager manager;
    private final AddonServer receiver;
    private final String label;
    private final Runnable changed;
    private volatile boolean closed;
    private boolean registered;
    private InetAddress address;
    private Network network;
    // Access only on dns.
    private JmDNS publisher;
    private WifiManager.MulticastLock lock;

    LocalName(Context context,AddonServer server,Runnable onChange){
        app=context.getApplicationContext();
        manager=app.getSystemService(ConnectivityManager.class);
        receiver=server;
        changed=onChange;
        SharedPreferences p=app.getSharedPreferences("addonReceiver",Context.MODE_PRIVATE);
        String id=p.getString("localName","");
        if(!id.matches("mireutv-[a-f0-9]{16}")){
            id="mireutv-"+UUID.randomUUID().toString().replace("-","").substring(0,16);
            p.edit().putString("localName",id).apply();
        }
        label=id;
    }
    private InetAddress current(){
        try{return PhoneCopy.address(app);}catch(Exception unavailable){return null;}
    }
    private Network active(){
        try{return manager.getActiveNetwork();}catch(RuntimeException unavailable){return null;}
    }
    private void checkNetwork(){
        if(closed)return;
        if(!java.util.Objects.equals(address,current()) || !java.util.Objects.equals(network,active())){
            changed.run();
        }else if(!registered)ui.postDelayed(check,10000);
    }
    private final Runnable check=this::checkNetwork;
    private final ConnectivityManager.NetworkCallback callback=new ConnectivityManager.NetworkCallback(){
        private void refresh(){
            if(closed)return;
            ui.removeCallbacks(check);
            ui.postDelayed(check,450);
        }
        @Override public void onAvailable(Network n){refresh();}
        @Override public void onLost(Network n){refresh();}
        @Override public void onLinkPropertiesChanged(Network n,LinkProperties p){refresh();}
        @Override public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){refresh();}
    };
    void start(){
        network=active();
        address=current();
        try{manager.registerDefaultNetworkCallback(callback,ui);registered=true;}
        catch(RuntimeException ignored){ui.postDelayed(check,10000);}
        if(address==null){receiver.networkFailed=true;return;}
        receiver.localName=label+".local";
        receiver.startNetwork(address);
        dns.execute(()->publish(0));
    }
    private void publish(int retry){
        if(closed)return;
        String stage="Network";
        try{
            NetworkCapabilities caps=manager.getNetworkCapabilities(network);
            if(caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)){
                stage="Wi-Fi multicast";
                WifiManager wifi=app.getSystemService(WifiManager.class);
                if(wifi!=null){
                    lock=wifi.createMulticastLock("MireuTV:local");
                    lock.setReferenceCounted(false);
                    lock.acquire();
                }
            }
            stage="Publisher";
            publisher=JmDNS.create(address,label);
            receiver.publisherState="Started";
            receiver.resolverState="Waiting for TV lookup";
            if(closed){withdraw();return;}
            dns.schedule(()->verify(0),1800,TimeUnit.MILLISECONDS);
        }catch(Exception|LinkageError unavailable){
            receiver.publisherState=stage+" failed ("+unavailable.getClass().getSimpleName().replaceAll("[^a-zA-Z0-9]","")+")";
            withdraw();
            if(!closed && retry<2)dns.schedule(()->publish(retry+1),8,TimeUnit.SECONDS);
        }
    }
    private void verify(int attempt){
        if(closed || publisher==null)return;
        String host=label+".local";
        try{
            String actual=publisher.getHostName();
            if(!host.equalsIgnoreCase(actual) && !(host+".").equalsIgnoreCase(actual)){
                receiver.publisherState="Name conflict";
                receiver.resolverState="Skipped";
                return;
            }
            receiver.resolverState="Checking";
            InetAddress[] answers=InetAddress.getAllByName(host);
            boolean matches=answers.length>0;
            for(InetAddress answer:answers)matches&=address.equals(answer);
            if(!closed && matches && address.equals(receiver.bound)){
                receiver.resolverState="Passed";
                receiver.verifiedName=host;
                return;
            }
            receiver.resolverState=matches?"Receiver not ready":"Address mismatch";
        }catch(java.net.UnknownHostException missing){
            receiver.resolverState="Name not found";
        }catch(Exception error){receiver.resolverState="Lookup error";}
        if(!closed && attempt<5)dns.schedule(()->verify(attempt+1),attempt==0?2:10,TimeUnit.SECONDS);
    }
    private void withdraw(){
        if(publisher!=null)try{publisher.close();}catch(Exception ignored){}
        publisher=null;
        if(lock!=null)try{if(lock.isHeld())lock.release();}catch(RuntimeException ignored){}
        lock=null;
    }
    @Override public void close(){
        closed=true;
        ui.removeCallbacks(check);
        if(registered)try{manager.unregisterNetworkCallback(callback);}catch(RuntimeException ignored){}
        dns.execute(this::withdraw);
    }
}
