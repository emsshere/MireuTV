package app.presence;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;

/** Main looper owns the server lifecycle and playback grant. */
final class Tracking {
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static AddonServer server;
    private static LocalName names;
    static final PlaybackGrant grant=new PlaybackGrant();
    static String key(Context c){
        SharedPreferences p=c.getSharedPreferences("addonReceiver",Context.MODE_PRIVATE);
        String value=p.getString("key","");
        // An early diagnostic build used one shared probe key. Never publish it in setup.
        if(value.isEmpty() || AddonServer.PROBE.equals(value)){
            value=java.util.UUID.randomUUID().toString().replace("-","");
            p.edit().putString("key",value).apply();
        }
        return value;
    }
    static void select(Context c,int mode){
        boolean changed=mode!=NuvioProfiles.slot(c);
        NuvioProfiles.prefs(c).edit().putInt("slot",mode).apply();
        if(changed)Listener.profileChanged();
    }
    // Permit installation before the user connects Discord. This server has no event sink.
    private static final Runnable endSetup=Tracking::stop;
    private static AddonServer.Counts lastTest;
    private static boolean failedTest;
    static boolean testing(){return server!=null && server.counts!=null;}
    static String report(){
        if(lastTest==null)return "No check yet. A manifest request alone cannot identify the active profile.";
        return (testing()?(server.failed?"Receiver unavailable":server.ready?"Running":"Starting"):failedTest?"Receiver unavailable":"Last check")+
            "\n"+lastTest.summary()+"\nRequests may be cached or prefetched. They cannot identify a viewer.";
    }
    static String testStatus(){
        return !testing()?"Check ended • reopen Nuvio signal check":server.status;
    }
    static boolean test(Context c){
        if(Listener.enabled || NuvioProfiles.slot(c)!=ProfileGate.ADDON)return false;
        stop();
        failedTest=false;
        lastTest=new AddonServer.Counts();
        server=new AddonServer(key(c),null,lastTest);
        server.start();
        ui.postDelayed(endSetup,300000);
        return true;
    }
    private static void network(Context c){
        Context app=c.getApplicationContext();
        AddonServer owner=server;
        names=new LocalName(app,owner,()->{
            if(server!=owner)return;
            // A setup page on the old address is invalid. Never extend its grant.
            if(owner.setupOnly())stop();
            else sync(app);
        });
        names.start();
    }
    static AddonServer beginInstall(Context c){
        prepareManifest(c);
        if(server!=null){
            server.installWindow(true);
            if(server.setupOnly()){
                ui.removeCallbacks(endSetup);
                ui.postDelayed(endSetup,AddonServer.INSTALL_MS);
            }
        }
        return server;
    }
    static void prepareManifest(Context c){
        if(testing())stop();
        if(NuvioProfiles.slot(c)!=ProfileGate.ADDON)return;
        if(Listener.enabled && Policy.mode!=Policy.STREMIO){
            boolean refresh=server==null || server.failed || server.networkFailed || server.setupOnly();
            if(!refresh){
                try{refresh=!PhoneCopy.address(c).equals(server.bound);}
                catch(Exception unavailable){refresh=true;}
            }
            if(refresh)sync(c);
            return;
        }
        // Reuse a healthy setup receiver on refresh so discovery can continue.
        if(server!=null && server.setupOnly() && !server.failed && !server.networkFailed){
            try{if(PhoneCopy.address(c).equals(server.bound))return;}
            catch(Exception unavailable){}
        }
        stop();
        server=new AddonServer(key(c),null);
        server.start();network(c);
        ui.postDelayed(endSetup,AddonServer.INSTALL_MS);
    }
    static void stop(){
        if(testing())failedTest=server.failed;
        ui.removeCallbacks(endSetup);
        if(names!=null){names.close();names=null;}
        if(server!=null)server.close();
        server=null;grant.clear();grant.reason="";
    }
    static void sync(Context c){
        stop();
        if(!Listener.enabled || Policy.mode==Policy.STREMIO || NuvioProfiles.slot(c)!=ProfileGate.ADDON)return;
        server=new AddonServer(key(c),(source,event)->{
            long at=SystemClock.elapsedRealtime();
            ui.post(()->{
                if(server!=source || !Listener.enabled)return;
                Listener l=Listener.active;
                if(l==null || event==null || !source.ready || Bridge.account.isEmpty()
                    || SystemClock.elapsedRealtime()-at>3000){
                    grant.clear();
                }else grant.event(event,at);
                if(l!=null)l.check();
            });
        });
        server.start();network(c);
    }
    static boolean ready(){return server!=null && server.ready;}
    static String status(){
        if(testing())return server.failed?server.status:"Local signal check • Discord off";
        if(server!=null && server.setupOnly())return server.failed?server.status:"10-minute setup • turn on sharing for playback";
        if(Policy.mode==Policy.STREMIO)return "Select Nuvio or Auto Detect first";
        if(server==null)return "Turn on Share on Discord to start the receiver";
        String state=server.status;
        return state.startsWith("Last event") && !grant.reason.isEmpty()?state+" • "+grant.reason:state;
    }
}
