package app.presence;

import android.app.*;
import android.app.usage.*;
import android.content.*;
import android.os.*;
import java.util.concurrent.*;

final class Browsing {
    static final String STREMIO="https://play-lh.googleusercontent.com/OvTwEXzvUbeyfqdXd1vZiTfbBOTdMAA6EWw5TV00PiSirn7C1iz__HVD6PfXCHkN9quH_XdoPwCIT3GhB1Ukmw=w240-h480";
    static final String ICON="https://play-lh.googleusercontent.com/hae5SIdkvlE-BRF3M3x0vHhKYuGY8wKjeVv575hYYu9rECVehlLCc7E0gqVvqmlgTUCW-eTXBFFlgyOinz2H-2w";
    static final String[] LINES={"Finding something to watch","Exploring movies and series","Choosing the next episode","Just browsing"};
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("browsing",Context.MODE_PRIVATE);}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
    static void enable(Context c,boolean value){prefs(c).edit().putBoolean("enabled",value).apply();}
    static int line(Context c){return Math.max(0,Math.min(LINES.length-1,prefs(c).getInt("line",0)));}
    static void choose(Context c,int index){prefs(c).edit().putInt("line",index).apply();}
    @SuppressWarnings("deprecation")
    static boolean granted(Context c){
        try{
            AppOpsManager m=c.getSystemService(AppOpsManager.class);
            return m.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,android.os.Process.myUid(),
                c.getPackageName())==AppOpsManager.MODE_ALLOWED;
        }catch(RuntimeException denied){return false;}
    }
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    final BrowseState state=new BrowseState();
    private long through,lastPoll,lastEvent=-1,lastInput=-1;
    private int generation;
    int front=Policy.UNKNOWN;
    private boolean pending;
    void reset(){
        front=Policy.UNKNOWN;generation++;pending=false;through=lastPoll=0;lastEvent=lastInput=-1;state.reset();
    }
    boolean poll(Context context){
        if(!enabled(context) || !granted(context)
            || !context.getSystemService(PowerManager.class).isInteractive()
            || context.getSystemService(KeyguardManager.class).isKeyguardLocked()){
            reset();return false;
        }
        long now=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtime();
        if(through>now) reset();
        boolean wasFresh=state.fresh(elapsed);
        if(!pending && (lastPoll==0 || elapsed-lastPoll>=800)){
            lastPoll=elapsed;pending=true;
            int ticket=generation;
            // Include the previous foreground transition even when there are
            // no recent touches. BrowseState deduplicates replayed timestamps.
            long from=BrowseState.queryFrom(through,now,elapsed);
            Context app=context.getApplicationContext();
            worker.execute(()->{
                Sample sample=read(app,from,now);
                main.post(()->{
                    if(ticket!=generation) return;
                    pending=false;
                    if(sample==null)return; // No usable answer. Keep the last successful cursor.
                    through=now;
                    boolean changed=sample.time>lastEvent || sample.input>lastInput;
                    if(sample.time>lastEvent){
                        if(Policy.mode==Policy.AUTO && front!=sample.player)state.playback();
                        front=sample.player;
                    }
                    lastEvent=Math.max(lastEvent,sample.time);
                    lastInput=Math.max(lastInput,sample.input);
                    state.sampled(sample.signal,sample.time,elapsed);
                    state.interaction(sample.input,now,elapsed);
                    if(changed || !wasFresh) Listener.wake();
                });
            });
        }
        return wasFresh;
    }
    private static final class Sample {
        long time=-1,input=-1;
        int signal,player=Policy.UNKNOWN;
        void consider(long when,int value,int id){
            if(value!=BrowseState.NONE && when>=time){player=id;signal=value;time=when;}
        }
    }
    // Activity resume/pause use the same event values on Android 9 and Android 10+.
    @SuppressWarnings("deprecation")
    private static Sample read(Context app,long from,long until){
        try{
            UsageEvents events=app.getSystemService(UsageStatsManager.class).queryEvents(from,until);
            if(events==null)return null;
            Sample sample=new Sample();
            UsageEvents.Event e=new UsageEvents.Event();
            while(events.getNextEvent(e)){
                int type=e.getEventType();
                if(type==UsageEvents.Event.USER_INTERACTION && Policy.allowed(e.getPackageName()))
                    sample.input=Math.max(sample.input,e.getTimeStamp());
                else if(type==UsageEvents.Event.MOVE_TO_FOREGROUND &&
                        !"com.android.systemui".equals(e.getPackageName()))
                    sample.consider(e.getTimeStamp(),BrowseState.signal(BrowseState.NONE,
                        Policy.allowed(e.getPackageName()),true),Policy.player(e.getPackageName()));
                else if(type==UsageEvents.Event.SCREEN_NON_INTERACTIVE || type==UsageEvents.Event.KEYGUARD_SHOWN)
                    sample.consider(e.getTimeStamp(),BrowseState.LOCKED,Policy.OTHER);
            }
            return sample;
        }catch(RuntimeException unavailable){return null;}
    }
}
