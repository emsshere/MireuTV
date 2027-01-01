package app.presence;
import android.app.Activity;
import android.os.*;
import java.nio.charset.StandardCharsets;
import com.discord.socialsdk.DiscordSocialSdkInit;
final class Bridge {
    static final boolean available=true;
    private static final Handler handler=new Handler(Looper.getMainLooper());
    static boolean ready,busy,saved;
    private static SessionStore store;
    private static android.content.Context appContext;
    private static boolean running,storageError;
    private static int retries;
    private static native void restore(long app,long expected,byte[] token);
    private static native byte[] rotated();
    private static native long savedId();
    static String account="";
    private static long deadline;
    private static native void login(long app);
    private static native void logout();
    private static native String identity();
    private static native void publish(byte[] title,byte[] subtitle,byte[] image,byte[] link,long start,long end);
    private static native int pump();
    private static native void remove();
    private static boolean waiting;
    private static long lastAttempt=-60000;
    private static final Runnable retry=()->{
        if(!waiting)return;
        waiting=false;
        if(account.isEmpty() && saved && !storageError)startSaved();
    };
    static void cancelRetry(){
        handler.removeCallbacks(retry);
        waiting=false;
    }
    static void resumeConnection(){
        if(!Listener.enabled || !saved || storageError || !running)return;
        if(waiting){
            long delay=Math.max(0,lastAttempt+3000-SystemClock.elapsedRealtime());
            handler.removeCallbacks(retry);
            handler.postDelayed(retry,delay);
        }else if(!account.isEmpty()){
            Listener.wake();
        }
    }
    private static final Runnable callbacks=new Runnable(){
        public void run(){
            int status=pump();
            String who=identity();
            if("!".equals(who)){
                disconnect();
                Listener.result="Account mismatch • sharing stopped";
                return;
            }
            byte[] updated=rotated();
            if(updated!=null){
                try{
                    store.save(savedId(),updated);
                    saved=true;storageError=false;
                }catch(Exception e){
                    storageError=true;
                }finally{java.util.Arrays.fill(updated,(byte)0);}
            }
            long now=SystemClock.elapsedRealtime();
            if(who==null || who.isEmpty()){
                if(!account.isEmpty()){
                    account="";busy=true;
                    Listener.suspendCard();
                    Listener.result="Connection lost • reconnecting…";
                    deadline=now+30000;
                }
                if(who==null || now>=deadline){
                    logout();
                    if(saved && !storageError && (Listener.enabled || retries<3)){
                        long delay=Recovery.delay(retries);
                        retries=Math.min(8,retries+1);
                        waiting=true;
                        busy=!Listener.enabled;
                        Listener.result="Discord offline • retrying in "+delay/1000+"s";
                        android.util.Log.i("MireuRecovery","Discord unavailable, retry in "+delay/1000+"s");
                        handler.postDelayed(retry,delay);
                    }else{
                        busy=false;
                        Listener.stopSharing();
                        Listener.result=saved?"Reconnect failed • retry or forget account and sign in again":"Discord authorization failed or expired.";
                    }
                    return;
                }
            }else if(busy){
                Tracking.bind(appContext,savedId());
                account=who;busy=false;retries=0;
                android.util.Log.i("MireuRecovery","Account verified, sharing="+Listener.enabled);
                Listener.wake();
                Listener.result=Listener.enabled?"Reconnected • waiting for playback":"Connected • sharing off";
            }
            if(Listener.enabled && status!=0 && !busy){
                Listener.acknowledge(status==1);
                Listener.result=status==1?"Discord accepted update":"Discord update failed • retrying…";
            }
            handler.postDelayed(this,Listener.enabled || busy?150:500);
        }
    };
    private static long nextRecovery;
    static boolean recover(){
        long now=SystemClock.elapsedRealtime();
        if(!saved || storageError || busy || account.isEmpty() || now<nextRecovery) return false;
        nextRecovery=now+120000;
        handler.removeCallbacks(callbacks);
        Listener.suspendCard();
        account="";
        logout();
        retries=0;
        startSaved();
        return true;
    }
    static String note(){
        if(storageError) return " • saved login unavailable";
        if(!account.isEmpty()) return saved?" • saved":" • this session only";
        return "";
    }
    static void init(Activity activity){
        try {
            System.loadLibrary("discord_partner_sdk");
            System.loadLibrary("presence");
            DiscordSocialSdkInit.setEngineActivity(activity);
            appContext=activity.getApplicationContext();
            ready=true;
            if(!running){
                running=true;
                store=new SessionStore(activity);
                retries=0;
                startSaved();
            }
        }catch(LinkageError|RuntimeException e){
            Listener.result="SDK initialization failed • "+e.getClass().getSimpleName();
        }
    }
    private static void startSaved(){
        cancelRetry();
        lastAttempt=SystemClock.elapsedRealtime();
        SessionStore.Grant grant;
        try{grant=store.load();}
        catch(Exception e){
            saved=true;busy=false;storageError=true;
            Listener.stopSharing();
            Listener.result="Cannot unlock saved login • retry or forget account";
            return;
        }
        saved=grant!=null;
        if(!saved){
            busy=false;Listener.stopSharing();return;
        }
        storageError=false;
        busy=true;
        Listener.result="Reconnecting to Discord…";
        deadline=SystemClock.elapsedRealtime()+45000;
        try{restore(Listener.id,grant.id,grant.token);}
        finally{java.util.Arrays.fill(grant.token,(byte)0);}
        handler.post(callbacks);
    }
    static String code="";
    static boolean pairing;
    private static PhoneLink pending;
    private static native void acceptPhone(long app,byte[] access,byte[] refresh);
    private static void cancelPhone(){
        if(pending!=null)pending.cancelLink();
        pending=null; code=""; pairing=false;
    }
    static void phone(){
        if(!ready || saved || busy || !account.isEmpty())return;
        running=busy=pairing=true;
        retries=0;
        Listener.result="Requesting a Discord code…";
        pending=new PhoneLink(handler,new PhoneLink.Events(){
            public void show(String user){
                code=user;
                Listener.result="Waiting for Discord approval…";
            }
            public void authorized(byte[] access,byte[] refresh){
                cancelPhone();
                Listener.result="Connecting to Discord…";
                deadline=SystemClock.elapsedRealtime()+45000;
                try{
                    acceptPhone(Listener.id,access,refresh);
                    handler.post(callbacks);
                }catch(RuntimeException | LinkageError e){
                    close();
                    Listener.result="Could not connect. Try Discord on TV.";
                }
            }
            public void ended(String message,boolean fallback){
                cancelPhone();
                busy=false;
                Listener.result=fallback?"Phone link unavailable. Try Discord on TV.":message;
            }
        });
        pending.start();
    }
    static void connect(){
        if(!ready || busy || !account.isEmpty()) return;
        running=true;
        retries=0;
        if(saved){startSaved();return;}
        busy=true;
        Listener.result="Opening Discord authorization...";
        deadline=SystemClock.elapsedRealtime()+330000;
        login(Listener.id);
        handler.post(callbacks);
    }
    static void close(){
        cancelPhone();
        Listener.stopSharing();
        handler.removeCallbacks(callbacks);
        cancelRetry();
        busy=false;account="";
        if(ready) logout();
        running=false;
    }
    static void disconnect(){
        close();
        running=true;
        storageError=saved=store!=null && !store.forget();
        Listener.result=saved?"Unable to forget login • try again":"Signed out • sharing off";
    }
    static void send(String title,String subtitle,String image,String link,long start,long end){
        if(account.isEmpty()) return;
        Listener.result="Sending update…";
        publish(title.getBytes(StandardCharsets.UTF_8),subtitle.getBytes(StandardCharsets.UTF_8),
                image.getBytes(StandardCharsets.UTF_8),link.getBytes(StandardCharsets.UTF_8),start,end);
    }
    static void clear(){if(ready) remove();}
}
