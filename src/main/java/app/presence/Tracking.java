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
    private static HouseholdLink identity;
    private static SharedPreferences prefs(Context c){
        return c.getSharedPreferences("addonReceiver",Context.MODE_PRIVATE);
    }
    static void bind(Context c,long verified){
        String id=null;
        try{id=android.provider.Settings.Secure.getString(c.getContentResolver(),
            android.provider.Settings.Secure.ANDROID_ID);}
        catch(RuntimeException ignored){}
        HouseholdLink next=HouseholdLink.create(id,verified);
        if(identity!=null && (next==null || !identity.key.equals(next.key)))stop();
        identity=next;
    }
    static boolean legacy(Context c){
        return prefs(c).getString("key","").matches("[a-f0-9]{32}") &&
            !prefs(c).getBoolean("useStable",false);
    }
    static boolean available(){return identity!=null;}
    static boolean stable(Context c){return identity!=null && !legacy(c);}
    static void upgrade(Context c){
        if(identity==null)return;
        stop();
        prefs(c).edit().putBoolean("useStable",true).apply();
        Listener.profileChanged();
    }
    static String key(Context c){
        if(stable(c))return identity.key;
        SharedPreferences p=prefs(c);
        String value=p.getString("key","");
        if(!value.matches("[0-9a-f]{32}")){
            value=java.util.UUID.randomUUID().toString().replace("-","");
            p.edit().putString("key",value).apply();
        }
        return value;
    }
    static String label(Context c){
        if(stable(c))return identity.label;
        SharedPreferences p=prefs(c);
        String id=p.getString("localName","");
        if(!id.matches("mireutv-[a-f0-9]{16}")){
            id="mireutv-"+java.util.UUID.randomUUID().toString().replace("-","").substring(0,16);
            p.edit().putString("localName",id).apply();
        }
        return id;
    }
    static void select(Context c,int mode){
        boolean changed=mode!=NuvioProfiles.slot(c);
        NuvioProfiles.prefs(c).edit().putInt("slot",mode).apply();
        if(changed)Listener.profileChanged();
    }
    // Setup has no event sink until the user explicitly enables sharing.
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
            boolean refresh=server==null || !server.usable() || server.networkFailed || server.setupOnly();
            if(!refresh){
                try{refresh=!PhoneCopy.address(c).equals(server.bound);}
                catch(Exception unavailable){refresh=true;}
            }
            if(refresh)sync(c);
            return;
        }
        // Reuse a healthy setup receiver on refresh so discovery can continue.
        if(server!=null && server.setupOnly() && server.usable() && !server.networkFailed){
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
                if(l==null || event==null || !source.usable() || Bridge.account.isEmpty()
                    || SystemClock.elapsedRealtime()-at>3000){
                    grant.clear();
                }else grant.event(event,at);
                if(l!=null)l.check();
            });
        });
        server.start();network(c);
    }
    static boolean ready(){return server!=null && server.usable();}
    static String status(){
        if(testing())return server.failed?server.status:"Local signal check • Discord off";
        if(server!=null && server.setupOnly())return server.failed && !server.usable()?server.status:"10-minute setup • turn on sharing for playback";
        if(Policy.mode==Policy.STREMIO)return "Select Nuvio or Auto Detect first";
        if(server==null)return "Turn on Share on Discord to start the receiver";
        String state=server.status;
        return state.startsWith("Last event") && !grant.reason.isEmpty()?state+" • "+grant.reason:state;
    }
}
