package app.presence;

import android.content.ComponentName;
import android.media.MediaMetadata;
import android.media.session.*;
import android.os.*;
import android.service.notification.NotificationListenerService;

public class Listener extends NotificationListenerService {
    static Listener active;
    static String title="", subtitle="", status="Waiting for notification access", result="Private • sharing off";
    static long position, duration;
    static final long id=1586730535936589877L;
    static boolean enabled;
    static android.graphics.Bitmap art;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final PlaybackMemory memory=new PlaybackMemory();
    private boolean published,browseCard;
    private final Browsing browsing=new Browsing();
    private boolean canBrowse;
    private long idleAt=-1;
    private MediaSession.Token lastSession;
    private final Delivery delivery=new Delivery();
    private MediaController watching;
    private boolean wasPlaying;
    private long transientSince=-1;
    private static final Handler lifecycle=new Handler(Looper.getMainLooper());
    private static final Runnable expire=()->Sharing.restoreListener();
    static void retryListener(android.content.Context context){
        if(active!=null || !enabled)return;
        lifecycle.removeCallbacks(expire);
        ComponentName name=new ComponentName(context,Listener.class);
        try{
            if(!context.getSystemService(android.app.NotificationManager.class).isNotificationListenerAccessGranted(name)){
                stopSharing();result="Playback access revoked • sharing stopped";return;
            }
            requestRebind(name);
        }catch(RuntimeException ignored){}
        result="Restoring playback access…";
        android.util.Log.i("MireuRecovery","Waiting for playback listener");
        lifecycle.postDelayed(expire,30000);
    }
    private final Runnable tick=new Runnable(){
        public void run(){
            if(active!=Listener.this) return;
            check();
            main.postDelayed(this,enabled?(browseCard || Policy.mode==Policy.AUTO?1000:2000):4000);
        }
    };
    private boolean queued;
    private final Runnable event=()->{queued=false;if(active==this) check();};
    private final Runnable due=()->{if(active==this && enabled) check();};
    static String browseLine="";
    static void wake(){
        Listener l=active;
        if(l!=null && !l.queued){l.queued=true;l.main.postDelayed(l.event,60);}
    }
    private final MediaSessionManager.OnActiveSessionsChangedListener sessions=list->{
        for(MediaController c:list)if(Policy.allowed(c.getPackageName())){
            Bridge.resumeConnection();break;
        }
        wake();
    };
    private final MediaController.Callback changes=new MediaController.Callback(){
        public void onPlaybackStateChanged(PlaybackState p){
            if(restricted() && (p==null || p.getState()==PlaybackState.STATE_STOPPED ||
                p.getState()==PlaybackState.STATE_NONE || p.getState()==PlaybackState.STATE_ERROR)){
                Tracking.grant.clear();privatePlayback();
            }
            if(p!=null && p.getState()==PlaybackState.STATE_PLAYING && !wasPlaying)Bridge.resumeConnection();
            wasPlaying=p!=null && p.getState()==PlaybackState.STATE_PLAYING;
            wake();
        }
        public void onMetadataChanged(MediaMetadata m){wake();}
        public void onSessionDestroyed(){
            if(Policy.owner==Policy.NUVIO && restricted()){
                Tracking.grant.clear();
                privatePlayback();
            }
            watch(null);wake();
        }
    };
    private void watch(MediaController next){
        if(watching!=null && next!=null && watching.getSessionToken().equals(next.getSessionToken())) return;
        memory.clear();wasPlaying=false;
        if(watching!=null){
            try{watching.unregisterCallback(changes);}catch(RuntimeException ignored){}
            watching=null;
        }
        if(next!=null){
            try{next.registerCallback(changes,main);watching=next;}catch(RuntimeException ignored){}
        }
    }
    public void onListenerConnected(){
        lifecycle.removeCallbacks(expire);
        active=this;
        if(enabled && !Tracking.ready())Tracking.sync(this);
        if(enabled)Bridge.resumeConnection();
        try{
            MediaSessionManager m=getSystemService(MediaSessionManager.class);
            m.removeOnActiveSessionsChangedListener(sessions);
            m.addOnActiveSessionsChangedListener(sessions,new ComponentName(this,Listener.class),main);
        }catch(RuntimeException ignored){} // The periodic check still covers missed callbacks.
        main.removeCallbacks(tick);
        tick.run();
    }
    public void onListenerDisconnected(){ close(); }
    public void onDestroy(){ close(); super.onDestroy(); }
    private void close(){
        main.removeCallbacksAndMessages(null);queued=false;
        watch(null);
        try{getSystemService(MediaSessionManager.class).removeOnActiveSessionsChangedListener(sessions);}
        catch(RuntimeException ignored){}
        if(active!=this) return;
        browsing.reset();
        Tracking.grant.clear();
        active=null;
        reset("Playback listener disconnected");
        if(enabled){retryListener(this);return;}
        ComponentName name=new ComponentName(this,Listener.class);
        try{
            if(getSystemService(android.app.NotificationManager.class).isNotificationListenerAccessGranted(name)){
                requestRebind(name);
                return;
            }
        }catch(RuntimeException ignored){}
        stopSharing();
    }
    static void suspendCard(){
        // Loss of Discord transport says nothing about which TV app is open.
        // Keep polling locally and force a fresh publish on reconnection.
        Tracking.grant.clear();
        if(active!=null)active.clearCard(true);
    }
    static void acknowledge(boolean ok){
        if(active!=null){
            active.delivery.acknowledge(ok,SystemClock.elapsedRealtime());
            if(!ok) wake();
        }
    }
    static void stopSharing() {
        if(enabled)Bridge.cancelRetry();
        Tracking.stop();
        enabled=false;
        lifecycle.removeCallbacks(expire);
        if(active!=null){active.browsing.reset();active.clearCard();}
        Sharing.end();
        Artwork.forget();
        result="Private • sharing off";
    }
    private void clearCard(){clearCard(false);}
    private void clearCard(boolean preserveBrowseClock){
        memory.clear();
        main.removeCallbacks(due);
        transientSince=-1;
        Artwork.reset();
        if(published) Bridge.clear();
        published=browseCard=false;lastSession=null;idleAt=-1;
        if(!preserveBrowseClock)browsing.state.playback();
        delivery.clear();
        if(enabled && !Bridge.account.isEmpty()) result="Sharing enabled • waiting for playback";
    }
    private void waiting(String message){
        status=message;
        long now=SystemClock.elapsedRealtime();
        if(transientSince<0) transientSince=now;
        if(now-transientSince>=4000){
            if(canBrowse && enabled && !Bridge.account.isEmpty())idle(message);
            else reset(message);
        }
    }
    static void selectPlayer(int mode){
        if(Policy.mode==mode)return;
        boolean changeReceiver=(Policy.mode==Policy.STREMIO)!=(mode==Policy.STREMIO);
        Policy.mode=mode;
        Policy.owner=mode==Policy.AUTO?Policy.UNKNOWN:mode;
        if(enabled && changeReceiver){
            if(active!=null)Tracking.sync(active);
            else Tracking.stop();
        }
        if(active!=null){
            active.canBrowse=false;
            active.watch(null);
            active.browsing.reset();
            active.reset("Waiting for "+Policy.source());
            wake();
        }
    }
    private void reset(String message) {
        title=subtitle="";
        art=null;
        position=duration=0;
        status=message;
        clearCard();
    }
    private static String field(MediaMetadata m,String field,String fallback) {
        String s=m.getString(field);
        return Policy.clean(s==null || s.trim().isEmpty()?m.getString(fallback):s);
    }
    private void idle(String reason){
        memory.clear();
        title=subtitle="";
        art=null;position=duration=0;status=reason;transientSince=-1;
        if(!canBrowse || !enabled || Bridge.account.isEmpty()){
            clearCard();return;
        }
        long now=SystemClock.elapsedRealtime();
        if(idleAt<0)idleAt=now;
        long start=browsing.state.since(canBrowse,true,System.currentTimeMillis()/1000,now);
        if(start==0){clearCard();return;}
        if(!published && now-idleAt<900){
            main.removeCallbacks(due);
            main.postDelayed(due,900-(now-idleAt));return;
        }
        if(!browseCard){
            Artwork.reset();delivery.clear();lastSession=null;browseCard=true;
        }
        status="Browsing";
        String line=browseLine=Browsing.LINES[Browsing.line(this)];
        dispatch("browse/"+line,"Browsing "+Policy.source(),line,Policy.owner==Policy.STREMIO?Browsing.STREMIO:Browsing.ICON,
            "https://github.com/emsshere/MireuTV",start,0,now);
    }
    private void dispatch(String key,String name,String detail,String image,String link,long start,long end,long now){
        main.removeCallbacks(due);
        if(blocked() || (restricted() && browseCard)){privatePlayback();return;}
        long wait=delivery.delay(key,start,now);
        if(delivery.stalled() && Bridge.recover()) return;
        if(wait>0){
            if(wait>1500) result="Update queued • retrying shortly";
            main.postDelayed(due,wait);
        }else if(wait==0){
            Bridge.send(name,detail,image,link,start,end);
            delivery.record(key,start,now);published=true;
        }
    }
    private boolean restricted(){
        return Policy.owner==Policy.NUVIO && NuvioProfiles.slot(this)==ProfileGate.ADDON;
    }
    private boolean blocked(){
        return !ProfileGate.allowed(Policy.owner,NuvioProfiles.slot(this))
            && !(restricted() && enabled && Tracking.ready() && Tracking.grant.live());
    }
    static void profileChanged(){
        if(active!=null){
            Tracking.sync(active);
            if(Policy.owner==Policy.NUVIO)active.privatePlayback();
        }else Tracking.stop();
        wake();
    }
    private void privatePlayback(){
        canBrowse=false;
        if(!restricted())watch(null);
        reset("Nuvio hidden");
        if(enabled)result=restricted()?"Private • "+Tracking.status():"Choose Household Mode in Nuvio settings";
    }
    private boolean authorize(MediaController chosen,MediaMetadata m,PlaybackState p){
        long now=SystemClock.elapsedRealtime();
        if(chosen!=null && !"com.nuvio.tv".equals(chosen.getPackageName())){
            Tracking.grant.clear();return false;
        }
        if(!enabled || !Tracking.ready() || chosen==null
            || p==null || m==null || (p.getState()!=PlaybackState.STATE_PLAYING && p.getState()!=PlaybackState.STATE_PAUSED)){
            Tracking.grant.unavailable(now);return false;
        }
        String name=field(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE,MediaMetadata.METADATA_KEY_TITLE);
        String sub=field(m,MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,MediaMetadata.METADATA_KEY_ARTIST);
        String mediaId=m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
        String[] parts=StremioEpisode.parse(name,sub,mediaId,m.getString(MediaMetadata.METADATA_KEY_TITLE),
            m.getString(MediaMetadata.METADATA_KEY_ARTIST),m.getString(MediaMetadata.METADATA_KEY_ALBUM));
        long pos=p.getPosition();
        boolean paused=p.getState()==PlaybackState.STATE_PAUSED;
        if(!paused && pos>=0 && p.getLastPositionUpdateTime()>0)
            pos+=(long)(Math.max(0,now-p.getLastPositionUpdateTime())*p.getPlaybackSpeed());
        String identity=name.isEmpty()?"":name+"\n"+sub+"\n"+mediaId;
        return Tracking.grant.accept(chosen.getSessionToken(),identity,parts[1],
            m.getLong(MediaMetadata.METADATA_KEY_DURATION),pos,paused,now);
    }
    void check(){
        try{
            canBrowse=false;
            if(enabled){
                try{canBrowse=browsing.poll(this);}catch(RuntimeException ignored){browsing.reset();}
                if(Bridge.account.isEmpty()){
                    Tracking.grant.clear();
                    // Continue processing exits and lock events during a reconnect.
                    // Do not publish until the account is ready.
                    return;
                }
            }
            MediaSessionManager manager=getSystemService(MediaSessionManager.class);
            MediaController chosen=null;
            boolean auto=Policy.mode==Policy.AUTO;
            if((auto||restricted()||blocked()) && (!getSystemService(PowerManager.class).isInteractive() ||
                    getSystemService(android.app.KeyguardManager.class).isKeyguardLocked())){
                watch(null);
                Tracking.grant.clear();
                if(auto)Policy.owner=Policy.UNKNOWN;
                reset("TV inactive");return;
            }
            int front=canBrowse?browsing.front:Policy.UNKNOWN;
            int best=0,nuvioSessions=0;
            for(MediaController c:manager.getActiveSessions(new ComponentName(this,Listener.class))){
                if(!Policy.allowed(c.getPackageName())) continue;
                if(Policy.player(c.getPackageName())==Policy.NUVIO)nuvioSessions++;
                if(auto){
                    PlaybackState state=c.getPlaybackState();
                    if(state==null)continue;
                    int value=state.getState();
                    int rank=Policy.rank(Policy.player(c.getPackageName()),front,
                        value==PlaybackState.STATE_PLAYING,value==PlaybackState.STATE_PAUSED,
                        value==PlaybackState.STATE_BUFFERING || value==PlaybackState.STATE_CONNECTING);
                    if(rank>best){best=rank;chosen=c;}
                    continue;
                }
                if(chosen==null) chosen=c;
                PlaybackState p=c.getPlaybackState();
                if(p!=null && p.getState()==PlaybackState.STATE_PAUSED) chosen=c;
                if(p!=null && p.getState()==PlaybackState.STATE_PLAYING){chosen=c;if(!restricted())break;}
            }
            if(auto){
                int next=chosen==null?front:Policy.player(chosen.getPackageName());
                if(next!=Policy.owner){
                    watch(null);
                    if(Policy.owner==Policy.NUVIO)Tracking.grant.clear();
                    reset("Switching player");
                    Policy.owner=next;
                }
                canBrowse=front>=0 && next==front;
            }
            if(Policy.owner!=Policy.NUVIO){
                if(Policy.owner==Policy.STREMIO || Policy.owner==Policy.OTHER)Tracking.grant.clear();
                else Tracking.grant.unavailable(SystemClock.elapsedRealtime());
            }
            if(Policy.owner<0){
                watch(null);reset("Waiting for Nuvio or Stremio");return;
            }
            // Bind an addon start to exactly one official TV session before artwork or Discord.
            if(restricted()){
                canBrowse=false;
                if(nuvioSessions>1){Tracking.grant.reason="Multiple Nuvio sessions";Tracking.grant.clear();watch(null);privatePlayback();return;}
            }else if(blocked()){privatePlayback();return;}
            watch(chosen);
            MediaMetadata m=chosen==null?null:chosen.getMetadata();
            PlaybackState p=chosen==null?null:chosen.getPlaybackState();
            if(restricted() && !authorize(chosen,m,p)){privatePlayback();return;}
            if(chosen==null){idle("Waiting for "+Policy.source());return;}
            if(p==null || p.getState()==PlaybackState.STATE_NONE || p.getState()==PlaybackState.STATE_STOPPED ||
                p.getState()==PlaybackState.STATE_ERROR){idle("Stopped");return;}
            // Navigation can create and destroy empty media sessions.
            // Only a valid playing/paused title can replace an active browsing card.
            boolean playable=p.getState()==PlaybackState.STATE_PLAYING || p.getState()==PlaybackState.STATE_PAUSED;
            if((browseCard || (canBrowse && !published)) && (!playable || m==null ||
                    field(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE,MediaMetadata.METADATA_KEY_TITLE).isEmpty())){
                idle("Waiting for player metadata");return;
            }
            if(browseCard){
                // Replace in one SDK update rather than clearing between cards.
                browseCard=false;
                lastSession=null;
                delivery.clear();
            }
            idleAt=-1;browsing.state.playback();
            if(m==null){waiting("Waiting for player metadata");return;}
            title=field(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE,MediaMetadata.METADATA_KEY_TITLE);
            subtitle=field(m,MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE,MediaMetadata.METADATA_KEY_ARTIST);
            String mediaId=m.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
            String[] parts=StremioEpisode.parse(title,subtitle,mediaId,
                m.getString(MediaMetadata.METADATA_KEY_TITLE),
                m.getString(MediaMetadata.METADATA_KEY_ARTIST),
                m.getString(MediaMetadata.METADATA_KEY_ALBUM));
            title=parts[0];subtitle=parts[1];
            art=m.getBitmap(MediaMetadata.METADATA_KEY_ART);
            if(art==null) art=m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
            if(art==null) art=m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
            duration=Math.max(0,m.getLong(MediaMetadata.METADATA_KEY_DURATION));
            position=Math.max(0,p.getPosition());
            if(title.isEmpty()){reset("Title missing or filtered for privacy");return;}
            boolean paused=p.getState()==PlaybackState.STATE_PAUSED;
            if(!paused && p.getState()!=PlaybackState.STATE_PLAYING){
                if(p.getState()==PlaybackState.STATE_BUFFERING || p.getState()==PlaybackState.STATE_CONNECTING){
                    waiting("Buffering");return;
                }
                status="Stopped";
                clearCard();return;
            }
            transientSince=-1;
            status=paused?"Paused":"Playing";
            long now=SystemClock.elapsedRealtime();
            float speed=p.getPlaybackSpeed();
            if(!(speed>=0.1f && speed<=8)) speed=1;
            if(!paused && p.getLastPositionUpdateTime()>0 && p.getPosition()>=0)
                position+=(long)(Math.max(0,now-p.getLastPositionUpdateTime())*speed);
            if(duration>0) position=Math.min(position,duration);
            String[] stable=memory.update(title,subtitle,mediaId,duration,position,paused,now);
            subtitle=stable[0];mediaId=stable[1];
            boolean film=Policy.movie(title,subtitle);
            String year="";
            if(film){
                String base=Policy.movieBase(title);
                if(!base.equals(title)) year=Policy.movieYear(title);
                if(year.isEmpty() && !subtitle.equalsIgnoreCase(base)) year=Policy.movieYear(subtitle);
                long y=m.getLong(MediaMetadata.METADATA_KEY_YEAR);
                if(year.isEmpty() && y>=1900 && y<=2099) year=Long.toString(y);
                title=base;
                subtitle="";
            }
            String search=year.isEmpty()?title:title+" ("+year+")";
            if(!enabled || Bridge.account.isEmpty()) return;
            String image=Artwork.get(search,subtitle,mediaId);
            String detail,link;
            if(film){
                Posters.Movie movie=Artwork.movie();
                if(year.isEmpty())year=Artwork.year;
                if(year.isEmpty() && movie!=null)year=movie.year;
                link=NowPlaying.link(title,year,Artwork.imdbId);
                title=NowPlaying.movieTitle(title,year);
                subtitle=detail=NowPlaying.movieDetail(paused,movie==null?"":movie.genres,position);
            }else{
                detail=NowPlaying.detail(paused,title,subtitle,position);
                link=NowPlaying.link(title,"",Artwork.imdbId);
            }
            long[] times=Policy.times(paused,System.currentTimeMillis(),position,duration,speed);
            long start=times[0],end=times[1];
            String key=status+"\n"+title+"\n"+detail+"\n"+image+"\n"+duration+"@"+speed;
            if(!chosen.getSessionToken().equals(lastSession)){
                lastSession=chosen.getSessionToken();
                delivery.clear();
            }
            dispatch(key+"\n"+link,title,detail,image,link,start,end,now);
        } catch(SecurityException e){Tracking.grant.clear();reset("Playback access unavailable");}
        catch(RuntimeException e){Tracking.grant.clear();if(blocked()){privatePlayback();return;}waiting("Session unavailable • "+e.getClass().getSimpleName());}
    }
}

